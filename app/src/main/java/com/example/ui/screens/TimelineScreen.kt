package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ActivityRecord
import com.example.data.ActivityStatus
import com.example.data.ActivityUpdate
import com.example.data.EventType
import com.example.data.StaffRoleType
import com.example.data.UNION_PUBLIC_BASE_URL
import com.example.data.UnionReferenceData
import com.example.ui.components.ActivityStatusBadge
import com.example.ui.components.BanglaDropdownSelector
import com.example.ui.components.EmptyRecordsView
import com.example.ui.components.EventTypeBadge
import com.example.ui.components.MediaThumbnail
import com.example.ui.components.VerificationBadge
import com.example.util.BengaliUtils
import com.example.util.ReportExporter

@Composable
fun TimelineScreen(
    activities: List<ActivityRecord>,
    initialStatusFilter: ActivityStatus? = null,
    onOpenActivity: (ActivityRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatus by remember(initialStatusFilter) { mutableStateOf(initialStatusFilter) }
    var selectedWardLabel by remember { mutableStateOf("সকল ওয়ার্ড") }
    var selectedVillage by remember { mutableStateOf("সকল গ্রাম") }
    var selectedCategory by remember { mutableStateOf("সকল বিভাগ") }
    var dateFromIso by remember { mutableStateOf("") }
    var showAdvancedFilters by remember { mutableStateOf(false) }
    var visibleCount by remember { mutableIntStateOf(20) }

    val wardOptions = listOf("সকল ওয়ার্ড") + UnionReferenceData.wards.map { "ওয়ার্ড ${BengaliUtils.toBanglaDigits(it)}" }
    val selectedWardNum = if (selectedWardLabel == "সকল ওয়ার্ড") null
    else BengaliUtils.normalizeDigitsToAscii(selectedWardLabel).filter { it.isDigit() }.toIntOrNull()
    val villageOptions = listOf("সকল গ্রাম") + if (selectedWardNum != null && UnionReferenceData.wardVillages.containsKey(selectedWardNum)) {
        UnionReferenceData.villagesForWard(selectedWardNum)
    } else {
        UnionReferenceData.commonVillages.filter { it != "সকল গ্রাম" }
    }
    val categoryOptions = listOf("সকল বিভাগ") + UnionReferenceData.categories

    val filtered = remember(
        activities,
        searchQuery,
        selectedStatus,
        selectedWardNum,
        selectedVillage,
        selectedCategory,
        dateFromIso
    ) {
        activities.filter { r ->
            val matchesQuery = searchQuery.isBlank() ||
                r.title.contains(searchQuery, ignoreCase = true) ||
                r.description.contains(searchQuery, ignoreCase = true) ||
                r.village.contains(searchQuery, ignoreCase = true) ||
                r.category.contains(searchQuery, ignoreCase = true)
            val matchesStatus = selectedStatus == null || r.parsedStatus == selectedStatus
            val matchesWard = selectedWardNum == null || r.ward == selectedWardNum || r.ward == 0
            val matchesVillage = selectedVillage == "সকল গ্রাম" || r.village == selectedVillage || r.village == "সকল গ্রাম"
            val matchesCategory = selectedCategory == "সকল বিভাগ" || r.category == selectedCategory
            val matchesDate = dateFromIso.isBlank() || r.eventDateIso >= dateFromIso.trim()
            matchesQuery && matchesStatus && matchesWard && matchesVillage && matchesCategory && matchesDate
        }.sortedByDescending { it.eventDateIso }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("শিরোনাম, গ্রাম বা বিষয় লিখুন...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "মুছে ফেলুন")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("timeline_search_input")
            )
            OutlinedButton(
                onClick = { showAdvancedFilters = !showAdvancedFilters },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(54.dp)
            ) {
                Icon(Icons.Default.FilterList, contentDescription = "ফিল্টার")
            }
        }

        // Status chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedStatus == null,
                onClick = { selectedStatus = null },
                label = { Text("সকল (${BengaliUtils.toBanglaDigits(activities.size)})") }
            )
            ActivityStatus.entries.forEach { status ->
                val count = activities.count { it.parsedStatus == status }
                FilterChip(
                    selected = selectedStatus == status,
                    onClick = { selectedStatus = if (selectedStatus == status) null else status },
                    label = { Text("${status.labelBn} (${BengaliUtils.toBanglaDigits(count)})") }
                )
            }
        }

        if (showAdvancedFilters) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BanglaDropdownSelector(
                            label = "ওয়ার্ড",
                            selectedValue = selectedWardLabel,
                            options = wardOptions,
                            onSelected = { selectedWardLabel = it },
                            modifier = Modifier.weight(1f)
                        )
                        BanglaDropdownSelector(
                            label = "গ্রাম",
                            selectedValue = selectedVillage,
                            options = villageOptions,
                            onSelected = { selectedVillage = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BanglaDropdownSelector(
                            label = "বিভাগ",
                            selectedValue = selectedCategory,
                            options = categoryOptions,
                            onSelected = { selectedCategory = it },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dateFromIso,
                            onValueChange = { dateFromIso = it },
                            label = { Text("তারিখ হতে (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    TextButton(
                        onClick = {
                            selectedStatus = null
                            selectedWardLabel = "সকল ওয়ার্ড"
                            selectedVillage = "সকল গ্রাম"
                            selectedCategory = "সকল বিভাগ"
                            dateFromIso = ""
                            searchQuery = ""
                        }
                    ) {
                        Text("সব ফিল্টার রিসেট করুন")
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            EmptyRecordsView(
                title = "কোনো রেকর্ড পাওয়া যায়নি",
                message = "অনুসন্ধান বা ফিল্টার পরিবর্তন করে আবার চেষ্টা করুন। এই পোর্টালে কোনো ভুয়া উন্নয়ন প্রকল্প সংযুক্ত করা হয়নি।"
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filtered.take(visibleCount), key = { it.id }) { record ->
                    TimelineCompactCard(
                        record = record,
                        onClick = { onOpenActivity(record) }
                    )
                }
                if (filtered.size > visibleCount) {
                    item {
                        OutlinedButton(
                            onClick = { visibleCount += 20 },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("আরও রেকর্ড দেখুন (${BengaliUtils.toBanglaDigits(filtered.size - visibleCount)}টি বাকি)")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActivityDetailView(
    record: ActivityRecord,
    updates: List<ActivityUpdate>,
    staffRole: StaffRoleType?,
    onBack: () -> Unit,
    onLoadUpdates: (String) -> Unit,
    onAddProgressUpdate: (String, String, ActivityStatus) -> Unit
) {
    val context = LocalContext.current
    var newNote by remember { mutableStateOf("") }

    BackHandler(onBack = onBack)

    LaunchedEffect(record.id) {
        onLoadUpdates(record.id)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                Spacer(Modifier.width(6.dp))
                Text("তালিকায় ফিরুন")
            }
            IconButton(
                onClick = {
                    val shareBody = """
                        ${record.title}
                        তারিখ: ${BengaliUtils.formatBanglaDateFromIso(record.eventDateIso)}
                        এলাকা: ${record.village} (${if (record.ward == 0) "সকল ওয়ার্ড" else "ওয়ার্ড ${BengaliUtils.toBanglaDigits(record.ward)}"})
                        অবস্থা: ${record.parsedStatus.labelBn} | যাচাইকরণ: ${record.parsedVerification.labelBn}
                        বিস্তারিত: ${record.description}
                        সূত্র: $UNION_PUBLIC_BASE_URL
                    """.trimIndent()
                    ReportExporter.shareText(context, shareBody, record.title)
                }
            ) {
                Icon(Icons.Default.Share, contentDescription = "শেয়ার করুন")
            }
        }

        if (!record.mediaThumbBase64.isNullOrBlank() || !record.mediaExternalUrl.isNullOrBlank()) {
            MediaThumbnail(
                base64 = record.mediaThumbBase64,
                externalUrl = record.mediaExternalUrl,
                contentDescription = record.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            EventTypeBadge(record.parsedEventType)
            if (record.parsedEventType != EventType.HISTORICAL) {
                ActivityStatusBadge(record.parsedStatus)
            }
            VerificationBadge(record.parsedVerification)
        }

        Text(
            text = record.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailRow("তারিখ", BengaliUtils.formatBanglaDateFromIso(record.eventDateIso))
                DetailRow("গ্রাম", record.village)
                DetailRow("ওয়ার্ড", if (record.ward == 0) "সকল ওয়ার্ড" else "ওয়ার্ড ${BengaliUtils.toBanglaDigits(record.ward)}")
                DetailRow("বিভাগ", record.category)
                if (!record.department.isNullOrBlank()) {
                    DetailRow("দায়িত্বপ্রাপ্ত দপ্তর/ব্যক্তি", record.department)
                }
                if (record.budgetBdt > 0L) {
                    DetailRow("প্রাক্কলিত/অনুমোদিত বাজেট", BengaliUtils.formatBdt(record.budgetBdt))
                }
                DetailRow("উৎস / রেফারেন্স", record.sourceRef)
                if (!record.documentRefName.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("নথি: ${record.documentRefName}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        Text("বিস্তারিত বিবরণ", style = MaterialTheme.typography.titleMedium)
        Text(
            text = record.description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        HorizontalDivider()
        Text("অগ্রগতির ইতিহাস ও আপডেট", style = MaterialTheme.typography.titleMedium)

        if (updates.isEmpty()) {
            Text(
                text = "এখনও কোনো অতিরিক্ত অগ্রগতি নোট যুক্ত করা হয়নি।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            updates.forEach { upd ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(upd.note, style = MaterialTheme.typography.bodyMedium)
                        val millis = upd.createdAt?.toDate()?.time
                        Text(
                            text = "${ActivityStatus.safeValueOf(upd.statusSnapshot).labelBn}${if (millis != null) " • ${BengaliUtils.formatTimestampBn(millis)}" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (staffRole == StaffRoleType.SUPER_ADMIN || staffRole == StaffRoleType.EDITOR) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("নতুন অগ্রগতির নোট যুক্ত করুন (প্রশাসক)", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = newNote,
                        onValueChange = { newNote = it },
                        label = { Text("অগ্রগতির বিবরণ") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (newNote.trim().length >= 2) {
                                onAddProgressUpdate(record.id, newNote, record.parsedStatus)
                                newNote = ""
                            }
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("নোট যোগ করুন")
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.4f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(0.6f)
        )
    }
}
