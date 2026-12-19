package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GalleryItem
import com.example.data.GalleryType
import com.example.data.MediaKind
import com.example.data.StaffRoleType
import com.example.data.UnionReferenceData
import com.example.ui.components.BanglaDropdownSelector
import com.example.ui.components.EmptyRecordsView
import com.example.ui.components.MediaThumbnail
import com.example.util.BengaliUtils

@Composable
fun GalleryScreen(
    items: List<GalleryItem>,
    staffRole: StaffRoleType?,
    onAddGalleryItem: (
        title: String,
        caption: String?,
        galleryType: GalleryType,
        mediaKind: MediaKind,
        dateIso: String,
        ward: Int,
        thumbBase64: String?,
        mediaUrl: String?
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var previewItem by remember { mutableStateOf<GalleryItem?>(null) }
    var showUploadDialog by remember { mutableStateOf(false) }

    val types = listOf(GalleryType.DEVELOPMENT, GalleryType.COMPLAINT, GalleryType.COMPLETED)
    val activeType = types[selectedTab]
    val filtered = remember(items, activeType) {
        items.filter { it.parsedGalleryType == activeType }
    }

    val canUpload = staffRole == StaffRoleType.SUPER_ADMIN ||
        staffRole == StaffRoleType.EDITOR ||
        (staffRole == StaffRoleType.REVIEWER && activeType == GalleryType.COMPLAINT)

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                types.forEachIndexed { idx, type ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(type.labelBn, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                EmptyRecordsView(
                    title = "${activeType.labelBn} গ্যালারি খালি",
                    message = "এখনও কোনো অনুমোদিত ছবি বা ভিডিও যুক্ত করা হয়নি। শুধুমাত্র অনুমোদিত প্রশাসক যাচাইকৃত মিডিয়া আপলোড করতে পারবেন।",
                    actionLabel = if (canUpload) "মিডিয়া যুক্ত করুন" else null,
                    onAction = if (canUpload) ({ showUploadDialog = true }) else null
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { item ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.clickable { previewItem = item }
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(4f / 3f)
                                ) {
                                    MediaThumbnail(
                                        base64 = item.thumbBase64,
                                        externalUrl = item.mediaUrl,
                                        contentDescription = item.title,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (item.parsedMediaKind == MediaKind.VIDEO) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.25f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayCircle,
                                                contentDescription = "ভিডিও",
                                                tint = Color.White,
                                                modifier = Modifier.size(40.dp)
                                            )
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${BengaliUtils.formatBanglaDateFromIso(item.eventDateIso)} • ${if (item.ward == 0) "সকল ওয়ার্ড" else "ওয়ার্ড ${BengaliUtils.toBanglaDigits(item.ward)}"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (canUpload) {
            FloatingActionButton(
                onClick = { showUploadDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = "গ্যালারিতে মিডিয়া যোগ করুন")
            }
        }
    }

    if (previewItem != null) {
        val item = previewItem!!
        AlertDialog(
            onDismissRequest = { previewItem = null },
            title = { Text(item.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MediaThumbnail(
                        base64 = item.thumbBase64,
                        externalUrl = item.mediaUrl,
                        contentDescription = item.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${item.parsedGalleryType.labelBn} • ${item.parsedMediaKind.labelBn} • ${BengaliUtils.formatBanglaDateFromIso(item.eventDateIso)}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (!item.caption.isNullOrBlank()) {
                        Text(item.caption, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (!item.mediaUrl.isNullOrBlank()) {
                        Text(
                            text = "মিডিয়া লিংক: ${item.mediaUrl}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { previewItem = null }) { Text("বন্ধ করুন") }
            }
        )
    }

    if (showUploadDialog) {
        GalleryUploadDialog(
            defaultType = activeType,
            onDismiss = { showUploadDialog = false },
            onSave = { title, caption, type, kind, dateIso, ward, thumb, url ->
                onAddGalleryItem(title, caption, type, kind, dateIso, ward, thumb, url)
                showUploadDialog = false
            }
        )
    }
}

@Composable
private fun GalleryUploadDialog(
    defaultType: GalleryType,
    onDismiss: () -> Unit,
    onSave: (String, String?, GalleryType, MediaKind, String, Int, String?, String?) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var dateIso by remember { mutableStateOf(BengaliUtils.todayIso()) }
    var wardLabel by remember { mutableStateOf("সকল ওয়ার্ড") }
    var mediaKindLabel by remember { mutableStateOf(MediaKind.PHOTO.labelBn) }
    var mediaUrl by remember { mutableStateOf("") }
    var thumbBase64 by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            thumbBase64 = BengaliUtils.compressImageToBase64(context, uri)
        }
    }

    val wardOptions = listOf("সকল ওয়ার্ড") + UnionReferenceData.wards.map { "ওয়ার্ড ${BengaliUtils.toBanglaDigits(it)}" }
    val wardNum = if (wardLabel == "সকল ওয়ার্ড") 0
    else BengaliUtils.normalizeDigitsToAscii(wardLabel).filter { it.isDigit() }.toIntOrNull() ?: 0
    val mediaKind = MediaKind.entries.firstOrNull { it.labelBn == mediaKindLabel } ?: MediaKind.PHOTO

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${defaultType.labelBn} মিডিয়া যোগ") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("শিরোনাম *") }, singleLine = true)
                OutlinedTextField(value = caption, onValueChange = { caption = it }, label = { Text("বর্ণনা (ঐচ্ছিক)") }, minLines = 2)
                BanglaDropdownSelector(
                    label = "ধরন",
                    selectedValue = mediaKindLabel,
                    options = MediaKind.entries.map { it.labelBn },
                    onSelected = { mediaKindLabel = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateIso,
                        onValueChange = { dateIso = it },
                        label = { Text("তারিখ") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    BanglaDropdownSelector(
                        label = "ওয়ার্ড",
                        selectedValue = wardLabel,
                        options = wardOptions,
                        onSelected = { wardLabel = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (thumbBase64 != null) "ছবি নির্বাচিত হয়েছে" else "ছবি নির্বাচন করুন")
                }
                OutlinedTextField(
                    value = mediaUrl,
                    onValueChange = { mediaUrl = it },
                    label = { Text("বাহ্যিক HTTPS ভিডিও/ছবির লিংক (ঐচ্ছিক)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().length >= 2 && BengaliUtils.isValidIsoDate(dateIso.trim())) {
                        onSave(title, caption.takeIf { it.isNotBlank() }, defaultType, mediaKind, dateIso, wardNum, thumbBase64, mediaUrl.takeIf { it.isNotBlank() })
                    }
                }
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
