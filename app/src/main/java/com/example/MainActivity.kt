package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.data.ActivityRecord
import com.example.data.ActivityStatus
import com.example.data.Announcement
import com.example.data.GalleryItem
import com.example.data.InitialHistoricalRecords
import com.example.data.UiState
import com.example.data.UnionRepository
import com.example.ui.screens.ActivityDetailView
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.ApplicationScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.TimelineScreen
import com.example.ui.theme.RaikotUnionTheme
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppDestination(
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("হোম", Icons.Filled.Home, Icons.Outlined.Home),
    TIMELINE("কার্যক্রম", Icons.Filled.Timeline, Icons.Outlined.Timeline),
    APPLY("আবেদন", Icons.Filled.Description, Icons.Outlined.Description),
    GALLERY("গ্যালারি", Icons.Filled.PhotoLibrary, Icons.Outlined.PhotoLibrary),
    REPORTS("প্রতিবেদন", Icons.Filled.Assessment, Icons.Outlined.Assessment),
    ADMIN("অ্যাডমিন", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RaikotUnionTheme {
                RaikotUnionApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RaikotUnionApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                MainViewModel(UnionRepository(db, Firebase.auth), Firebase.auth)
            }
        }
    )

    // Silent auto sign-in only for returning authorized staff; public visitors can browse freely without login
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { viewModel.refreshStaffAccess() },
            onUnauthenticated = {},
            scope = scope
        )
    }

    val activitiesState by viewModel.publicActivities.collectAsStateWithLifecycle()
    val announcementsState by viewModel.publicAnnouncements.collectAsStateWithLifecycle()
    val galleryState by viewModel.publicGallery.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val staffRole by viewModel.staffRole.collectAsStateWithLifecycle()
    val staffActivities by viewModel.staffActivities.collectAsStateWithLifecycle()
    val privateApplications by viewModel.privateApplications.collectAsStateWithLifecycle()
    val staffRolesList by viewModel.staffRolesList.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val lastTrackingNumber by viewModel.lastTrackingNumber.collectAsStateWithLifecycle()
    val trackedStatus by viewModel.trackedStatus.collectAsStateWithLifecycle()
    val trackingError by viewModel.trackingError.collectAsStateWithLifecycle()
    val selectedUpdates by viewModel.selectedActivityUpdates.collectAsStateWithLifecycle()

    var currentDest by remember { mutableStateOf(AppDestination.HOME) }
    var timelineStatusFilter by remember { mutableStateOf<ActivityStatus?>(null) }
    var applyInitialTab by remember { mutableIntStateOf(0) }
    var selectedActivity by remember { mutableStateOf<ActivityRecord?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        feedbackMessage?.let {
            snackbarHostState.showSnackbar(it.text)
            viewModel.clearFeedback()
        }
    }

    val activities: List<ActivityRecord> = when (val st = activitiesState) {
        is UiState.Success -> st.data
        else -> InitialHistoricalRecords.entries
    }
    val announcements: List<Announcement> = when (val st = announcementsState) {
        is UiState.Success -> st.data
        else -> emptyList()
    }
    val galleryItems: List<GalleryItem> = when (val st = galleryState) {
        is UiState.Success -> st.data
        else -> emptyList()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (currentDest != AppDestination.HOME && selectedActivity == null) {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = currentDest.labelBn,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }
            },
            bottomBar = {
                if (!useRail && selectedActivity == null) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        AppDestination.entries.forEach { dest ->
                            NavigationBarItem(
                                selected = currentDest == dest,
                                onClick = {
                                    currentDest = dest
                                    if (dest != AppDestination.TIMELINE) timelineStatusFilter = null
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (currentDest == dest) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.labelBn
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.labelBn,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                alwaysShowLabel = true
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && selectedActivity == null) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        AppDestination.entries.forEach { dest ->
                            NavigationRailItem(
                                selected = currentDest == dest,
                                onClick = {
                                    currentDest = dest
                                    if (dest != AppDestination.TIMELINE) timelineStatusFilter = null
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (currentDest == dest) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.labelBn
                                    )
                                },
                                label = { Text(dest.labelBn, maxLines = 1) }
                            )
                        }
                    }
                }

                when {
                    selectedActivity != null -> {
                        ActivityDetailView(
                            record = selectedActivity!!,
                            updates = selectedUpdates,
                            staffRole = staffRole,
                            onBack = { selectedActivity = null },
                            onLoadUpdates = { viewModel.loadUpdatesForActivity(it) },
                            onAddProgressUpdate = { actId, note, st ->
                                viewModel.addProgressUpdate(actId, note, st) {}
                            }
                        )
                    }

                    activitiesState is UiState.Loading && currentDest == AppDestination.HOME -> {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    else -> when (currentDest) {
                        AppDestination.HOME -> HomeScreen(
                            activities = activities,
                            announcements = announcements,
                            onNavigateToTimeline = { status ->
                                timelineStatusFilter = status
                                currentDest = AppDestination.TIMELINE
                            },
                            onNavigateToApply = { tab ->
                                applyInitialTab = tab
                                currentDest = AppDestination.APPLY
                            },
                            onNavigateToReports = { currentDest = AppDestination.REPORTS },
                            onNavigateToAdmin = { currentDest = AppDestination.ADMIN },
                            onOpenActivity = { selectedActivity = it }
                        )

                        AppDestination.TIMELINE -> TimelineScreen(
                            activities = activities,
                            initialStatusFilter = timelineStatusFilter,
                            onOpenActivity = { selectedActivity = it }
                        )

                        AppDestination.APPLY -> ApplicationScreen(
                            initialTab = applyInitialTab,
                            isBusy = isBusy,
                            lastTrackingNumber = lastTrackingNumber,
                            trackedStatus = trackedStatus,
                            trackingError = trackingError,
                            onClearLastTracking = { viewModel.clearLastTracking() },
                            onSubmitApplication = { name, mobile, village, ward, category, subject, desc, thumb, video, doc, reset ->
                                viewModel.submitApplication(
                                    name, mobile, village, ward, category, subject, desc, thumb, video, doc
                                ) { reset() }
                            },
                            onTrackApplication = { id, last4 ->
                                viewModel.trackApplication(id, last4)
                            }
                        )

                        AppDestination.GALLERY -> GalleryScreen(
                            items = galleryItems,
                            staffRole = staffRole,
                            onAddGalleryItem = { title, caption, type, kind, dateIso, ward, thumb, url ->
                                viewModel.addGalleryItem(title, caption, type, kind, dateIso, ward, thumb, url) {}
                            }
                        )

                        AppDestination.REPORTS -> ReportsScreen(activities = activities)

                        AppDestination.ADMIN -> AdminScreen(
                            currentUser = currentUser,
                            staffRole = staffRole,
                            staffActivities = staffActivities.ifEmpty { activities },
                            privateApplications = privateApplications,
                            staffRolesList = staffRolesList,
                            auditLogs = auditLogs,
                            onAuthSuccess = { viewModel.refreshStaffAccess() },
                            onSaveActivity = { id, t, d, date, v, w, cat, et, dept, budget, st, src, ver, pub, arc, thumb, url, docRef ->
                                viewModel.saveActivity(id, t, d, date, v, w, cat, et, dept, budget, st, src, ver, pub, arc, thumb, url, docRef) {}
                            },
                            onAddAnnouncement = { t, b, d, p ->
                                viewModel.addAnnouncement(t, b, d, p) {}
                            },
                            onReviewApplication = { id, st, adminNote, pubNote ->
                                viewModel.reviewApplication(id, st, adminNote, pubNote) {}
                            },
                            onAssignRole = { uid, email, name, role ->
                                viewModel.assignRole(uid, email, name, role) {}
                            }
                        )
                    }
                }
            }
        }
    }
}
