package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityRecord
import com.example.data.ActivityStatus
import com.example.data.ActivityUpdate
import com.example.data.Announcement
import com.example.data.AnnouncementPriority
import com.example.data.ApplicationStatus
import com.example.data.ApplicationStatusType
import com.example.data.AuditLog
import com.example.data.EventType
import com.example.data.GalleryItem
import com.example.data.GalleryType
import com.example.data.InitialHistoricalRecords
import com.example.data.MediaKind
import com.example.data.PrivateApplication
import com.example.data.StaffRole
import com.example.data.StaffRoleType
import com.example.data.UiState
import com.example.data.UnionRepository
import com.example.data.VerificationStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: UnionRepository,
    private val auth: FirebaseAuth = Firebase.auth
) : ViewModel() {

    private val _currentUser = MutableStateFlow<FirebaseUser?>(auth.currentUser)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    private val _staffRole = MutableStateFlow<StaffRoleType?>(null)
    val staffRole: StateFlow<StaffRoleType?> = _staffRole.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<FeedbackMessage?>(null)
    val feedbackMessage: StateFlow<FeedbackMessage?> = _feedbackMessage.asStateFlow()

    private val _lastTrackingNumber = MutableStateFlow<String?>(null)
    val lastTrackingNumber: StateFlow<String?> = _lastTrackingNumber.asStateFlow()

    private val _trackedStatus = MutableStateFlow<ApplicationStatus?>(null)
    val trackedStatus: StateFlow<ApplicationStatus?> = _trackedStatus.asStateFlow()

    private val _trackingError = MutableStateFlow<String?>(null)
    val trackingError: StateFlow<String?> = _trackingError.asStateFlow()

    private val _selectedActivityUpdates = MutableStateFlow<List<ActivityUpdate>>(emptyList())
    val selectedActivityUpdates: StateFlow<List<ActivityUpdate>> = _selectedActivityUpdates.asStateFlow()

    // Public streams (always available without sign-in)
    val publicActivities: StateFlow<UiState<List<ActivityRecord>>> = repository.observePublicActivities()
        .map<List<ActivityRecord>, UiState<List<ActivityRecord>>> { list ->
            // If database is completely empty before first Super Admin sync, show ONLY the 2 requested
            // unverified historical records (zero fake development projects or complaints).
            if (list.isEmpty()) UiState.Success(InitialHistoricalRecords.entries)
            else UiState.Success(list)
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Success(InitialHistoricalRecords.entries))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val publicAnnouncements: StateFlow<UiState<List<Announcement>>> = repository.observePublicAnnouncements()
        .map<List<Announcement>, UiState<List<Announcement>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error(firestoreError?.localizedMessage ?: "ঘোষণা লোড করা যায়নি।"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val publicGallery: StateFlow<UiState<List<GalleryItem>>> = repository.observePublicGallery()
        .map<List<GalleryItem>, UiState<List<GalleryItem>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error(firestoreError?.localizedMessage ?: "গ্যালারি লোড করা যায়নি।"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    // Staff-only reactive state
    private val _staffActivities = MutableStateFlow<List<ActivityRecord>>(emptyList())
    val staffActivities: StateFlow<List<ActivityRecord>> = _staffActivities.asStateFlow()

    private val _privateApplications = MutableStateFlow<List<PrivateApplication>>(emptyList())
    val privateApplications: StateFlow<List<PrivateApplication>> = _privateApplications.asStateFlow()

    private val _staffRolesList = MutableStateFlow<List<StaffRole>>(emptyList())
    val staffRolesList: StateFlow<List<StaffRole>> = _staffRolesList.asStateFlow()

    private val _auditLogs = MutableStateFlow<List<AuditLog>>(emptyList())
    val auditLogs: StateFlow<List<AuditLog>> = _auditLogs.asStateFlow()

    private var staffJobs = mutableListOf<Job>()
    private var updatesJob: Job? = null

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        _currentUser.value = user
        if (user == null) {
            clearStaffListeners()
            _staffRole.value = null
        } else {
            refreshStaffAccess()
        }
    }

    init {
        auth.addAuthStateListener(authListener)
        if (auth.currentUser != null) {
            refreshStaffAccess()
        }
    }

    fun refreshStaffAccess() {
        viewModelScope.launch {
            val role = repository.resolveCurrentStaffRole()
            _staffRole.value = role
            clearStaffListeners()
            if (role != null) {
                if (role == StaffRoleType.SUPER_ADMIN) {
                    repository.ensureInitialHistoricalRecords(role)
                }
                startStaffListeners(role)
            }
        }
    }

    private fun startStaffListeners(role: StaffRoleType) {
        staffJobs.add(
            viewModelScope.launch {
                repository.observeStaffActivities()
                    .catch { e ->
                        if (unwrapFirestoreError(e) == null && e is CancellationException) throw e
                    }
                    .collect { _staffActivities.value = it }
            }
        )
        if (role == StaffRoleType.SUPER_ADMIN || role == StaffRoleType.REVIEWER) {
            staffJobs.add(
                viewModelScope.launch {
                    repository.observePrivateApplications()
                        .catch { e ->
                            if (unwrapFirestoreError(e) == null && e is CancellationException) throw e
                        }
                        .collect { _privateApplications.value = it }
                }
            )
        }
        if (role == StaffRoleType.SUPER_ADMIN) {
            staffJobs.add(
                viewModelScope.launch {
                    repository.observeStaffRoles()
                        .catch { e ->
                            if (unwrapFirestoreError(e) == null && e is CancellationException) throw e
                        }
                        .collect { _staffRolesList.value = it }
                }
            )
            staffJobs.add(
                viewModelScope.launch {
                    repository.observeAuditLogs()
                        .catch { e ->
                            if (unwrapFirestoreError(e) == null && e is CancellationException) throw e
                        }
                        .collect { _auditLogs.value = it }
                }
            )
        }
    }

    fun clearStaffListeners() {
        staffJobs.forEach { it.cancel() }
        staffJobs.clear()
        _staffActivities.value = emptyList()
        _privateApplications.value = emptyList()
        _staffRolesList.value = emptyList()
        _auditLogs.value = emptyList()
    }

    fun loadUpdatesForActivity(activityId: String) {
        updatesJob?.cancel()
        _selectedActivityUpdates.value = emptyList()
        updatesJob = viewModelScope.launch {
            repository.observeActivityUpdates(activityId)
                .catch { e ->
                    if (unwrapFirestoreError(e) == null && e is CancellationException) throw e
                }
                .collect { _selectedActivityUpdates.value = it }
        }
    }

    fun submitApplication(
        applicantName: String,
        mobileNumber: String,
        village: String,
        ward: Int,
        category: String,
        subject: String,
        description: String,
        mediaThumbBase64: String?,
        videoFileName: String?,
        documentFileName: String?,
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitResidentApplication(
                applicantName = applicantName,
                mobileNumber = mobileNumber,
                village = village,
                ward = ward,
                category = category,
                subject = subject,
                description = description,
                mediaThumbBase64 = mediaThumbBase64,
                videoFileName = videoFileName,
                documentFileName = documentFileName
            )
            _isBusy.value = false
            result.onSuccess { trackingId ->
                _lastTrackingNumber.value = trackingId
                _feedbackMessage.value = FeedbackMessage("আবেদন সফলভাবে জমা হয়েছে! ট্র্যাকিং নম্বর: $trackingId", false)
                onSuccess(trackingId)
            }.onFailure { err ->
                _feedbackMessage.value = FeedbackMessage(err.localizedMessage ?: "আবেদন জমা দেওয়া যায়নি।", true)
            }
        }
    }

    fun trackApplication(trackingNumber: String, mobileLast4: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _trackingError.value = null
            _trackedStatus.value = null
            val result = repository.lookupApplicationStatus(trackingNumber, mobileLast4)
            _isBusy.value = false
            result.onSuccess { status ->
                _trackedStatus.value = status
            }.onFailure { err ->
                _trackingError.value = err.localizedMessage ?: "ট্র্যাকিং তথ্য পাওয়া যায়নি।"
            }
        }
    }

    fun saveActivity(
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
        onDone: () -> Unit
    ) {
        val role = _staffRole.value ?: run {
            _feedbackMessage.value = FeedbackMessage("এই কাজের জন্য অনুমোদিত প্রশাসনিক অনুমতি প্রয়োজন।", true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveActivity(
                existingId, title, description, eventDateIso, village, ward, category,
                eventType, department, budgetBdt, status, sourceRef, verificationStatus,
                published, archived, mediaThumbBase64, mediaExternalUrl, documentRefName, role
            )
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = FeedbackMessage("কার্যক্রমের তথ্য সফলভাবে সংরক্ষণ করা হয়েছে।", false)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = FeedbackMessage(err.localizedMessage ?: "সংরক্ষণ করা যায়নি।", true)
            }
        }
    }

    fun addProgressUpdate(activityId: String, note: String, status: ActivityStatus, onDone: () -> Unit) {
        val role = _staffRole.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addActivityUpdate(activityId, note, status, true, role)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = FeedbackMessage("অগ্রগতির নোট যুক্ত হয়েছে।", false)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = FeedbackMessage(err.localizedMessage ?: "নোট যোগ করা যায়নি।", true)
            }
        }
    }

    fun addAnnouncement(title: String, body: String, dateIso: String, priority: AnnouncementPriority, onDone: () -> Unit) {
        val role = _staffRole.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addAnnouncement(title, body, dateIso, priority, true, role)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = FeedbackMessage("নতুন ঘোষণা প্রকাশিত হয়েছে।", false)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = FeedbackMessage(err.localizedMessage ?: "ঘোষণা প্রকাশ করা যায়নি।", true)
            }
        }
    }

    fun reviewApplication(
        trackingId: String,
        newStatus: ApplicationStatusType,
        adminNote: String,
        publicNote: String,
        onDone: () -> Unit
    ) {
        val role = _staffRole.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateApplicationReview(trackingId, newStatus, adminNote, publicNote, role)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = FeedbackMessage("আবেদনের অবস্থা হালনাগাদ করা হয়েছে।", false)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = FeedbackMessage(err.localizedMessage ?: "হালনাগাদ করা যায়নি।", true)
            }
        }
    }

    fun addGalleryItem(
        title: String,
        caption: String?,
        galleryType: GalleryType,
        mediaKind: MediaKind,
        eventDateIso: String,
        ward: Int,
        thumbBase64: String?,
        mediaUrl: String?,
        onDone: () -> Unit
    ) {
        val role = _staffRole.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addGalleryItem(
                title, caption, galleryType, mediaKind, eventDateIso, ward, thumbBase64, mediaUrl, true, role
            )
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = FeedbackMessage("গ্যালারিতে মিডিয়া যুক্ত হয়েছে।", false)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = FeedbackMessage(err.localizedMessage ?: "মিডিয়া যুক্ত করা যায়নি।", true)
            }
        }
    }

    fun assignRole(uid: String, email: String, name: String, role: StaffRoleType, onDone: () -> Unit) {
        val actorRole = _staffRole.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.assignStaffRole(uid, email, name, role, actorRole)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = FeedbackMessage("প্রশাসনিক ভূমিকা নির্ধারণ করা হয়েছে।", false)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = FeedbackMessage(err.localizedMessage ?: "ভূমিকা নির্ধারণ করা যায়নি।", true)
            }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun clearLastTracking() {
        _lastTrackingNumber.value = null
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authListener)
        clearStaffListeners()
        updatesJob?.cancel()
    }
}

data class FeedbackMessage(
    val text: String,
    val isError: Boolean
)
