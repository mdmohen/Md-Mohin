package com.example.data

import android.content.Context
import com.example.R
import com.example.util.BengaliUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class UnionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireSignedInUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("অনুগ্রহ করে প্রথমে গুগল অ্যাকাউন্ট দিয়ে লগইন করুন।")

    private fun isBootstrapSuperAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(BOOTSTRAP_SUPER_ADMIN_EMAIL, ignoreCase = true)
    }

    // --- Role Lookup ---
    suspend fun resolveCurrentStaffRole(): StaffRoleType? {
        val user = auth.currentUser ?: return null
        if (isBootstrapSuperAdmin()) return StaffRoleType.SUPER_ADMIN
        return try {
            val doc = db.collection("staff_roles").document(user.uid).get().await()
            if (!doc.exists()) null
            else StaffRoleType.safeValueOf(doc.getString("role"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "staff_roles/${user.uid}")
            null
        }
    }

    // --- Public Streams (No Auth Required) ---
    fun observePublicActivities(): Flow<List<ActivityRecord>> =
        db.collection("activities")
            .whereEqualTo("published", true)
            .whereEqualTo("archived", false)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ActivityRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.eventDateIso }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "activities")
                throw error
            }

    fun observeStaffActivities(): Flow<List<ActivityRecord>> =
        db.collection("activities")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ActivityRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.eventDateIso }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "activities")
                throw error
            }

    fun observePublicAnnouncements(): Flow<List<Announcement>> =
        db.collection("announcements")
            .whereEqualTo("published", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    Announcement::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.dateIso }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "announcements")
                throw error
            }

    fun observePublicGallery(): Flow<List<GalleryItem>> =
        db.collection("gallery_items")
            .whereEqualTo("published", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    GalleryItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.eventDateIso }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "gallery_items")
                throw error
            }

    fun observeActivityUpdates(activityId: String): Flow<List<ActivityUpdate>> =
        db.collection("activity_updates")
            .whereEqualTo("activityId", activityId)
            .whereEqualTo("published", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ActivityUpdate::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "activity_updates")
                throw error
            }

    fun observePrivateApplications(): Flow<List<PrivateApplication>> = flow {
        requireSignedInUid()
        db.collection("applications_private")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    PrivateApplication::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "applications_private")
                throw error
            }
            .collect { emit(it) }
    }

    fun observeStaffRoles(): Flow<List<StaffRole>> = flow {
        requireSignedInUid()
        db.collection("staff_roles")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    StaffRole::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.email }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "staff_roles")
                throw error
            }
            .collect { emit(it) }
    }

    fun observeAuditLogs(): Flow<List<AuditLog>> = flow {
        requireSignedInUid()
        db.collection("audit_logs")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    AuditLog::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "audit_logs")
                throw error
            }
            .collect { emit(it) }
    }

    // --- Seed ONLY the 2 requested unverified historical events (Super Admin only) ---
    suspend fun ensureInitialHistoricalRecords(role: StaffRoleType): Result<Int> {
        if (role != StaffRoleType.SUPER_ADMIN) return Result.success(0)
        return try {
            val uid = requireSignedInUid()
            var created = 0
            for (record in InitialHistoricalRecords.entries) {
                val docRef = db.collection("activities").document(record.id)
                val existing = docRef.get().await()
                if (!existing.exists()) {
                    val payload = mapOf(
                        "title" to record.title,
                        "description" to record.description,
                        "eventDateIso" to record.eventDateIso,
                        "village" to record.village,
                        "ward" to record.ward,
                        "category" to record.category,
                        "eventType" to record.eventType,
                        "department" to record.department,
                        "budgetBdt" to 0L,
                        "status" to record.status,
                        "sourceRef" to record.sourceRef,
                        "verificationStatus" to VerificationStatus.PENDING_VERIFICATION.name,
                        "published" to true,
                        "archived" to false,
                        "createdByUid" to uid,
                        "updatedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    docRef.set(payload).await()
                    created++
                }
            }
            if (created > 0) {
                appendAuditLog(
                    role = role,
                    action = "SEED_INITIAL_RECORDS",
                    targetCollection = "activities",
                    targetId = InitialHistoricalRecords.ID_WARD9_CC_ROAD,
                    summary = "প্রাথমিক $created টি ঐতিহাসিক ও ওয়ার্ড ৯ কার্যক্রম যাচাইয়ের অপেক্ষায় সংরক্ষণ করা হয়েছে।"
                )
            }
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "activities")
            Result.failure(e)
        }
    }

    // --- Activity CRUD ---
    suspend fun saveActivity(
        existingId: String?,
        title: String,
        description: String,
        eventDateIso: String,
        village: String,
        ward: Int,
        category: String,
        eventType: EventType,
        department: String?,
        budgetBdt: Long,
        status: ActivityStatus,
        sourceRef: String,
        verificationStatus: VerificationStatus,
        published: Boolean,
        archived: Boolean,
        mediaThumbBase64: String?,
        mediaExternalUrl: String?,
        documentRefName: String?,
        role: StaffRoleType
    ): Result<String> {
        val targetPath = if (existingId.isNullOrBlank()) "activities" else "activities/$existingId"
        return try {
            val uid = requireSignedInUid()
            require(title.trim().length in 3..200) { "শিরোনাম ৩ থেকে ২০০ অক্ষরের মধ্যে হতে হবে।" }
            require(description.trim().length in 5..3000) { "বিস্তারিত বিবরণ অন্তত ৫ অক্ষরের হতে হবে।" }
            require(BengaliUtils.isValidIsoDate(eventDateIso.trim())) { "সঠিক তারিখ (YYYY-MM-DD) দিন।" }
            require(ward in 0..9) { "ওয়ার্ড ০ থেকে ৯ এর মধ্যে হতে হবে।" }
            require(budgetBdt in 0L..10_000_000_000L) { "বাজেটের পরিমাণ সঠিক নয়।" }
            require(sourceRef.trim().isNotEmpty()) { "উৎস বা রেফারেন্স উল্লেখ করুন।" }

            val col = db.collection("activities")
            if (existingId.isNullOrBlank()) {
                val docRef = col.document()
                val payload = mapOf(
                    "title" to title.trim(),
                    "description" to description.trim(),
                    "eventDateIso" to eventDateIso.trim(),
                    "village" to village.trim(),
                    "ward" to ward,
                    "category" to category.trim(),
                    "eventType" to eventType.name,
                    "department" to department?.trim()?.takeIf { it.isNotEmpty() },
                    "budgetBdt" to budgetBdt,
                    "status" to status.name,
                    "sourceRef" to sourceRef.trim(),
                    "verificationStatus" to verificationStatus.name,
                    "published" to published,
                    "archived" to archived,
                    "mediaThumbBase64" to mediaThumbBase64?.takeIf { it.isNotBlank() && it.length <= 275_000 },
                    "mediaExternalUrl" to mediaExternalUrl?.trim()?.takeIf { it.startsWith("https://") || it.startsWith("http://") },
                    "documentRefName" to documentRefName?.trim()?.takeIf { it.isNotEmpty() },
                    "createdByUid" to uid,
                    "updatedByUid" to uid,
                    "verifiedByUid" to if (verificationStatus == VerificationStatus.VERIFIED) uid else null,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
                appendAuditLog(role, "CREATE_ACTIVITY", "activities", docRef.id, "নতুন কার্যক্রম যোগ: ${title.trim().take(80)}")
                Result.success(docRef.id)
            } else {
                val docRef = col.document(existingId)
                val updates = mutableMapOf<String, Any?>(
                    "title" to title.trim(),
                    "description" to description.trim(),
                    "eventDateIso" to eventDateIso.trim(),
                    "village" to village.trim(),
                    "ward" to ward,
                    "category" to category.trim(),
                    "eventType" to eventType.name,
                    "department" to department?.trim()?.takeIf { it.isNotEmpty() },
                    "budgetBdt" to budgetBdt,
                    "status" to status.name,
                    "sourceRef" to sourceRef.trim(),
                    "verificationStatus" to verificationStatus.name,
                    "published" to published,
                    "archived" to archived,
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (verificationStatus == VerificationStatus.VERIFIED) {
                    updates["verifiedByUid"] = uid
                }
                if (mediaThumbBase64 != null) updates["mediaThumbBase64"] = mediaThumbBase64.takeIf { it.isNotBlank() && it.length <= 275_000 }
                if (mediaExternalUrl != null) updates["mediaExternalUrl"] = mediaExternalUrl.trim().takeIf { it.isNotEmpty() }
                if (documentRefName != null) updates["documentRefName"] = documentRefName.trim().takeIf { it.isNotEmpty() }
                val filtered = updates.filterValues { it != null } as Map<String, Any>
                docRef.update(filtered).await()
                appendAuditLog(role, "UPDATE_ACTIVITY", "activities", existingId, "কার্যক্রম হালনাগাদ: ${title.trim().take(80)}")
                Result.success(existingId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, targetPath)
            Result.failure(e)
        }
    }

    suspend fun addActivityUpdate(
        activityId: String,
        note: String,
        statusSnapshot: ActivityStatus,
        published: Boolean,
        role: StaffRoleType
    ): Result<Unit> {
        return try {
            val uid = requireSignedInUid()
            require(note.trim().length in 2..1000) { "অগ্রগতির নোট অন্তত ২ অক্ষরের হতে হবে।" }
            val docRef = db.collection("activity_updates").document()
            val payload = mapOf(
                "activityId" to activityId,
                "note" to note.trim(),
                "statusSnapshot" to statusSnapshot.name,
                "published" to published,
                "createdByUid" to uid,
                "createdByEmail" to (auth.currentUser?.email ?: ""),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            appendAuditLog(role, "ADD_PROGRESS_UPDATE", "activity_updates", docRef.id, "অগ্রগতির তথ্য যোগ: ${activityId}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "activity_updates")
            Result.failure(e)
        }
    }

    // --- Announcements ---
    suspend fun addAnnouncement(
        title: String,
        body: String,
        dateIso: String,
        priority: AnnouncementPriority,
        published: Boolean,
        role: StaffRoleType
    ): Result<String> {
        return try {
            val uid = requireSignedInUid()
            require(title.trim().length in 3..180) { "ঘোষণার শিরোনাম ৩-১৮০ অক্ষরের মধ্যে হতে হবে।" }
            require(body.trim().length in 5..2000) { "ঘোষণার বিস্তারিত অন্তত ৫ অক্ষরের হতে হবে।" }
            require(BengaliUtils.isValidIsoDate(dateIso.trim())) { "সঠিক তারিখ (YYYY-MM-DD) দিন।" }

            val docRef = db.collection("announcements").document()
            val payload = mapOf(
                "title" to title.trim(),
                "body" to body.trim(),
                "dateIso" to dateIso.trim(),
                "priority" to priority.name,
                "published" to published,
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            appendAuditLog(role, "CREATE_ANNOUNCEMENT", "announcements", docRef.id, "নতুন ঘোষণা: ${title.trim().take(80)}")
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "announcements")
            Result.failure(e)
        }
    }

    // --- Public Resident Application Submission (No Account Required) ---
    suspend fun submitResidentApplication(
        applicantName: String,
        mobileNumber: String,
        village: String,
        ward: Int,
        category: String,
        subject: String,
        description: String,
        mediaThumbBase64: String?,
        videoFileName: String?,
        documentFileName: String?
    ): Result<String> {
        val trackingId = BengaliUtils.generateTrackingNumber()
        return try {
            val asciiMobile = BengaliUtils.normalizeDigitsToAscii(mobileNumber).replace(Regex("[^0-9+]"), "")
            require(applicantName.trim().length in 2..120) { "আবেদনকারীর নাম সঠিক নয়।" }
            require(BengaliUtils.isValidBangladeshMobile(asciiMobile)) { "সঠিক বাংলাদেশি মোবাইল নম্বর দিন (যেমন: 017XXXXXXXX)।" }
            require(village.trim().isNotEmpty()) { "গ্রামের নাম উল্লেখ করুন।" }
            require(ward in 1..9) { "ওয়ার্ড ১ থেকে ৯ এর মধ্যে নির্বাচন করুন।" }
            require(subject.trim().length in 3..200) { "বিষয় অন্তত ৩ অক্ষরের হতে হবে।" }
            require(description.trim().length in 5..3000) { "বিস্তারিত বিবরণ অন্তত ৫ অক্ষরের হতে হবে।" }

            val last4 = asciiMobile.filter { it.isDigit() }.takeLast(4)
            val verificationHash = BengaliUtils.buildVerificationHash(trackingId, last4)
            val submitterUid = auth.currentUser?.uid ?: "public_resident"

            val privateRef = db.collection("applications_private").document(trackingId)
            val statusRef = db.collection("application_status").document(trackingId)

            val privatePayload = mapOf(
                "trackingNumber" to trackingId,
                "applicantName" to applicantName.trim(),
                "mobileNumber" to asciiMobile,
                "village" to village.trim(),
                "ward" to ward,
                "category" to category.trim(),
                "subject" to subject.trim(),
                "description" to description.trim(),
                "status" to ApplicationStatusType.RECEIVED.name,
                "adminNote" to "",
                "publicNote" to "",
                "verificationHash" to verificationHash,
                "mediaThumbBase64" to mediaThumbBase64?.takeIf { it.isNotBlank() && it.length <= 275_000 },
                "videoFileName" to videoFileName?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                "documentFileName" to documentFileName?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                "submittedByUid" to submitterUid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val statusPayload = mapOf(
                "trackingNumber" to trackingId,
                "ward" to ward,
                "category" to category.trim(),
                "status" to ApplicationStatusType.RECEIVED.name,
                "publicNote" to "",
                "verificationHash" to verificationHash,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.runBatch { batch ->
                batch.set(privateRef, privatePayload)
                batch.set(statusRef, statusPayload)
            }.await()

            Result.success(trackingId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "applications_private/$trackingId")
            Result.failure(e)
        }
    }

    // --- PII-Free Tracking Lookup ---
    suspend fun lookupApplicationStatus(
        trackingInput: String,
        mobileLast4Input: String
    ): Result<ApplicationStatus> {
        val trackingId = trackingInput.trim().uppercase(Locale.US)
        val last4 = BengaliUtils.normalizeDigitsToAscii(mobileLast4Input).filter { it.isDigit() }
        return try {
            require(trackingId.matches(Regex("^[A-Z0-9\\-]{5,40}$"))) { "সঠিক ট্র্যাকিং নম্বর লিখুন।" }
            require(last4.length == 4) { "মোবাইল নম্বরের শেষ ৪টি সংখ্যা দিন।" }

            val snap = db.collection("application_status").document(trackingId).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("এই ট্র্যাকিং নম্বরে কোনো আবেদন পাওয়া যায়নি।"))
            }
            val model = snap.toObject(
                ApplicationStatus::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("তথ্য পাওয়া যায়নি।"))

            val expectedHash = BengaliUtils.buildVerificationHash(trackingId, last4)
            if (model.verificationHash != expectedHash) {
                return Result.failure(SecurityException("যাচাইকরণ ব্যর্থ হয়েছে। মোবাইল নম্বরের শেষ ৪টি সংখ্যা সঠিক নয়।"))
            }
            Result.success(model)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "application_status/$trackingId")
            Result.failure(e)
        }
    }

    // --- Admin / Reviewer Update Application ---
    suspend fun updateApplicationReview(
        trackingId: String,
        newStatus: ApplicationStatusType,
        adminNote: String,
        publicNote: String,
        role: StaffRoleType
    ): Result<Unit> {
        return try {
            requireSignedInUid()
            val privateRef = db.collection("applications_private").document(trackingId)
            val statusRef = db.collection("application_status").document(trackingId)
            db.runBatch { batch ->
                batch.update(
                    privateRef,
                    mapOf(
                        "status" to newStatus.name,
                        "adminNote" to adminNote.trim().take(1500),
                        "publicNote" to publicNote.trim().take(800),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    statusRef,
                    mapOf(
                        "status" to newStatus.name,
                        "publicNote" to publicNote.trim().take(800),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            appendAuditLog(
                role = role,
                action = "REVIEW_APPLICATION",
                targetCollection = "applications_private",
                targetId = trackingId,
                summary = "আবেদনের অবস্থা পরিবর্তন: ${newStatus.labelBn}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "applications_private/$trackingId")
            Result.failure(e)
        }
    }

    // --- Gallery ---
    suspend fun addGalleryItem(
        title: String,
        caption: String?,
        galleryType: GalleryType,
        mediaKind: MediaKind,
        eventDateIso: String,
        ward: Int,
        thumbBase64: String?,
        mediaUrl: String?,
        published: Boolean,
        role: StaffRoleType
    ): Result<String> {
        return try {
            val uid = requireSignedInUid()
            require(title.trim().length in 2..160) { "শিরোনাম অন্তত ২ অক্ষরের হতে হবে।" }
            require(BengaliUtils.isValidIsoDate(eventDateIso.trim())) { "সঠিক তারিখ (YYYY-MM-DD) দিন।" }
            val docRef = db.collection("gallery_items").document()
            val payload = mapOf(
                "title" to title.trim(),
                "caption" to caption?.trim()?.takeIf { it.isNotEmpty() },
                "galleryType" to galleryType.name,
                "mediaKind" to mediaKind.name,
                "eventDateIso" to eventDateIso.trim(),
                "ward" to ward.coerceIn(0, 9),
                "thumbBase64" to thumbBase64?.takeIf { it.isNotBlank() && it.length <= 275_000 },
                "mediaUrl" to mediaUrl?.trim()?.takeIf { it.startsWith("https://") || it.startsWith("http://") },
                "published" to published,
                "uploadedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            appendAuditLog(role, "ADD_GALLERY_ITEM", "gallery_items", docRef.id, "গ্যালারি আইটেম যোগ: ${title.trim().take(70)}")
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "gallery_items")
            Result.failure(e)
        }
    }

    // --- Staff Role Management (Super Admin only) ---
    suspend fun assignStaffRole(
        targetUid: String,
        email: String,
        displayName: String,
        newRole: StaffRoleType,
        actorRole: StaffRoleType
    ): Result<Unit> {
        return try {
            val actorUid = requireSignedInUid()
            require(targetUid.trim().matches(Regex("^[a-zA-Z0-9_\\-]{4,128}$"))) { "সঠিক ব্যবহারকারী UID দিন।" }
            require(email.trim().contains("@")) { "সঠিক ইমেইল ঠিকানা দিন।" }
            require(displayName.trim().isNotEmpty()) { "নাম উল্লেখ করুন।" }
            val docRef = db.collection("staff_roles").document(targetUid.trim())
            val payload = mapOf(
                "email" to email.trim().lowercase(Locale.US),
                "displayName" to displayName.trim(),
                "role" to newRole.name,
                "assignedByUid" to actorUid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            appendAuditLog(actorRole, "ASSIGN_ROLE", "staff_roles", targetUid.trim(), "${email.trim()} -> ${newRole.labelBn}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "staff_roles/$targetUid")
            Result.failure(e)
        }
    }

    private suspend fun appendAuditLog(
        role: StaffRoleType,
        action: String,
        targetCollection: String,
        targetId: String,
        summary: String
    ) {
        try {
            val user = auth.currentUser ?: return
            val docRef = db.collection("audit_logs").document()
            docRef.set(
                mapOf(
                    "actorUid" to user.uid,
                    "actorEmail" to (user.email ?: "unknown"),
                    "actorRole" to role.name,
                    "action" to action.take(80),
                    "targetCollection" to targetCollection.take(80),
                    "targetId" to targetId.take(128),
                    "summary" to summary.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "audit_logs")
        }
    }

    private fun logStreamError(error: Throwable, operationType: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        val exceptionToLog = firestoreError ?: error
        if (firestoreError == null && error is CancellationException) return
        handleFirestoreError(exceptionToLog, operationType, path)
    }
}
