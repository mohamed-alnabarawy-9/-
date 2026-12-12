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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.StarOutline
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
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne

@Composable
fun HomeDashboardScreen(
    profile: UserProfile?,
    prayers: List<PrayerTimeEntry>,
    onOpenSettings: () -> Unit,
    onNavigateSection: (AppSection) -> Unit
) {
    val sectionPairs = remember { AppSection.entries.chunked(2) }
    val nextPrayer = remember(prayers) { prayers.firstOrNull { it.isNext } }
    val minsLeft = remember(prayers) { PrayerTimeCalculator.minutesUntilNextPrayer(prayers) }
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
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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

                        IconButton(
                            onClick = { onNavigateSection(AppSection.SAVED) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(EmeraldCardElevated)
                                .border(1.2.dp, RoyalGold, CircleShape)
                                .testTag("home_vault_quick_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bookmark,
                                contentDescription = "التقييم والحفظ",
                                tint = BrightGold,
                                modifier = Modifier.size(22.dp)
                            )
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
                                        text = "${profile?.locationCity ?: "مكة المكرمة"} • القادمة: ${nextPrayer.nameAr} (${nextPrayer.timeFormatted})",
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

            // Symmetric 2-column Royal Emerald & Gold Ornate Grid
            items(sectionPairs) { rowSections ->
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

            item {
                FixedDuaFooterCard()
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

private fun sectionIcon(section: AppSection): ImageVector = when (section) {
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
    AppSection.SAVED -> Icons.Filled.StarOutline
}
