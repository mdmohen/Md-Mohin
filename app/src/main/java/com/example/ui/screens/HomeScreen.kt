package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActivityRecord
import com.example.data.ActivityStatus
import com.example.data.Announcement
import com.example.data.AnnouncementPriority
import com.example.data.EventType
import com.example.data.UNION_PUBLIC_BASE_URL
import com.example.ui.components.ActivityStatusBadge
import com.example.ui.components.EventTypeBadge
import com.example.ui.components.StatSummaryCard
import com.example.ui.components.VerificationBadge
import com.example.ui.theme.StatusCompletedBg
import com.example.ui.theme.StatusCompletedFg
import com.example.ui.theme.StatusOngoingBg
import com.example.ui.theme.StatusOngoingFg
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.StatusPendingFg
import com.example.util.BengaliUtils
import com.example.util.ReportExporter

@Composable
fun HomeScreen(
    activities: List<ActivityRecord>,
    announcements: List<Announcement>,
    onNavigateToTimeline: (ActivityStatus?) -> Unit,
    onNavigateToApply: (Int) -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    onOpenActivity: (ActivityRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val totalRecords = activities.size
    val completedCount = activities.count { it.parsedStatus == ActivityStatus.COMPLETED }
    val ongoingCount = activities.count { it.parsedStatus == ActivityStatus.ONGOING }
    val pendingCount = activities.count { it.parsedStatus == ActivityStatus.PENDING }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Union Banner
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(232.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner),
                        contentDescription = "রায়কোট দক্ষিণ ইউনিয়ন প্রাকৃতিক দৃশ্য",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xE606301D),
                                        Color(0xB80E5938),
                                        Color(0x660E5938)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_raikot_logo_src),
                                    contentDescription = "রায়কোট দক্ষিণ ইউনিয়ন লোগো",
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.2f)),
                                    contentScale = ContentScale.Crop
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "এমপি মোবাশ্বের আলম ভুইঁয়া",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("home_top_title")
                                    )
                                    Text(
                                        text = "রায়কোট দক্ষিণ ইউনিয়ন",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.95f)
                                    )
                                    Text(
                                        text = "নাঙ্গলকোট, কুমিল্লা • বাংলাদেশ",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    ReportExporter.shareText(
                                        context = context,
                                        subject = "রায়কোট দক্ষিণ ইউনিয়ন – উন্নয়ন ও জনসেবা কার্যক্রম",
                                        text = "রায়কোট দক্ষিণ ইউনিয়ন, নাঙ্গলকোট, কুমিল্লার উন্নয়ন ও জনসেবা কার্যক্রম দেখুন ও অনলাইনে আবেদন/অভিযোগ করুন:\n$UNION_PUBLIC_BASE_URL"
                                    )
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.18f))
                                    .testTag("home_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "পোর্টাল শেয়ার করুন",
                                    tint = Color.White
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "উন্নয়ন ও জনসেবা কার্যক্রম",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "তথ্যমূলক ও প্রশাসনিক প্ল্যাটফর্ম (রাজনৈতিক প্রচারণা নয়)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dashboard Metrics 2x2 Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "সারসংক্ষেপ ড্যাশবোর্ড",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatSummaryCard(
                        title = "মোট রেকর্ড",
                        count = totalRecords,
                        accentColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        icon = Icons.Default.FolderCopy,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTimeline(null) }
                    )
                    StatSummaryCard(
                        title = "সম্পন্ন কার্যক্রম",
                        count = completedCount,
                        accentColor = StatusCompletedFg,
                        containerColor = StatusCompletedBg,
                        icon = Icons.Default.CheckCircle,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTimeline(ActivityStatus.COMPLETED) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatSummaryCard(
                        title = "চলমান কার্যক্রম",
                        count = ongoingCount,
                        accentColor = StatusOngoingFg,
                        containerColor = StatusOngoingBg,
                        icon = Icons.Default.Construction,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTimeline(ActivityStatus.ONGOING) }
                    )
                    StatSummaryCard(
                        title = "অপেক্ষমাণ কাজ",
                        count = pendingCount,
                        accentColor = StatusPendingFg,
                        containerColor = StatusPendingBg,
                        icon = Icons.Default.PendingActions,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTimeline(ActivityStatus.PENDING) }
                    )
                }
            }
        }

        // Quick Actions for Ordinary Rural Residents
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "দ্রুত সেবা",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onNavigateToApply(0) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_apply_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("আবেদন করুন", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = { onNavigateToApply(1) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_track_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("অবস্থা যাচাই", maxLines = 1)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onNavigateToReports,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_reports_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("প্রতিবেদন ও PDF", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onNavigateToAdmin,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_admin_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("অ্যাডমিন প্যানেল", maxLines = 1)
                    }
                }
            }
        }

        // Latest Updates & Announcements
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "সর্বশেষ ঘোষণা ও আপডেট",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (announcements.isEmpty()) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = "বর্তমানে কোনো নতুন প্রশাসনিক ঘোষণা প্রকাশিত হয়নি। অনুমোদিত প্রশাসক এখান থেকে ইউনিয়নের জরুরি বিজ্ঞপ্তি প্রকাশ করবেন।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    announcements.take(3).forEach { ann ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (ann.parsedPriority == AnnouncementPriority.IMPORTANT)
                                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = ann.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = BengaliUtils.formatBanglaDateFromIso(ann.dateIso),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = ann.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Public Activity & Historical Timeline Preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ঐতিহাসিক ও কার্যক্রম টাইমলাইন",
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(onClick = { onNavigateToTimeline(null) }) {
                    Text("সব দেখুন")
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        items(activities.take(5), key = { it.id }) { record ->
            TimelineCompactCard(
                record = record,
                onClick = { onOpenActivity(record) }
            )
        }

        item {
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun TimelineCompactCard(
    record: ActivityRecord,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("activity_card_${record.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EventTypeBadge(record.parsedEventType)
                if (record.parsedEventType != EventType.HISTORICAL) {
                    ActivityStatusBadge(record.parsedStatus)
                }
                VerificationBadge(record.parsedVerification)
            }
            Text(
                text = record.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = record.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${BengaliUtils.formatBanglaDateFromIso(record.eventDateIso)} • ${if (record.ward == 0) "সকল ওয়ার্ড" else "ওয়ার্ড ${BengaliUtils.toBanglaDigits(record.ward)}"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
                if (record.budgetBdt > 0L) {
                    Text(
                        text = BengaliUtils.formatBdt(record.budgetBdt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
