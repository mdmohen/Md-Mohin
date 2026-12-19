package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ActivityRecord
import com.example.data.ActivityStatus
import com.example.data.UnionReferenceData
import com.example.ui.components.BanglaDropdownSelector
import com.example.util.BengaliUtils
import com.example.util.ReportExporter

private enum class ReportPeriod(val labelBn: String) {
    ALL("সকল"),
    DAILY("দৈনিক"),
    MONTHLY("মাসিক"),
    YEARLY("বার্ষিক"),
    COMPLETED("সম্পন্ন কাজ"),
    PENDING("অপেক্ষমাণ কাজ")
}

@Composable
fun ReportsScreen(
    activities: List<ActivityRecord>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedPeriod by remember { mutableStateOf(ReportPeriod.ALL) }
    var selectedWardLabel by remember { mutableStateOf("সকল ওয়ার্ড") }
    var selectedVillage by remember { mutableStateOf("সকল গ্রাম") }
    var statusFeedback by remember { mutableStateOf<String?>(null) }

    val wardOptions = listOf("সকল ওয়ার্ড") + UnionReferenceData.wards.map { "ওয়ার্ড ${BengaliUtils.toBanglaDigits(it)}" }
    val wardNum = if (selectedWardLabel == "সকল ওয়ার্ড") null
    else BengaliUtils.normalizeDigitsToAscii(selectedWardLabel).filter { it.isDigit() }.toIntOrNull()
    val villageOptions = listOf("সকল গ্রাম") + if (wardNum != null && UnionReferenceData.wardVillages.containsKey(wardNum)) {
        UnionReferenceData.villagesForWard(wardNum)
    } else {
        UnionReferenceData.commonVillages.filter { it != "সকল গ্রাম" }
    }
    val today = BengaliUtils.todayIso()
    val thisMonth = today.take(7)
    val thisYear = today.take(4)

    val reportRecords = remember(activities, selectedPeriod, wardNum, selectedVillage) {
        activities.filter { r ->
            val periodMatch = when (selectedPeriod) {
                ReportPeriod.ALL -> true
                ReportPeriod.DAILY -> r.eventDateIso == today
                ReportPeriod.MONTHLY -> r.eventDateIso.startsWith(thisMonth)
                ReportPeriod.YEARLY -> r.eventDateIso.startsWith(thisYear)
                ReportPeriod.COMPLETED -> r.parsedStatus == ActivityStatus.COMPLETED
                ReportPeriod.PENDING -> r.parsedStatus == ActivityStatus.PENDING
            }
            val wardMatch = wardNum == null || r.ward == wardNum || r.ward == 0
            val villageMatch = selectedVillage == "সকল গ্রাম" || r.village == selectedVillage || r.village == "সকল গ্রাম"
            periodMatch && wardMatch && villageMatch
        }.sortedByDescending { it.eventDateIso }
    }

    val totalBudget = reportRecords.sumOf { it.budgetBdt }
    val wardBreakdown = remember(reportRecords) {
        (0..9).mapNotNull { w ->
            val count = reportRecords.count { it.ward == w }
            if (count > 0) w to count else null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("প্রতিবেদন ও এক্সপোর্ট কেন্দ্র", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "দৈনিক, মাসিক, বার্ষিক, ওয়ার্ডভিত্তিক ও গ্রামভিত্তিক প্রতিবেদন PDF, Excel (.CSV) অথবা প্রিন্ট আকারে সংগ্রহ করুন।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReportPeriod.entries.forEach { period ->
                FilterChip(
                    selected = selectedPeriod == period,
                    onClick = { selectedPeriod = period },
                    label = { Text(period.labelBn) }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BanglaDropdownSelector(
                label = "ওয়ার্ড নির্বাচন",
                selectedValue = selectedWardLabel,
                options = wardOptions,
                onSelected = { selectedWardLabel = it },
                modifier = Modifier.weight(1f)
            )
            BanglaDropdownSelector(
                label = "গ্রাম নির্বাচন",
                selectedValue = selectedVillage,
                options = villageOptions,
                onSelected = { selectedVillage = it },
                modifier = Modifier.weight(1f)
            )
        }

        // Summary Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("নির্বাচিত প্রতিবেদনের সারসংক্ষেপ", style = MaterialTheme.typography.titleMedium)
                Text("মোট রেকর্ড: ${BengaliUtils.toBanglaDigits(reportRecords.size)} টি")
                Text("সম্পন্ন: ${BengaliUtils.toBanglaDigits(reportRecords.count { it.parsedStatus == ActivityStatus.COMPLETED })} | চলমান: ${BengaliUtils.toBanglaDigits(reportRecords.count { it.parsedStatus == ActivityStatus.ONGOING })} | অপেক্ষমাণ: ${BengaliUtils.toBanglaDigits(reportRecords.count { it.parsedStatus == ActivityStatus.PENDING })}")
                Text(
                    text = "মোট প্রাক্কলিত/অনুমোদিত বাজেট: ${BengaliUtils.formatBdt(totalBudget)}",
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Export Actions
        val reportTitle = "${selectedPeriod.labelBn} প্রতিবেদন ($selectedWardLabel)"
        val reportSubtitle = "প্রস্তুতের তারিখ: ${BengaliUtils.formatBanglaDateFromIso(today)} • মোট রেকর্ড: ${BengaliUtils.toBanglaDigits(reportRecords.size)}"

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    val file = ReportExporter.generatePdfReport(context, reportTitle, reportSubtitle, reportRecords)
                    ReportExporter.shareFile(context, file, "application/pdf", "PDF প্রতিবেদন শেয়ার করুন")
                    statusFeedback = "PDF প্রতিবেদন তৈরি হয়েছে।"
                },
                modifier = Modifier.weight(1f).testTag("export_pdf_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("PDF", maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    val file = ReportExporter.generateCsvReport(context, reportTitle, reportRecords)
                    ReportExporter.shareFile(context, file, "text/csv", "Excel/CSV প্রতিবেদন শেয়ার করুন")
                    statusFeedback = "Excel (UTF-8 CSV) ফাইল তৈরি হয়েছে।"
                },
                modifier = Modifier.weight(1f).testTag("export_excel_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Excel", maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    val file = ReportExporter.generatePdfReport(context, reportTitle, reportSubtitle, reportRecords)
                    ReportExporter.printPdf(context, file, reportTitle)
                    statusFeedback = "প্রিন্ট প্রিভিউ খোলা হয়েছে।"
                },
                modifier = Modifier.weight(1f).testTag("print_report_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("প্রিন্ট", maxLines = 1)
            }
        }

        if (statusFeedback != null) {
            Text(
                text = statusFeedback!!,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Ward Breakdown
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
                Text("ওয়ার্ডভিত্তিক পরিসংখ্যান", style = MaterialTheme.typography.titleMedium)
                if (wardBreakdown.isEmpty()) {
                    Text(
                        text = "এই পরিসরে কোনো রেকর্ড নেই।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    wardBreakdown.forEachIndexed { idx, (ward, count) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (ward == 0) "সকল ওয়ার্ড / ইউনিয়নব্যাপী" else "ওয়ার্ড ${BengaliUtils.toBanglaDigits(ward)}")
                            Text("${BengaliUtils.toBanglaDigits(count)} টি", fontWeight = FontWeight.SemiBold)
                        }
                        if (idx < wardBreakdown.lastIndex) HorizontalDivider()
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
    }
}
