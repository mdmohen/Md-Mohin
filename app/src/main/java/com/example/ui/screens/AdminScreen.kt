package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.performSignOut
import com.example.data.ActivityRecord
import com.example.data.ActivityStatus
import com.example.data.AnnouncementPriority
import com.example.data.ApplicationStatusType
import com.example.data.AuditLog
import com.example.data.BOOTSTRAP_SUPER_ADMIN_EMAIL
import com.example.data.EventType
import com.example.data.PrivateApplication
import com.example.data.StaffRole
import com.example.data.StaffRoleType
import com.example.data.UNION_PUBLIC_BASE_URL
import com.example.data.VerificationStatus
import com.example.ui.components.ActivityStatusBadge
import com.example.ui.components.ApplicationStatusBadge
import com.example.ui.components.GoogleSignInButton
import com.example.ui.components.VerificationBadge
import com.example.util.BengaliUtils
import com.example.util.ReportExporter
import com.google.firebase.auth.FirebaseUser

@Composable
fun AdminScreen(
    currentUser: FirebaseUser?,
    staffRole: StaffRoleType?,
    staffActivities: List<ActivityRecord>,
    privateApplications: List<PrivateApplication>,
    staffRolesList: List<StaffRole>,
    auditLogs: List<AuditLog>,
    onAuthSuccess: () -> Unit,
    onSaveActivity: (
        String?, String, String, String, String, Int, String, EventType, String?, Long,
        ActivityStatus, String, VerificationStatus, Boolean, Boolean, String?, String?, String?
    ) -> Unit,
    onAddAnnouncement: (String, String, String, AnnouncementPriority) -> Unit,
    onReviewApplication: (String, ApplicationStatusType, String, String) -> Unit,
    onAssignRole: (String, String, String, StaffRoleType) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var authError by remember { mutableStateOf<String?>(null) }

    if (currentUser == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(42.dp)
                    )
                    Text("প্রশাসক ও কর্মকর্তা লগইন", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "সাধারণ নাগরিকদের জন্য লগইন প্রয়োজন নেই। শুধুমাত্র অনুমোদিত সুপার অ্যাডমিন, সম্পাদক ও পর্যালোচক এখানে গুগল অ্যাকাউন্ট দিয়ে লগইন করবেন।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    GoogleSignInButton(
                        onAuthSuccess = {
                            authError = null
                            onAuthSuccess()
                        },
                        onAuthError = { authError = it }
                    )
                    if (authError != null) {
                        Text(
                            text = authError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            SetupAndShareGuideCard()
        }
        return
    }

    if (staffRole == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("অনুমোদনের অপেক্ষায়", style = MaterialTheme.typography.titleLarge)
                    Text("আপনি সফলভাবে লগইন করেছেন (${currentUser.email ?: ""}), কিন্তু আপনার অ্যাকাউন্টে এখনও প্রশাসনিক ভূমিকা নির্ধারিত হয়নি।")
                    Text("প্রাথমিক সুপার অ্যাডমিন ইমেইল: $BOOTSTRAP_SUPER_ADMIN_EMAIL", style = MaterialTheme.typography.bodySmall)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("UID: ${currentUser.uid}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = { clipboard.setText(AnnotatedString(currentUser.uid)) }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "UID কপি করুন")
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { performSignOut(credentialManager, scope) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("লগআউট করুন")
                    }
                }
            }
            SetupAndShareGuideCard()
        }
        return
    }

    // Authenticated Staff Console
    var activeTab by remember { mutableIntStateOf(0) }
    var editingActivity by remember { mutableStateOf<ActivityRecord?>(null) }
    var showCreateActivity by remember { mutableStateOf(false) }
    var reviewingApp by remember { mutableStateOf<PrivateApplication?>(null) }
    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var showAssignRoleDialog by remember { mutableStateOf(false) }

    val tabs = buildList {
        add("কার্যক্রম")
        if (staffRole == StaffRoleType.SUPER_ADMIN || staffRole == StaffRoleType.REVIEWER) add("আবেদনসমূহ")
        if (staffRole == StaffRoleType.SUPER_ADMIN || staffRole == StaffRoleType.EDITOR) add("ঘোষণা")
        if (staffRole == StaffRoleType.SUPER_ADMIN) add("ভূমিকা ও লগ")
        add("সেটআপ ও শেয়ার")
    }
    val currentTabLabel = tabs.getOrElse(activeTab) { tabs.first() }

    Column(modifier = modifier.fillMaxSize()) {
        // Signed-in role header
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = staffRole.labelBn,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = currentUser.email ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = { performSignOut(credentialManager, scope) },
                    modifier = Modifier.testTag("admin_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "লগআউট")
                }
            }
        }

        ScrollableTabRow(selectedTabIndex = activeTab.coerceAtMost(tabs.lastIndex)) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    text = { Text(label) }
                )
            }
        }

        when (currentTabLabel) {
            "কার্যক্রম" -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (staffRole == StaffRoleType.SUPER_ADMIN || staffRole == StaffRoleType.EDITOR) {
                        item {
                            Button(
                                onClick = { showCreateActivity = true },
                                modifier = Modifier.fillMaxWidth().testTag("admin_add_activity_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("নতুন কার্যক্রম / ঐতিহাসিক তথ্য যোগ করুন")
                            }
                        }
                    }
                    items(staffActivities, key = { it.id }) { act ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (staffRole == StaffRoleType.SUPER_ADMIN || staffRole == StaffRoleType.EDITOR) {
                                        editingActivity = act
                                    }
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ActivityStatusBadge(act.parsedStatus)
                                    VerificationBadge(act.parsedVerification)
                                    if (act.archived) {
                                        Text("আর্কাইভড", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                                Text(act.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${BengaliUtils.formatBanglaDateFromIso(act.eventDateIso)} • ${act.village} (ওয়ার্ড ${BengaliUtils.toBanglaDigits(act.ward)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            "আবেদনসমূহ" -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (privateApplications.isEmpty()) {
                        item {
                            Text(
                                text = "এখনও কোনো নাগরিক আবেদন বা অভিযোগ জমা হয়নি।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(privateApplications, key = { it.id }) { app ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { reviewingApp = app }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(app.trackingNumber, fontWeight = FontWeight.Bold)
                                        ApplicationStatusBadge(app.parsedStatus)
                                    }
                                    Text(app.subject, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "আবেদনকারী: ${app.applicantName} • ${app.mobileNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${app.village} • ওয়ার্ড ${BengaliUtils.toBanglaDigits(app.ward)} • ${app.category}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            "ঘোষণা" -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { showAnnouncementDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("নতুন ঘোষণা প্রকাশ করুন")
                    }
                    Text(
                        text = "প্রকাশিত ঘোষণাগুলো হোমপেজের সর্বশেষ আপডেট অংশে সরাসরি প্রদর্শিত হয়।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            "ভূমিকা ও লগ" -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Button(
                            onClick = { showAssignRoleDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("নতুন কর্মকর্তা/সম্পাদক নির্ধারণ")
                        }
                    }
                    item { Text("নিবন্ধিত স্টাফ তালিকা", style = MaterialTheme.typography.titleMedium) }
                    items(staffRolesList, key = { it.id }) { sr ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("${sr.displayName} (${sr.parsedRole.labelBn})", fontWeight = FontWeight.SemiBold)
                                Text(sr.email, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text("অডিট লগ (অপরিবর্তনীয় ইতিহাস)", style = MaterialTheme.typography.titleMedium)
                    }
                    items(auditLogs.take(40), key = { it.id }) { log ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(log.summary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                val timeStr = log.createdAt?.toDate()?.time?.let { BengaliUtils.formatTimestampBn(it) } ?: ""
                                Text(
                                    text = "${log.actorEmail} (${log.action}) • $timeStr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    SetupAndShareGuideCard()
                }
            }
        }
    }

    if (showCreateActivity || editingActivity != null) {
        ActivityEditorDialog(
            initial = editingActivity,
            onDismiss = {
                showCreateActivity = false
                editingActivity = null
            },
            onSave = { id, t, d, date, v, w, cat, et, dept, budget, st, src, ver, pub, arc, thumb, url, docRef ->
                onSaveActivity(id, t, d, date, v, w, cat, et, dept, budget, st, src, ver, pub, arc, thumb, url, docRef)
                showCreateActivity = false
                editingActivity = null
            }
        )
    }

    if (reviewingApp != null) {
        val app = reviewingApp!!
        ApplicationReviewDialog(
            app = app,
            onDismiss = { reviewingApp = null },
            onSave = { st, adminNote, pubNote ->
                onReviewApplication(app.trackingNumber, st, adminNote, pubNote)
                reviewingApp = null
            }
        )
    }

    if (showAnnouncementDialog) {
        AnnouncementDialog(
            onDismiss = { showAnnouncementDialog = false },
            onSave = { t, b, d, p ->
                onAddAnnouncement(t, b, d, p)
                showAnnouncementDialog = false
            }
        )
    }

    if (showAssignRoleDialog) {
        AssignRoleDialog(
            onDismiss = { showAssignRoleDialog = false },
            onSave = { uid, email, name, role ->
                onAssignRole(uid, email, name, role)
                showAssignRoleDialog = false
            }
        )
    }
}

@Composable
private fun SetupAndShareGuideCard() {
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Firebase সেটআপ ও পাবলিক শেয়ার নির্দেশনা", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "১. Cloud Firestore ও Google Sign-In ইতিমধ্যেই যুক্ত করা হয়েছে।\n" +
                    "২. বড় ভিডিও বা PDF আপলোডের জন্য Firebase Console থেকে Firebase Storage সক্রিয় করে Security Rules যুক্ত করুন।\n" +
                    "৩. ডেটা ব্যাকআপের জন্য Google Cloud Console -> Firestore -> Backups চালু রাখুন।\n" +
                    "৪. নিচের বাটনে ক্লিক করে Facebook, Messenger বা WhatsApp-এ পাবলিক লিংক শেয়ার করুন।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = {
                    ReportExporter.shareText(
                        context = context,
                        subject = "রায়কোট দক্ষিণ ইউনিয়ন – উন্নয়ন ও জনসেবা কার্যক্রম",
                        text = "রায়কোট দক্ষিণ ইউনিয়ন পোর্টাল দেখুন ও আবেদন/অভিযোগ জমা দিন:\n$UNION_PUBLIC_BASE_URL"
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("পাবলিক লিংক শেয়ার করুন")
            }
        }
    }
}
