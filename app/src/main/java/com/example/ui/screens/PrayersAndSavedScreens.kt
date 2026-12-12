package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.IslamicStaticCatalog
import com.example.model.HighlightColor
import com.example.model.PrayerTimeEntry
import com.example.model.QuranBookmark
import com.example.model.SavedCategory
import com.example.model.SavedItem
import com.example.model.UserProfile
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OnyxElevated
import com.example.ui.theme.OnyxSurface
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import com.example.viewmodel.AiTaskState

@Composable
fun PrayersScreen(
    profile: UserProfile?,
    prayers: List<PrayerTimeEntry>,
    prayerBenefitState: AiTaskState<String>,
    isSpeaking: Boolean,
    isAmbientPlaying: Boolean,
    onToggleAmbient: () -> Unit,
    onSelectAdhanVoice: (String) -> Unit,
    onTriggerPrayerWakeAlert: (PrayerTimeEntry, String) -> Unit,
    onRequestSpokenBenefit: (String) -> Unit,
    onStopSpeech: () -> Unit,
    onSaveAdhkar: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val selectedVoice = remember(profile?.preferredAdhanVoiceId) {
        IslamicStaticCatalog.adhanVoices.firstOrNull { it.id == profile?.preferredAdhanVoiceId }
            ?: IslamicStaticCatalog.adhanVoices.first()
    }
    var chosenPrayerForBenefit by remember { mutableStateOf("الفجر") }
    var activeGuidanceTab by remember { mutableStateOf(0) } // 0: بعد الصلاة, 1: قبل الصلاة, 2: الأحكام والآداب

    Box(modifier = Modifier.fillMaxSize()) {
        NatureBackdrop(drawableRes = R.drawable.img_nature_dawn_sky)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            RoyalSectionTopBar(
                title = "قسم الصلوات",
                isAmbientPlaying = isAmbientPlaying,
                onToggleAmbient = onToggleAmbient,
                onBack = {
                    onStopSpeech()
                    onBack()
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Local Prayer Times Card
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    RoyalCard(borderColor = BrightGold) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Mosque, contentDescription = null, tint = BrightGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "مواقيت الصلاة في ${profile?.locationCity ?: "مكة المكرمة"}",
                                style = MaterialTheme.typography.titleLarge,
                                color = BrightGold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        prayers.forEach { p ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (p.isNext) RoyalGold.copy(alpha = 0.22f) else OnyxElevated,
                                border = BorderStroke(1.dp, if (p.isNext) BrightGold else DeepBronzeGold.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (p.isNext) "${p.nameAr} (الصلاة القادمة)" else p.nameAr,
                                            color = if (p.isNext) BrightGold else IvoryText,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(p.rakaatInfo, color = MutedSandText, fontSize = 11.5.sp)
                                    }
                                    Text(
                                        text = p.timeFormatted,
                                        color = BrightGold,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        val nextP = prayers.firstOrNull { it.isNext } ?: prayers.first()
                        Royal3DButton(
                            text = "تجربة نداء الصلاة والتنبيه: «قوم صلي»",
                            icon = Icons.Filled.NotificationsActive,
                            goldPrimary = true,
                            testTag = "test_prayer_wake_alert",
                            onClick = { onTriggerPrayerWakeAlert(nextP, selectedVoice.streamUrl) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 2. Adhan / Takbir Voice Selector
                item {
                    RoyalCard {
                        Text("اختيار صوت النداء والتكبير العذب القوي", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                        Spacer(modifier = Modifier.height(8.dp))
                        IslamicStaticCatalog.adhanVoices.forEach { v ->
                            val chosen = v.id == selectedVoice.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (chosen) RoyalGold.copy(alpha = 0.2f) else OnyxSurface,
                                border = BorderStroke(1.dp, if (chosen) BrightGold else DeepBronzeGold.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clickable { onSelectAdhanVoice(v.id) }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(v.nameAr, color = if (chosen) BrightGold else IvoryText, fontWeight = FontWeight.Bold)
                                    Text(v.styleAr, color = MutedSandText, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // 3. Spoken Prayer & Per-Rakaat Benefits ("فائدة الصلاة بالتحدث")
                item {
                    RoyalCard(borderColor = BrightGold) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = BrightGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("فائدة الصلاة وفائدة كل ركعة بالتحدث", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "اختر الصلاة لسماع شرح صوتي دافئ ووقور مخصص لنوع صوتك عن حكمة الصلاة وفائدة كل ركعة.",
                            color = MutedSandText,
                            fontSize = 12.5.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")) { pName ->
                                FilterChip(
                                    selected = chosenPrayerForBenefit == pName,
                                    onClick = { chosenPrayerForBenefit = pName },
                                    label = { Text(pName, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalGold,
                                        selectedLabelColor = ObsidianBlack,
                                        containerColor = OnyxSurface,
                                        labelColor = IvoryText
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Royal3DButton(
                                text = "استمع لفائدة الصلاة بالتحدث",
                                icon = Icons.AutoMirrored.Filled.VolumeUp,
                                goldPrimary = true,
                                testTag = "speak_prayer_benefit_button",
                                onClick = { onRequestSpokenBenefit(chosenPrayerForBenefit) },
                                modifier = Modifier.weight(1f)
                            )
                            if (isSpeaking) {
                                IconButton(onClick = onStopSpeech, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Stop, contentDescription = "إيقاف الصوت", tint = ErrorCrimson)
                                }
                            }
                        }

                        when (prayerBenefitState) {
                            AiTaskState.Loading -> {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("جارٍ إعداد الشرح الصوتي...", color = BrightGold)
                                }
                            }
                            is AiTaskState.Error -> {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(prayerBenefitState.message, color = ErrorCrimson)
                            }
                            is AiTaskState.Success -> {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(prayerBenefitState.data, color = SoftChampagne, lineHeight = 23.sp)
                            }
                            AiTaskState.Idle -> {}
                        }
                    }
                }

                // 4. Before Prayer / After Prayer Adhkar / Rulings & Etiquette
                item {
                    RoyalCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("أذكار بعد الصلاة", "قبل الصلاة", "أحكام وآداب").forEachIndexed { idx, label ->
                                FilterChip(
                                    selected = activeGuidanceTab == idx,
                                    onClick = { activeGuidanceTab = idx },
                                    label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalGold,
                                        selectedLabelColor = ObsidianBlack,
                                        containerColor = OnyxSurface,
                                        labelColor = IvoryText
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        when (activeGuidanceTab) {
                            0 -> {
                                IslamicStaticCatalog.afterPrayerAdhkar.forEach { (dhikr, virtue) ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = OnyxElevated,
                                        border = BorderStroke(0.8.dp, DeepBronzeGold),
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(dhikr, fontFamily = AmiriFontFamily, fontSize = 18.sp, color = BrightGold, lineHeight = 28.sp)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(virtue, color = EmeraldBright, fontSize = 12.sp)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Royal3DButton(
                                    text = "حفظ أذكار ما بعد الصلاة",
                                    goldPrimary = false,
                                    onClick = {
                                        val all = IslamicStaticCatalog.afterPrayerAdhkar.joinToString("\n\n") { "${it.first} (${it.second})" }
                                        onSaveAdhkar("أذكار ما بعد الصلاة المفروضة", all)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            1 -> {
                                IslamicStaticCatalog.beforePrayerSunnahs.forEach { item ->
                                    Text("• $item", color = IvoryText, lineHeight = 22.sp, modifier = Modifier.padding(vertical = 4.dp))
                                }
                            }
                            else -> {
                                IslamicStaticCatalog.prayerRulingsAndEtiquette.forEach { item ->
                                    Text("• $item", color = IvoryText, lineHeight = 22.sp, modifier = Modifier.padding(vertical = 4.dp))
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }
}

@Composable
fun SavedVaultScreen(
    savedItems: List<SavedItem>,
    bookmarks: List<QuranBookmark>,
    isAmbientPlaying: Boolean,
    onToggleAmbient: () -> Unit,
    onDeleteSavedItem: (String) -> Unit,
    onDeleteBookmark: (Int, Int) -> Unit,
    onOpenSurahAyah: (Int) -> Unit,
    onSpeakText: (String) -> Unit,
    onBack: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf<SavedCategory?>(null) }
    var showBookmarksTab by remember { mutableStateOf(false) }

    val filteredItems = remember(savedItems, selectedFilter) {
        if (selectedFilter == null) savedItems
        else savedItems.filter { it.category == selectedFilter?.name }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NatureBackdrop(drawableRes = R.drawable.img_nature_valley_waterfall)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            RoyalSectionTopBar(
                title = "خانة الحفظ",
                isAmbientPlaying = isAmbientPlaying,
                onToggleAmbient = onToggleAmbient,
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = !showBookmarksTab && selectedFilter == null,
                                onClick = { showBookmarksTab = false; selectedFilter = null },
                                label = { Text("كل المحفوظات (${savedItems.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGold,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = ObsidianBlack.copy(alpha = 0.9f),
                                    labelColor = IvoryText
                                )
                            )
                        }
                        item {
                            FilterChip(
                                selected = showBookmarksTab,
                                onClick = { showBookmarksTab = true },
                                label = { Text("علامات المصحف (${bookmarks.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGold,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = ObsidianBlack.copy(alpha = 0.9f),
                                    labelColor = IvoryText
                                )
                            )
                        }
                        items(SavedCategory.entries) { cat ->
                            FilterChip(
                                selected = !showBookmarksTab && selectedFilter == cat,
                                onClick = { showBookmarksTab = false; selectedFilter = cat },
                                label = { Text(cat.labelAr) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGold,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = ObsidianBlack.copy(alpha = 0.9f),
                                    labelColor = IvoryText
                                )
                            )
                        }
                    }
                }

                if (showBookmarksTab) {
                    if (bookmarks.isEmpty()) {
                        item {
                            RoyalCard {
                                Text("لا توجد آيات معلّمة بعد. اضغط مطولاً على أي آية في القرآن الكريم لتعليمها بالخط الأزرق أو أي لون تختاره.", color = MutedSandText)
                            }
                        }
                    } else {
                        items(bookmarks, key = { "${it.surahNumber}_${it.ayahNumber}" }) { bm ->
                            val hl = HighlightColor.fromRaw(bm.highlightColor)
                            RoyalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "سورة ${bm.surahName} — الآية ${bm.ayahNumber} (${hl.labelAr})",
                                        color = BrightGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = { onDeleteBookmark(bm.surahNumber.toInt(), bm.ayahNumber.toInt()) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "حذف العلامة", tint = ErrorCrimson)
                                    }
                                }
                                Text(bm.ayahText, fontFamily = AmiriFontFamily, fontSize = 19.sp, color = IvoryText)
                                Spacer(modifier = Modifier.height(8.dp))
                                Royal3DButton(
                                    text = "الفتح في المصحف",
                                    goldPrimary = false,
                                    onClick = { onOpenSurahAyah(bm.surahNumber.toInt()) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                } else {
                    if (filteredItems.isEmpty()) {
                        item {
                            RoyalCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Bookmark, contentDescription = null, tint = RoyalGold)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("خانة الحفظ فارغة حالياً في هذا التصنيف. يمكنك حفظ الآيات والأدعية والأحاديث والمعلومات من أي قسم.", color = MutedSandText)
                                }
                            }
                        }
                    } else {
                        items(filteredItems, key = { it.id }) { item ->
                            val cat = SavedCategory.fromRaw(item.category)
                            RoyalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = OnyxElevated,
                                        border = BorderStroke(1.dp, DeepBronzeGold)
                                    ) {
                                        Text(
                                            text = cat.labelAr,
                                            color = BrightGold,
                                            fontSize = 11.5.sp,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { onSpeakText("${item.title}. ${item.content}") }) {
                                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "استماع", tint = RoyalGold)
                                        }
                                        IconButton(onClick = { onDeleteSavedItem(item.id) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = ErrorCrimson)
                                        }
                                    }
                                }
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = BrightGold)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(item.content, color = IvoryText, lineHeight = 22.sp)
                                if (item.reference.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("المصدر: ${item.reference}", color = MutedSandText, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }
}
