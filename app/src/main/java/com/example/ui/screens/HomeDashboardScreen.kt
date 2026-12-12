package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TheaterComedy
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PrayerTimeCalculator
import com.example.model.AppSection
import com.example.model.PrayerTimeEntry
import com.example.model.UserProfile
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OnyxElevated
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne

@Composable
fun HomeDashboardScreen(
    profile: UserProfile?,
    prayers: List<PrayerTimeEntry>,
    isAmbientPlaying: Boolean,
    onToggleAmbient: () -> Unit,
    onOpenSettings: () -> Unit,
    onNavigateSection: (AppSection) -> Unit
) {
    val sectionPairs = remember {
        AppSection.entries.chunked(2)
    }

    val nextPrayer = remember(prayers) { prayers.firstOrNull { it.isNext } }
    val minsLeft = remember(prayers) { PrayerTimeCalculator.minutesUntilNextPrayer(prayers) }
    val hoursLeft = minsLeft / 60
    val remMins = minsLeft % 60
    val countdownLabel = if (hoursLeft > 0) "${hoursLeft} س و ${remMins} د" else "${remMins} دقيقة"

    Box(modifier = Modifier.fillMaxSize()) {
        // Pure 4K majestic nature backdrop without any blur or dark overlay
        NatureBackdrop(drawableRes = R.drawable.img_nature_mountains_sunrise)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Header Row: Settings icon strictly in physical top-right (start in RTL)
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ObsidianBlack.copy(alpha = 0.91f),
                    border = BorderStroke(1.3.dp, RoyalGold),
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Top-Right (RTL Start): Familiar modern Settings Icon ("إعدادات النبراوي")
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(OnyxElevated)
                                    .border(1.dp, RoyalGold, CircleShape)
                                    .testTag("home_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = "إعدادات النبراوي",
                                    tint = BrightGold,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = "الدين الإسلامي",
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontFamily = AmiriFontFamily,
                                        color = BrightGold,
                                        fontSize = 26.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "أهلاً بك يا ${profile?.displayName?.ifBlank { "مسلم" } ?: "مسلم"}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = SoftChampagne,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Top-Left (RTL End): Ambient Nature Sound Control
                            IconButton(
                                onClick = onToggleAmbient,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(OnyxElevated)
                                    .border(1.dp, if (isAmbientPlaying) RoyalGold else DeepBronzeGold, CircleShape)
                                    .testTag("home_ambient_button")
                            ) {
                                Icon(
                                    imageVector = if (isAmbientPlaying) {
                                        Icons.AutoMirrored.Filled.VolumeUp
                                    } else {
                                        Icons.AutoMirrored.Filled.VolumeOff
                                    },
                                    contentDescription = "تبديل صوت الطبيعة الهادئ",
                                    tint = if (isAmbientPlaying) BrightGold else MutedSandText,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        if (nextPrayer != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = OnyxElevated,
                                border = BorderStroke(0.9.dp, DeepBronzeGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.AccessTime,
                                            contentDescription = null,
                                            tint = BrightGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "${profile?.locationCity ?: "مكة المكرمة"} • القادمة: ${nextPrayer.nameAr} (${nextPrayer.timeFormatted})",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = IvoryText,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp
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
            }

            // Symmetric Right & Left 3D Tiles (6 rows x 2 columns)
            items(sectionPairs) { rowSections ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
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

            // Fixed Supplication Footer
            item {
                FixedDuaFooterCard()
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

private fun sectionIcon(section: AppSection): ImageVector = when (section) {
    AppSection.QURAN -> Icons.AutoMirrored.Filled.MenuBook
    AppSection.VISUAL_TAFSIR -> Icons.Filled.AutoAwesome
    AppSection.RECITATION_TEST -> Icons.Filled.Mic
    AppSection.VOICE_QUALITY -> Icons.Filled.GraphicEq
    AppSection.CONCEPT_CORRECTION -> Icons.AutoMirrored.Filled.FactCheck
    AppSection.DAILY_INFO -> Icons.Filled.Lightbulb
    AppSection.SHEIKH -> Icons.Filled.RecordVoiceOver
    AppSection.HADITH -> Icons.Filled.TheaterComedy
    AppSection.DUA -> Icons.Filled.VolunteerActivism
    AppSection.DAILY_GROWTH -> Icons.Filled.CalendarMonth
    AppSection.PRAYERS -> Icons.Filled.Mosque
    AppSection.SAVED -> Icons.Filled.Bookmark
}
