package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ActivityRecord
import com.example.data.ActivityStatus
import com.example.data.AnnouncementPriority
import com.example.data.ApplicationStatusType
import com.example.data.EventType
import com.example.data.PrivateApplication
import com.example.data.StaffRoleType
import com.example.data.UnionReferenceData
import com.example.data.VerificationStatus
import com.example.ui.components.BanglaDropdownSelector
import com.example.util.BengaliUtils

@Composable
fun ActivityEditorDialog(
    initial: ActivityRecord?,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        title: String,
        description: String,
        dateIso: String,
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
        documentRefName: String?
    ) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var dateIso by remember { mutableStateOf(initial?.eventDateIso ?: BengaliUtils.todayIso()) }
    var village by remember { mutableStateOf(initial?.village ?: UnionReferenceData.commonVillages.first()) }
    var wardLabel by remember {
        mutableStateOf(
            if (initial == null || initial.ward == 0) "সকল ওয়ার্ড"
            else "ওয়ার্ড ${BengaliUtils.toBanglaDigits(initial.ward)}"
        )
    }
    var category by remember { mutableStateOf(initial?.category ?: UnionReferenceData.categories.first()) }
    var eventType by remember { mutableStateOf(initial?.parsedEventType ?: EventType.DEVELOPMENT) }
    var department by remember { mutableStateOf(initial?.department ?: "") }
    var budgetText by remember { mutableStateOf((initial?.budgetBdt ?: 0L).toString()) }
    var status by remember { mutableStateOf(initial?.parsedStatus ?: ActivityStatus.PENDING) }
    var sourceRef by remember { mutableStateOf(initial?.sourceRef ?: "") }
    var verification by remember { mutableStateOf(initial?.parsedVerification ?: VerificationStatus.PENDING_VERIFICATION) }
    var published by remember { mutableStateOf(initial?.published ?: true) }
    var archived by remember { mutableStateOf(initial?.archived ?: false) }
    var thumbBase64 by remember { mutableStateOf(initial?.mediaThumbBase64) }
    var externalUrl by remember { mutableStateOf(initial?.mediaExternalUrl ?: "") }
    var documentRefName by remember { mutableStateOf(initial?.documentRefName ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            thumbBase64 = BengaliUtils.compressImageToBase64(context, uri)
        }
    }

    val wardOptions = listOf("সকল ওয়ার্ড") + UnionReferenceData.wards.map { "ওয়ার্ড ${BengaliUtils.toBanglaDigits(it)}" }
    val wardNum = if (wardLabel == "সকল ওয়ার্ড") 0
    else BengaliUtils.normalizeDigitsToAscii(wardLabel).filter { it.isDigit() }.toIntOrNull() ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "নতুন কার্যক্রম যোগ করুন" else "কার্যক্রম সম্পাদনা") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("শিরোনাম *") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("বিস্তারিত বিবরণ *") }, minLines = 3)
                OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("তারিখ (YYYY-MM-DD) *") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val dialogVillages = if (wardNum == 0) UnionReferenceData.commonVillages
                    else UnionReferenceData.villagesForWard(wardNum)
                    BanglaDropdownSelector(
                        label = "ওয়ার্ড",
                        selectedValue = wardLabel,
                        options = wardOptions,
                        onSelected = { newWardLabel ->
                            wardLabel = newWardLabel
                            val newNum = if (newWardLabel == "সকল ওয়ার্ড") 0
                            else BengaliUtils.normalizeDigitsToAscii(newWardLabel).filter { it.isDigit() }.toIntOrNull() ?: 0
                            val nextList = if (newNum == 0) UnionReferenceData.commonVillages else UnionReferenceData.villagesForWard(newNum)
                            if (village !in nextList) village = nextList.first()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    BanglaDropdownSelector(
                        label = "গ্রাম",
                        selectedValue = village,
                        options = dialogVillages,
                        onSelected = { village = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                BanglaDropdownSelector(
                    label = "বিভাগ",
                    selectedValue = category,
                    options = UnionReferenceData.categories,
                    onSelected = { category = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BanglaDropdownSelector(
                        label = "ধরন",
                        selectedValue = eventType.labelBn,
                        options = EventType.entries.map { it.labelBn },
                        onSelected = { lbl -> eventType = EventType.entries.first { it.labelBn == lbl } },
                        modifier = Modifier.weight(1f)
                    )
                    BanglaDropdownSelector(
                        label = "অবস্থা",
                        selectedValue = status.labelBn,
                        options = ActivityStatus.entries.map { it.labelBn },
                        onSelected = { lbl -> status = ActivityStatus.entries.first { it.labelBn == lbl } },
                        modifier = Modifier.weight(1f)
                    )
                }
                BanglaDropdownSelector(
                    label = "যাচাইকরণ অবস্থা",
                    selectedValue = verification.labelBn,
                    options = VerificationStatus.entries.map { it.labelBn },
                    onSelected = { lbl -> verification = VerificationStatus.entries.first { it.labelBn == lbl } }
                )
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it },
                    label = { Text("বাজেট (বাংলাদেশি টাকা)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(value = department, onValueChange = { department = it }, label = { Text("দায়িত্বপ্রাপ্ত দপ্তর/ব্যক্তি (ঐচ্ছিক)") }, singleLine = true)
                OutlinedTextField(value = sourceRef, onValueChange = { sourceRef = it }, label = { Text("উৎস / রেফারেন্স *") }, singleLine = true)
                OutlinedTextField(value = documentRefName, onValueChange = { documentRefName = it }, label = { Text("নথির নাম/রেফারেন্স (ঐচ্ছিক)") }, singleLine = true)
                OutlinedTextField(value = externalUrl, onValueChange = { externalUrl = it }, label = { Text("বাহ্যিক HTTPS মিডিয়া লিংক (ঐচ্ছিক)") }, singleLine = true)
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (!thumbBase64.isNullOrBlank()) "ছবি যুক্ত করা হয়েছে" else "ছবি নির্বাচন করুন")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = published, onCheckedChange = { published = it })
                    Text("জনসমক্ষে প্রকাশ করুন")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = archived, onCheckedChange = { archived = it })
                    Text("আর্কাইভ করুন")
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val budget = BengaliUtils.normalizeDigitsToAscii(budgetText).filter { it.isDigit() }.toLongOrNull() ?: 0L
                    when {
                        title.trim().length < 3 -> errorMsg = "শিরোনাম অন্তত ৩ অক্ষরের হতে হবে।"
                        description.trim().length < 5 -> errorMsg = "বিস্তারিত অন্তত ৫ অক্ষরের হতে হবে।"
                        !BengaliUtils.isValidIsoDate(dateIso.trim()) -> errorMsg = "সঠিক তারিখ (YYYY-MM-DD) দিন।"
                        sourceRef.trim().isEmpty() -> errorMsg = "উৎস বা রেফারেন্স লিখুন।"
                        else -> onSave(
                            initial?.id, title, description, dateIso, village, wardNum, category,
                            eventType, department.takeIf { it.isNotBlank() }, budget, status, sourceRef,
                            verification, published, archived, thumbBase64, externalUrl.takeIf { it.isNotBlank() },
                            documentRefName.takeIf { it.isNotBlank() }
                        )
                    }
                }
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
fun ApplicationReviewDialog(
    app: PrivateApplication,
    onDismiss: () -> Unit,
    onSave: (ApplicationStatusType, String, String) -> Unit
) {
    var selectedStatus by remember { mutableStateOf(app.parsedStatus) }
    var adminNote by remember { mutableStateOf(app.adminNote) }
    var publicNote by remember { mutableStateOf(app.publicNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("আবেদন পর্যালোচনা: ${app.trackingNumber}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("আবেদনকারী (গোপনীয়): ${app.applicantName}")
                Text("মোবাইল (গোপনীয়): ${app.mobileNumber}")
                Text("গ্রাম: ${app.village} • ওয়ার্ড ${BengaliUtils.toBanglaDigits(app.ward)}")
                Text("বিভাগ: ${app.category}")
                Text("বিষয়: ${app.subject}", style = MaterialTheme.typography.titleSmall)
                Text(app.description, style = MaterialTheme.typography.bodySmall)
                if (!app.videoFileName.isNullOrBlank()) Text("ভিডিও: ${app.videoFileName}", style = MaterialTheme.typography.labelSmall)
                if (!app.documentFileName.isNullOrBlank()) Text("নথি: ${app.documentFileName}", style = MaterialTheme.typography.labelSmall)

                BanglaDropdownSelector(
                    label = "নতুন অবস্থা",
                    selectedValue = selectedStatus.labelBn,
                    options = ApplicationStatusType.entries.map { it.labelBn },
                    onSelected = { lbl -> selectedStatus = ApplicationStatusType.entries.first { it.labelBn == lbl } }
                )
                OutlinedTextField(
                    value = adminNote,
                    onValueChange = { adminNote = it },
                    label = { Text("অভ্যন্তরীণ প্রশাসনিক নোট (গোপনীয়)") },
                    minLines = 2
                )
                OutlinedTextField(
                    value = publicNote,
                    onValueChange = { publicNote = it },
                    label = { Text("আবেদনকারীর জন্য আপডেট বার্তা (ব্যক্তিগত তথ্য দেবেন না)") },
                    minLines = 2
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(selectedStatus, adminNote, publicNote) }) {
                Text("হালনাগাদ করুন")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
fun AnnouncementDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, AnnouncementPriority) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var dateIso by remember { mutableStateOf(BengaliUtils.todayIso()) }
    var priority by remember { mutableStateOf(AnnouncementPriority.NORMAL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন ঘোষণা প্রকাশ") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("শিরোনাম *") }, singleLine = true)
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("বিস্তারিত *") }, minLines = 3)
                OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("তারিখ (YYYY-MM-DD)") }, singleLine = true)
                BanglaDropdownSelector(
                    label = "গুরুত্ব",
                    selectedValue = priority.labelBn,
                    options = AnnouncementPriority.entries.map { it.labelBn },
                    onSelected = { lbl -> priority = AnnouncementPriority.entries.first { it.labelBn == lbl } }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().length >= 3 && body.trim().length >= 5 && BengaliUtils.isValidIsoDate(dateIso.trim())) {
                        onSave(title, body, dateIso, priority)
                    }
                }
            ) { Text("প্রকাশ করুন") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
fun AssignRoleDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, StaffRoleType) -> Unit
) {
    var uid by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(StaffRoleType.EDITOR) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("স্টাফ ভূমিকা নির্ধারণ") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = uid, onValueChange = { uid = it }, label = { Text("ব্যবহারকারীর UID *") }, singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("গুগল ইমেইল *") }, singleLine = true)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("পূর্ণ নাম *") }, singleLine = true)
                BanglaDropdownSelector(
                    label = "ভূমিকা",
                    selectedValue = role.labelBn,
                    options = StaffRoleType.entries.map { it.labelBn },
                    onSelected = { lbl -> role = StaffRoleType.entries.first { it.labelBn == lbl } }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (uid.trim().length >= 4 && email.contains("@") && name.trim().isNotEmpty()) {
                        onSave(uid, email, name, role)
                    }
                }
            ) { Text("নির্ধারণ করুন") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}
