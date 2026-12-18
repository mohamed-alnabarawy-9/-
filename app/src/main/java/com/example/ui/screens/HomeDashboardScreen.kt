package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PrayerTimeCalculator
import com.example.model.AppSection
import com.example.model.PrayerTimeEntry
import com.example.model.UserProfile
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import java.util.Calendar
import java.util.TimeZone

private val UPPER_PRIMARY_SHORTCUTS = listOf(
    AppSection.QURAN,
    AppSection.SHEIKH,
    AppSection.PRAYERS,
    AppSection.LEARN_PRAYER
)

private val MIDDLE_PRACTICE_SHORTCUTS = listOf(
    AppSection.VOICE_QUALITY,
    AppSection.DUA
)

private val LOWER_KNOWLEDGE_SHORTCUTS = listOf(
    AppSection.HADITH,
    AppSection.CONCEPT_CORRECTION,
    AppSection.DAILY_INFO,
    AppSection.ENCYCLOPEDIA
)

@Composable
fun HomeDashboardScreen(
    profile: UserProfile?,
    prayers: List<PrayerTimeEntry>,
    onOpenSettings: () -> Unit,
    onNavigateSection: (AppSection) -> Unit
) {
    val nextPrayer = remember(prayers) { prayers.firstOrNull { it.isNext } }
    val tzId = profile?.locationTimeZoneId?.takeIf { it.isNotBlank() } ?: "Africa/Cairo"
    val minsLeft = remember(prayers, tzId) {
        PrayerTimeCalculator.minutesUntilNextPrayer(
            prayers = prayers,
            calendar = Calendar.getInstance(TimeZone.getTimeZone(tzId))
        )
    }
    val hoursLeft = minsLeft / 60
    val remMins = minsLeft % 60
    val countdownLabel = if (hoursLeft > 0) "${hoursLeft} س و ${remMins} د" else "${remMins} دقيقة"
    val userName = profile?.displayName?.ifBlank { "مسلم" } ?: "مسلم"

    Box(modifier = Modifier.fillMaxSize()) {
        EmeraldIslamicBackdrop(showSunbeams = true)

        // Subtle ornate Islamic top arch border along the top edge
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp)
                .align(Alignment.TopCenter)
        ) {
            val w = size.width
            val arch = Path().apply {
                moveTo(0f, 36.dp.toPx())
                quadraticTo(w * 0.25f, 8.dp.toPx(), w * 0.5f, 44.dp.toPx())
                quadraticTo(w * 0.75f, 8.dp.toPx(), w, 36.dp.toPx())
            }
            drawPath(
                path = arch,
                brush = Brush.horizontalGradient(listOf(DeepBronzeGold, BrightGold, DeepBronzeGold)),
                style = Stroke(width = 2.dp.toPx())
            )
            drawLine(
                color = RoyalGold.copy(alpha = 0.45f),
                start = Offset(0f, 4.dp.toPx()),
                end = Offset(w, 4.dp.toPx()),
                strokeWidth = 1.5.dp.toPx()
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("home_dashboard_list"),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(EmeraldCardElevated)
                                .border(1.2.dp, RoyalGold, CircleShape)
                                .testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "إعدادات التطبيق",
                                tint = BrightGold,
                                modifier = Modifier.size(23.dp)
                            )
                        }

                        Text(
                            text = "الدين الإسلامي",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = AmiriFontFamily,
                                color = BrightGold,
                                fontSize = 33.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(EmeraldCardElevated)
                                .border(1.2.dp, RoyalGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            EightPointStarBadge(size = 24.dp, tint = BrightGold)
                        }
                    }

                    Text(
                        text = "السلام عليكم يا $userName",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = AmiriFontFamily,
                            color = BrightGold,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "مرحباً بك في تطبيق الدين الإسلامي",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = SoftChampagne,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        ),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    AtmosphericCornerAccent(accentColor = RoyalGold)

                    if (nextPrayer != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EmeraldSurface.copy(alpha = 0.94f),
                            border = BorderStroke(1.1.dp, RoyalGold.copy(alpha = 0.8f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateSection(AppSection.PRAYERS) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AccessTime,
                                        contentDescription = null,
                                        tint = BrightGold,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${profile?.locationCity ?: "القاهرة"} • القادمة: ${nextPrayer.nameAr} (${nextPrayer.timeFormatted})",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = IvoryText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "بعد $countdownLabel",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = BrightGold,
                                        fontSize = 12.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Section 1: 4 Primary Daily Shortcuts cleanly arranged at the top
            item {
                HomeHorizontalSectionGroup(
                    sectionTitle = "الأقسام الرئيسية",
                    sections = UPPER_PRIMARY_SHORTCUTS,
                    onNavigateSection = onNavigateSection,
                    modifier = Modifier.testTag("home_section_upper")
                )
            }

            // Thin Ornate Gold Divider 1
            item {
                HomeGoldSectionDivider(
                    label = "التدبّر والتلاوة والدعاء",
                    modifier = Modifier.testTag("home_divider_1")
                )
            }

            // Section 2: Interactive Tafsir, Memorization, Voice & Dua
            item {
                HomeHorizontalSectionGroup(
                    sectionTitle = null,
                    sections = MIDDLE_PRACTICE_SHORTCUTS,
                    onNavigateSection = onNavigateSection,
                    modifier = Modifier.testTag("home_section_middle")
                )
            }

            // Thin Ornate Gold Divider 2
            item {
                HomeGoldSectionDivider(
                    label = "العلم والموسوعة وتصحيح المفاهيم",
                    modifier = Modifier.testTag("home_divider_2")
                )
            }

            // Section 3: Knowledge, Habit Correction, Daily Info & Schedule
            item {
                HomeHorizontalSectionGroup(
                    sectionTitle = null,
                    sections = LOWER_KNOWLEDGE_SHORTCUTS,
                    onNavigateSection = onNavigateSection,
                    modifier = Modifier.testTag("home_section_lower")
                )
            }

            item {
                FixedDuaFooterCard()
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun HomeHorizontalSectionGroup(
    sectionTitle: String?,
    sections: List<AppSection>,
    onNavigateSection: (AppSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = remember(sections) { sections.chunked(2) }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!sectionTitle.isNullOrBlank()) {
            Text(
                text = sectionTitle,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = AmiriFontFamily,
                    color = SoftChampagne,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        rows.forEach { rowSections ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowSections.forEach { section ->
                    Royal3DSectionTile(
                        title = section.titleAr,
                        description = section.shortDescAr,
                        icon = sectionIcon(section),
                        testTag = "tile_${section.route}",
                        onClick = { onNavigateSection(section) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowSections.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun HomeGoldSectionDivider(
    label: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ThinGoldHairline(modifier = Modifier.weight(1f))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SmallGoldDiamond()
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MutedSandText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            )
            SmallGoldDiamond()
        }
        ThinGoldHairline(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ThinGoldHairline(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.height(6.dp)) {
        val cy = size.height * 0.5f
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, RoyalGold.copy(alpha = 0.72f), BrightGold.copy(alpha = 0.85f), RoyalGold.copy(alpha = 0.72f), Color.Transparent)
            ),
            start = Offset(0f, cy),
            end = Offset(size.width, cy),
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun SmallGoldDiamond() {
    Canvas(modifier = Modifier.size(7.dp)) {
        val midX = size.width * 0.5f
        val midY = size.height * 0.5f
        val path = Path().apply {
            moveTo(midX, 0f)
            lineTo(size.width, midY)
            lineTo(midX, size.height)
            lineTo(0f, midY)
            close()
        }
        drawPath(path, BrightGold)
    }
}

private fun sectionIcon(section: AppSection): ImageVector = when (section) {
    AppSection.LEARN_PRAYER -> Icons.Filled.School
    AppSection.QURAN -> Icons.AutoMirrored.Filled.MenuBook
    AppSection.VISUAL_TAFSIR -> Icons.Filled.AutoAwesome
    AppSection.CONCEPT_CORRECTION -> Icons.Filled.CheckCircleOutline
    AppSection.DAILY_INFO -> Icons.Filled.CalendarMonth
    AppSection.SHEIKH -> Icons.Filled.RecordVoiceOver
    AppSection.HADITH -> Icons.Filled.MenuBook
    AppSection.DUA -> Icons.Filled.VolunteerActivism
    AppSection.DAILY_GROWTH -> Icons.AutoMirrored.Filled.FactCheck
    AppSection.PRAYERS -> Icons.Filled.Mosque
    AppSection.VOICE_QUALITY -> Icons.Filled.Headphones
    AppSection.RECITATION_TEST -> Icons.Filled.Mic
    AppSection.ENCYCLOPEDIA -> Icons.Filled.LibraryBooks
}
