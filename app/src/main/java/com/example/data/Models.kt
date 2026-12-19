package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAP_SUPER_ADMIN_EMAIL = "mdmhn910@gmail.com"
const val UNION_PUBLIC_BASE_URL = "https://ais-pre-bbncifyb3vquo7l3jc77wt-913554484917.asia-southeast1.run.app"

enum class EventType(val labelBn: String) {
    DEVELOPMENT("উন্নয়ন প্রকল্প"),
    SERVICE("জনসেবা কার্যক্রম"),
    HISTORICAL("ঐতিহাসিক ঘটনা");

    companion object {
        fun safeValueOf(raw: String?): EventType =
            entries.firstOrNull { it.name == raw } ?: DEVELOPMENT
    }
}

enum class ActivityStatus(val labelBn: String) {
    HISTORICAL("ঐতিহাসিক"),
    COMPLETED("সম্পন্ন"),
    ONGOING("চলমান"),
    PENDING("অপেক্ষমাণ"),
    CANCELLED("বাতিল");

    companion object {
        fun safeValueOf(raw: String?): ActivityStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class VerificationStatus(val labelBn: String) {
    PENDING_VERIFICATION("যাচাইকরণ প্রয়োজন"),
    VERIFIED("যাচাইকৃত"),
    REJECTED("প্রত্যাখ্যাত");

    companion object {
        fun safeValueOf(raw: String?): VerificationStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_VERIFICATION
    }
}

enum class ApplicationStatusType(val labelBn: String) {
    RECEIVED("গৃহীত"),
    UNDER_REVIEW("পর্যালোচনাধীন"),
    ACCEPTED("অনুমোদিত"),
    IN_PROGRESS("কার্যক্রম চলছে"),
    COMPLETED("সম্পন্ন"),
    REJECTED("প্রত্যাখ্যাত");

    companion object {
        fun safeValueOf(raw: String?): ApplicationStatusType =
            entries.firstOrNull { it.name == raw } ?: RECEIVED
    }
}

enum class GalleryType(val labelBn: String) {
    DEVELOPMENT("উন্নয়ন কার্যক্রম"),
    COMPLAINT("জনঅভিযোগ"),
    COMPLETED("সম্পন্ন প্রকল্প");

    companion object {
        fun safeValueOf(raw: String?): GalleryType =
            entries.firstOrNull { it.name == raw } ?: DEVELOPMENT
    }
}

enum class MediaKind(val labelBn: String) {
    PHOTO("ছবি"),
    VIDEO("ভিডিও");

    companion object {
        fun safeValueOf(raw: String?): MediaKind =
            entries.firstOrNull { it.name == raw } ?: PHOTO
    }
}

enum class AnnouncementPriority(val labelBn: String) {
    NORMAL("সাধারণ"),
    IMPORTANT("গুরুত্বপূর্ণ");

    companion object {
        fun safeValueOf(raw: String?): AnnouncementPriority =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class StaffRoleType(val labelBn: String) {
    SUPER_ADMIN("সুপার অ্যাডমিন"),
    EDITOR("সম্পাদক (Editor)"),
    REVIEWER("পর্যালোচক (Reviewer)");

    companion object {
        fun safeValueOf(raw: String?): StaffRoleType =
            entries.firstOrNull { it.name == raw } ?: REVIEWER
    }
}

object UnionReferenceData {
    val wards: List<Int> = (1..9).toList()

    val categories: List<String> = listOf(
        "রাস্তা ও যোগাযোগ",
        "কালভার্ট ও সেতু",
        "ড্রেনেজ ও জলাবদ্ধতা",
        "শিক্ষা প্রতিষ্ঠান",
        "স্বাস্থ্য ও স্যানিটেশন",
        "বিশুদ্ধ পানীয় জল",
        "বিদ্যুৎ ও সোলার লাইট",
        "কৃষি ও সেচ",
        "সামাজিক নিরাপত্তা ও ভাতা",
        "মসজিদ/ধর্মীয় ও জনকল্যাণ",
        "ঐতিহাসিক ঘটনা",
        "অন্যান্য জনসেবা"
    )

    val wardVillages: Map<Int, List<String>> = mapOf(
        9 to listOf("তুলাতলী", "চান্দুপুর", "নারান্দিয়া")
    )

    val commonVillages: List<String> = listOf(
        "তুলাতলী",
        "চান্দুপুর",
        "নারান্দিয়া",
        "রায়কোট দক্ষিণ",
        "বেতাগাঁও",
        "দক্ষিণ পাড়া",
        "উত্তর পাড়া",
        "পশ্চিম পাড়া",
        "পূর্ব পাড়া",
        "মধ্য পাড়া",
        "মনতলী",
        "বাজরা",
        "ঘিলাতলী",
        "লক্ষ্মীপুর",
        "সকল গ্রাম"
    )

    fun villagesForWard(ward: Int): List<String> =
        wardVillages[ward] ?: commonVillages.filter { it != "সকল গ্রাম" }
}

@Keep
@IgnoreExtraProperties
data class ActivityRecord(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val eventDateIso: String = "",
    val village: String = "",
    val ward: Int = 0,
    val category: String = "",
    val eventType: String = EventType.DEVELOPMENT.name,
    val department: String? = null,
    val budgetBdt: Long = 0L,
    val status: String = ActivityStatus.PENDING.name,
    val sourceRef: String = "",
    val verificationStatus: String = VerificationStatus.PENDING_VERIFICATION.name,
    val published: Boolean = true,
    val archived: Boolean = false,
    val mediaThumbBase64: String? = null,
    val mediaExternalUrl: String? = null,
    val documentRefName: String? = null,
    val createdByUid: String = "",
    val updatedByUid: String = "",
    val verifiedByUid: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: ActivityStatus get() = ActivityStatus.safeValueOf(status)
    val parsedEventType: EventType get() = EventType.safeValueOf(eventType)
    val parsedVerification: VerificationStatus get() = VerificationStatus.safeValueOf(verificationStatus)
}

@Keep
@IgnoreExtraProperties
data class ActivityUpdate(
    @DocumentId val id: String = "",
    val activityId: String = "",
    val note: String = "",
    val statusSnapshot: String = "",
    val published: Boolean = true,
    val createdByUid: String = "",
    val createdByEmail: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val dateIso: String = "",
    val priority: String = AnnouncementPriority.NORMAL.name,
    val published: Boolean = true,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedPriority: AnnouncementPriority get() = AnnouncementPriority.safeValueOf(priority)
}

@Keep
@IgnoreExtraProperties
data class PrivateApplication(
    @DocumentId val id: String = "",
    val trackingNumber: String = "",
    val applicantName: String = "",
    val mobileNumber: String = "",
    val village: String = "",
    val ward: Int = 1,
    val category: String = "",
    val subject: String = "",
    val description: String = "",
    val status: String = ApplicationStatusType.RECEIVED.name,
    val adminNote: String = "",
    val publicNote: String = "",
    val verificationHash: String = "",
    val mediaThumbBase64: String? = null,
    val videoFileName: String? = null,
    val documentFileName: String? = null,
    val submittedByUid: String = "public_resident",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: ApplicationStatusType get() = ApplicationStatusType.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class ApplicationStatus(
    @DocumentId val id: String = "",
    val trackingNumber: String = "",
    val ward: Int = 1,
    val category: String = "",
    val status: String = ApplicationStatusType.RECEIVED.name,
    val publicNote: String = "",
    val verificationHash: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: ApplicationStatusType get() = ApplicationStatusType.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class GalleryItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val caption: String? = null,
    val galleryType: String = GalleryType.DEVELOPMENT.name,
    val mediaKind: String = MediaKind.PHOTO.name,
    val eventDateIso: String = "",
    val ward: Int = 0,
    val thumbBase64: String? = null,
    val mediaUrl: String? = null,
    val published: Boolean = true,
    val uploadedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedGalleryType: GalleryType get() = GalleryType.safeValueOf(galleryType)
    val parsedMediaKind: MediaKind get() = MediaKind.safeValueOf(mediaKind)
}

@Keep
@IgnoreExtraProperties
data class StaffRole(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = StaffRoleType.REVIEWER.name,
    val assignedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: StaffRoleType get() = StaffRoleType.safeValueOf(role)
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object InitialHistoricalRecords {
    const val ID_MP_ELECTION = "hist_2026_02_12_mp_election"
    const val ID_OATH_TAKING = "hist_2026_02_17_oath_taking"
    const val ID_WARD9_CC_ROAD = "ward9_tulatoli_cc_road"
    const val ID_WARD9_DRAIN = "ward9_tulatoli_drain"

    val entries: List<ActivityRecord> = listOf(
        ActivityRecord(
            id = ID_WARD9_CC_ROAD,
            title = "তুলাতলী উত্তর পাড়া সৈয়দ মেম্বারের বাড়ির রাস্তা সিসি ঢালাই",
            description = "৯ নং ওয়ার্ডের তুলাতলী গ্রামের উত্তর পাড়ায় সৈয়দ মেম্বারের বাড়ির রাস্তা সিসি ঢালাই কাজ সম্পন্ন হয়েছে। (আনুষ্ঠানিক প্রশাসনিক যাচাইয়ের অপেক্ষায় রয়েছে।)",
            eventDateIso = "2026-12-19",
            village = "তুলাতলী",
            ward = 9,
            category = "রাস্তা ও যোগাযোগ",
            eventType = EventType.DEVELOPMENT.name,
            department = "ওয়ার্ড ৯ — তুলাতলী",
            budgetBdt = 0L,
            status = ActivityStatus.COMPLETED.name,
            sourceRef = "প্রাথমিক তথ্য — প্রশাসকের যাচাইকরণ প্রয়োজন",
            verificationStatus = VerificationStatus.PENDING_VERIFICATION.name,
            published = true,
            archived = false
        ),
        ActivityRecord(
            id = ID_WARD9_DRAIN,
            title = "তুলাতলী মধ্য পাড়া রফিক সওদাগরের বাড়ির পাশে ড্রেন নির্মাণ",
            description = "৯ নং ওয়ার্ডের তুলাতলী গ্রামের মধ্য পাড়ায় রফিক সওদাগরের বাড়ির পাশ দিয়ে ড্রেন নির্মাণ কাজ সম্পন্ন হয়েছে। (আনুষ্ঠানিক প্রশাসনিক যাচাইয়ের অপেক্ষায় রয়েছে।)",
            eventDateIso = "2026-12-19",
            village = "তুলাতলী",
            ward = 9,
            category = "ড্রেনেজ ও জলাবদ্ধতা",
            eventType = EventType.DEVELOPMENT.name,
            department = "ওয়ার্ড ৯ — তুলাতলী",
            budgetBdt = 0L,
            status = ActivityStatus.COMPLETED.name,
            sourceRef = "প্রাথমিক তথ্য — প্রশাসকের যাচাইকরণ প্রয়োজন",
            verificationStatus = VerificationStatus.PENDING_VERIFICATION.name,
            published = true,
            archived = false
        ),
        ActivityRecord(
            id = ID_MP_ELECTION,
            title = "মোবাশ্বের আলম ভুইয়া কুমিল্লা-১০ আসনের সংসদ সদস্য নির্বাচিত",
            description = "১২ ফেব্রুয়ারি ২০২৬ তারিখে মোবাশ্বের আলম ভুইয়া কুমিল্লা-১০ আসনের সংসদ সদস্য হিসেবে নির্বাচিত হয়েছেন বলে প্রাথমিক তথ্য হিসেবে সংরক্ষিত। এটি একটি ঐতিহাসিক ঘটনা (উন্নয়ন প্রকল্প নয়) এবং প্রশাসকের যাচাইয়ের অপেক্ষায় রয়েছে।",
            eventDateIso = "2026-02-12",
            village = "সকল গ্রাম",
            ward = 0,
            category = "ঐতিহাসিক ঘটনা",
            eventType = EventType.HISTORICAL.name,
            department = "প্রাথমিক ঐতিহাসিক নথি",
            budgetBdt = 0L,
            status = ActivityStatus.HISTORICAL.name,
            sourceRef = "প্রাথমিক তথ্য — প্রশাসকের যাচাইকরণ প্রয়োজন",
            verificationStatus = VerificationStatus.PENDING_VERIFICATION.name,
            published = true,
            archived = false
        ),
        ActivityRecord(
            id = ID_OATH_TAKING,
            title = "সংসদ সদস্যদের শপথ গ্রহণ অনুষ্ঠান",
            description = "১৭ ফেব্রুয়ারি ২০২৬ তারিখে নবনির্বাচিত সংসদ সদস্যদের শপথ গ্রহণ অনুষ্ঠিত হয়েছে বলে প্রাথমিক তথ্য হিসেবে সংরক্ষিত। এটি একটি ঐতিহাসিক ঘটনা (উন্নয়ন প্রকল্প নয়) এবং প্রশাসকের যাচাইয়ের অপেক্ষায় রয়েছে।",
            eventDateIso = "2026-02-17",
            village = "সকল গ্রাম",
            ward = 0,
            category = "ঐতিহাসিক ঘটনা",
            eventType = EventType.HISTORICAL.name,
            department = "প্রাথমিক ঐতিহাসিক নথি",
            budgetBdt = 0L,
            status = ActivityStatus.HISTORICAL.name,
            sourceRef = "প্রাথমিক তথ্য — প্রশাসকের যাচাইকরণ প্রয়োজন",
            verificationStatus = VerificationStatus.PENDING_VERIFICATION.name,
            published = true,
            archived = false
        )
    )
}
