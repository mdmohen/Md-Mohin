package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ApplicationStatus
import com.example.data.ApplicationStatusType
import com.example.data.UnionReferenceData
import com.example.ui.components.ApplicationStatusBadge
import com.example.ui.components.BanglaDropdownSelector
import com.example.util.BengaliUtils
import com.example.util.ReportExporter

@Composable
fun ApplicationScreen(
    initialTab: Int = 0,
    isBusy: Boolean,
    lastTrackingNumber: String?,
    trackedStatus: ApplicationStatus?,
    trackingError: String?,
    onClearLastTracking: () -> Unit,
    onSubmitApplication: (
        name: String,
        mobile: String,
        village: String,
        ward: Int,
        category: String,
        subject: String,
        description: String,
        mediaThumbBase64: String?,
        videoFileName: String?,
        documentFileName: String?,
        onResetForm: () -> Unit
    ) -> Unit,
    onTrackApplication: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    // Submission Form state
    var name by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var village by remember { mutableStateOf(UnionReferenceData.commonVillages.first()) }
    var selectedWardLabel by remember { mutableStateOf("ওয়ার্ড ১") }
    var category by remember { mutableStateOf(UnionReferenceData.categories.first()) }
    var subject by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf<String?>(null) }
    var photoName by remember { mutableStateOf<String?>(null) }
    var videoName by remember { mutableStateOf<String?>(null) }
    var documentName by remember { mutableStateOf<String?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }

    // Tracking Lookup state
    var lookupTrackingId by remember { mutableStateOf("") }
    var lookupMobileLast4 by remember { mutableStateOf("") }

    // Zero-Permission Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = BengaliUtils.compressImageToBase64(context, uri)
            if (encoded != null) {
                photoBase64 = encoded
                photoName = BengaliUtils.queryDisplayName(context, uri) ?: "সংযুক্ত_ছবি.jpg"
                formError = null
            } else {
                formError = "ছবিটি সংকুচিত করা যায়নি। অনুগ্রহ করে ছোট আকারের ছবি নির্বাচন করুন।"
            }
        }
    }

    // Zero-Permission Video Picker (metadata stored securely; full video upload requires Firebase Storage)
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            videoName = BengaliUtils.queryDisplayName(context, uri) ?: "সংযুক্ত_ভিডিও.mp4"
        }
    }

    // Zero-Permission Document Picker (SAF)
    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            documentName = BengaliUtils.queryDisplayName(context, uri) ?: "সহায়ক_নথি.pdf"
        }
    }

    val wardOptions = UnionReferenceData.wards.map { "ওয়ার্ড ${BengaliUtils.toBanglaDigits(it)}" }
    val selectedWardNum = BengaliUtils.normalizeDigitsToAscii(selectedWardLabel).filter { it.isDigit() }.toIntOrNull() ?: 1

    if (lastTrackingNumber != null) {
        AlertDialog(
            onDismissRequest = onClearLastTracking,
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = { Text("আবেদন সফলভাবে জমা হয়েছে!") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("আপনার আবেদন/অভিযোগ গোপনীয়তার সাথে গৃহীত হয়েছে। অনুগ্রহ করে নিচের ট্র্যাকিং নম্বরটি সংরক্ষণ করুন:")
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lastTrackingNumber,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            IconButton(onClick = { clipboard.setText(AnnotatedString(lastTrackingNumber)) }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "কপি করুন")
                            }
                        }
                    }
                    Text(
                        text = "অবস্থা যাচাই করতে এই ট্র্যাকিং নম্বর ও আপনার মোবাইল নম্বরের শেষ ৪টি সংখ্যা ব্যবহার করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        lookupTrackingId = lastTrackingNumber
                        activeTab = 1
                        onClearLastTracking()
                    }
                ) {
                    Text("অবস্থা যাচাই করুন")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        ReportExporter.shareText(
                            context,
                            "রায়কোট দক্ষিণ ইউনিয়ন আবেদন ট্র্যাকিং নম্বর: $lastTrackingNumber",
                            "আবেদন ট্র্যাকিং নম্বর"
                        )
                    }
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("শেয়ার")
                }
            }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = activeTab) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text("আবেদন / অভিযোগ জমা") },
                modifier = Modifier.testTag("tab_apply_form")
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text("অবস্থা যাচাই") },
                modifier = Modifier.testTag("tab_track_status")
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (activeTab == 0) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PrivacyTip,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "কোনো অ্যাকাউন্ট ছাড়াই আবেদন করা যাবে। আপনার ব্যক্তিগত নাম ও মোবাইল নম্বর কখনো জনসমক্ষে প্রকাশ করা হবে না।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; formError = null },
                    label = { Text("আবেদনকারীর নাম *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("app_name_input")
                )

                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it; formError = null },
                    label = { Text("মোবাইল নম্বর (যেমন: 017XXXXXXXX) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("app_mobile_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val wardVillageOptions = UnionReferenceData.villagesForWard(selectedWardNum)
                    BanglaDropdownSelector(
                        label = "ওয়ার্ড (১–৯) *",
                        selectedValue = selectedWardLabel,
                        options = wardOptions,
                        onSelected = { newWardLabel ->
                            selectedWardLabel = newWardLabel
                            val newWardNum = BengaliUtils.normalizeDigitsToAscii(newWardLabel).filter { it.isDigit() }.toIntOrNull() ?: 1
                            val newList = UnionReferenceData.villagesForWard(newWardNum)
                            if (village !in newList) village = newList.first()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    BanglaDropdownSelector(
                        label = "গ্রাম *",
                        selectedValue = village,
                        options = wardVillageOptions,
                        onSelected = { village = it },
                        modifier = Modifier.weight(1.3f)
                    )
                }

                BanglaDropdownSelector(
                    label = "আবেদনের ধরন / বিভাগ *",
                    selectedValue = category,
                    options = UnionReferenceData.categories.filter { it != "ঐতিহাসিক ঘটনা" },
                    onSelected = { category = it },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it; formError = null },
                    label = { Text("আবেদনের বিষয় *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("app_subject_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; formError = null },
                    label = { Text("বিস্তারিত বিবরণ *") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth().testTag("app_description_input")
                )

                Text("সংযুক্তি (ঐচ্ছিক)", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ছবি", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ভিডিও", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            docPicker.launch(arrayOf("application/pdf", "image/*", "text/plain"))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("নথি", maxLines = 1)
                    }
                }

                val previewBmp = remember(photoBase64) { BengaliUtils.decodeBase64Bitmap(photoBase64) }
                if (previewBmp != null) {
                    Image(
                        bitmap = previewBmp.asImageBitmap(),
                        contentDescription = "সংযুক্ত ছবি",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                if (photoName != null || videoName != null || documentName != null) {
                    Text(
                        text = listOfNotNull(
                            photoName?.let { "ছবি: $it" },
                            videoName?.let { "ভিডিও রেফারেন্স: $it (ক্লাউড আপলোডের জন্য Firebase Storage প্রয়োজন)" },
                            documentName?.let { "নথি রেফারেন্স: $it" }
                        ).joinToString("\n"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (formError != null) {
                    Text(
                        text = formError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = {
                        val asciiMobile = BengaliUtils.normalizeDigitsToAscii(mobile).replace(Regex("[^0-9+]"), "")
                        when {
                            name.trim().length < 2 -> formError = "অনুগ্রহ করে আপনার পুরো নাম লিখুন।"
                            !BengaliUtils.isValidBangladeshMobile(asciiMobile) -> formError = "সঠিক বাংলাদেশি মোবাইল নম্বর দিন (যেমন: 017XXXXXXXX)।"
                            subject.trim().length < 3 -> formError = "আবেদনের বিষয় লিখুন (কমপক্ষে ৩ অক্ষর)।"
                            description.trim().length < 5 -> formError = "বিস্তারিত বিবরণ লিখুন (কমপক্ষে ৫ অক্ষর)।"
                            else -> {
                                formError = null
                                onSubmitApplication(
                                    name,
                                    mobile,
                                    village,
                                    selectedWardNum,
                                    category,
                                    subject,
                                    description,
                                    photoBase64,
                                    videoName,
                                    documentName
                                ) {
                                    name = ""
                                    mobile = ""
                                    subject = ""
                                    description = ""
                                    photoBase64 = null
                                    photoName = null
                                    videoName = null
                                    documentName = null
                                }
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("submit_application_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("জমা দেওয়া হচ্ছে...")
                    } else {
                        Text("আবেদন / অভিযোগ জমা দিন")
                    }
                }
            } else {
                // Status Tracking Tab
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("আপনার আবেদনের বর্তমান অবস্থা জানুন", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "নিরাপত্তার জন্য ট্র্যাকিং নম্বরের সাথে আপনার মোবাইল নম্বরের শেষ ৪টি সংখ্যা যাচাই করা হয়।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = lookupTrackingId,
                            onValueChange = { lookupTrackingId = it.uppercase() },
                            label = { Text("ট্র্যাকিং নম্বর (যেমন: RK-2026-123456)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("track_id_input")
                        )
                        OutlinedTextField(
                            value = lookupMobileLast4,
                            onValueChange = { if (it.length <= 4) lookupMobileLast4 = it },
                            label = { Text("মোবাইল নম্বরের শেষ ৪টি সংখ্যা") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("track_last4_input")
                        )
                        Button(
                            onClick = { onTrackApplication(lookupTrackingId, lookupMobileLast4) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("check_status_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("অবস্থা যাচাই করুন")
                        }
                    }
                }

                if (trackingError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = trackingError,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                if (trackedStatus != null) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = trackedStatus.trackingNumber,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                ApplicationStatusBadge(trackedStatus.parsedStatus)
                            }
                            Text(
                                text = "বিভাগ: ${trackedStatus.category} • ওয়ার্ড ${BengaliUtils.toBanglaDigits(trackedStatus.ward)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (trackedStatus.publicNote.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "প্রশাসনের আপডেট: ${trackedStatus.publicNote}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            Text("অগ্রগতির ধাপ:", style = MaterialTheme.typography.labelLarge)
                            val steps = listOf(
                                ApplicationStatusType.RECEIVED,
                                ApplicationStatusType.UNDER_REVIEW,
                                ApplicationStatusType.ACCEPTED,
                                ApplicationStatusType.IN_PROGRESS,
                                ApplicationStatusType.COMPLETED
                            )
                            val activeIndex = steps.indexOf(trackedStatus.parsedStatus)
                            steps.forEachIndexed { idx, step ->
                                val reached = idx <= activeIndex && trackedStatus.parsedStatus != ApplicationStatusType.REJECTED
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = step.labelBn,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (idx == activeIndex) FontWeight.Bold else FontWeight.Normal,
                                        color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
