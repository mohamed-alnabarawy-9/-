package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.IslamicStaticCatalog
import com.example.data.PrayerTimeCalculator
import com.example.model.HighlightColor
import com.example.model.PrayerTimeEntry
import com.example.model.QuranBookmark
import com.example.model.SavedCategory
import com.example.model.SavedItem
import com.example.model.UserProfile
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldAccent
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
    val nextPrayer = remember(prayers) { prayers.firstOrNull { it.isNext } ?: prayers.firstOrNull() }
    val minsLeft = remember(prayers) { PrayerTimeCalculator.minutesUntilNextPrayer(prayers) }
    val hoursLeft = minsLeft / 60
    val remMins = minsLeft % 60
    val countdownLabel = if (hoursLeft > 0) "${hoursLeft} ساعة و ${remMins} دقيقة" else "${remMins} دقيقة"

    Box(modifier = Modifier.fillMaxSize()) {
        // Warm mosque Mihrab sunlit marble interior
        NatureBackdrop(drawableRes = R.drawable.img_bg_prayer_mihrab)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            DistinctSectionTopBar(
                title = "محراب الصلوات الخمس",
                subtitle = "أوقات الصلاة في ${profile?.locationCity ?: "مكة المكرمة"}",
                accentColor = BrightGold,
                onBack = {
                    onStopSpeech()
                    onBack()
                },
                trailingContent = {
                    Icon(Icons.Filled.Mosque, contentDescription = null, tint = BrightGold, modifier = Modifier.size(22.dp))
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 0. Mihrab Arch Next-Prayer Sanctuary Dial
                if (nextPrayer != null) {
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        MihrabCountdownArchHero(
                            nextPrayer = nextPrayer,
                            countdownLabel = countdownLabel,
                            city = profile?.locationCity ?: "مكة المكرمة"
                        )
                    }
                }

                // 1. Mosque Schedule Board
                item {
                    RoyalCard(borderColor = BrightGold) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Mosque, contentDescription = null, tint = BrightGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "لوحة مواقيت اليوم",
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
                        Text("اختيار صوت المؤذن والتكبير العذب", style = MaterialTheme.typography.titleMedium, color = BrightGold)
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

                // 3. Spoken Prayer & Per-Rakaat Benefits
                item {
                    RoyalCard(borderColor = BrightGold) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = BrightGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("فائدة الصلاة وفائدة كل ركعة بالتحدث", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "اختر الصلاة لسماع شرح صوتي دافئ ووقور عن حكمة الصلاة وفضل كل ركعة.",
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
private fun MihrabCountdownArchHero(
    nextPrayer: PrayerTimeEntry,
    countdownLabel: String,
    city: String
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ObsidianBlack.copy(alpha = 0.91f),
        border = BorderStroke(1.4.dp, BrightGold),
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val archPath = Path().apply {
                    moveTo(20f, h - 6f)
                    lineTo(20f, h * 0.42f)
                    quadraticTo(w * 0.25f, 4f, w * 0.5f, 4f)
                    quadraticTo(w * 0.75f, 4f, w - 20f, h * 0.42f)
                    lineTo(w - 20f, h - 6f)
                }
                drawPath(
                    path = archPath,
                    brush = Brush.verticalGradient(listOf(BrightGold, DeepBronzeGold.copy(alpha = 0.4f))),
                    style = Stroke(width = 2.5f, cap = StrokeCap.Round)
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 10.dp)
            ) {
                Text(
                    text = "الصلاة القادمة في $city",
                    color = SoftChampagne,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${nextPrayer.nameAr} • ${nextPrayer.timeFormatted}",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = AmiriFontFamily,
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = EmeraldAccent.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, BrightGold)
                ) {
                    Text(
                        text = "متبقي $countdownLabel",
                        color = IvoryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SavedVaultScreen(
    savedItems: List<SavedItem>,
    bookmarks: List<QuranBookmark>,
    onDeleteSavedItem: (String) -> Unit,
    onDeleteBookmark: (Int, Int) -> Unit,
    onOpenSurahAyah: (Int) -> Unit,
    onSpeakText: (String) -> Unit,
    onBack: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf<SavedCategory?>(null) }
    var showBookmarksTab by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredItems = remember(savedItems, selectedFilter, searchQuery) {
        val byCat = if (selectedFilter == null) savedItems else savedItems.filter { it.category == selectedFilter?.name }
        val q = searchQuery.trim()
        if (q.isEmpty()) byCat
        else byCat.filter { it.title.contains(q) || it.content.contains(q) || it.reference.contains(q) }
    }
    val filteredBookmarks = remember(bookmarks, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) bookmarks
        else bookmarks.filter { it.surahName.contains(q) || it.ayahText.contains(q) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NatureBackdrop(drawableRes = R.drawable.img_nature_mountains_sunrise)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            DistinctSectionTopBar(
                title = "خزانة المحفوظات",
                subtitle = "مكتبتك من الآيات والأدعية والأحاديث والفتاوى",
                accentColor = RoyalGold,
                onBack = onBack,
                trailingContent = {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(EmeraldAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${savedItems.size + bookmarks.size}",
                            color = BrightGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Vault Search Bar & Summary Banner
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    RoyalCard(borderColor = BrightGold) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("المكتبة الشخصية الموثقة", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                            Text(
                                text = "${savedItems.size} محفوظة • ${bookmarks.size} آية",
                                color = EmeraldBright,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("ابحث في محفوظاتك وآياتك...", color = MutedSandText) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = RoyalGold) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RoyalGold,
                                unfocusedBorderColor = DeepBronzeGold,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText
                            )
                        )
                    }
                }

                item {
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
                    if (filteredBookmarks.isEmpty()) {
                        item {
                            RoyalCard {
                                Text("لا توجد آيات معلّمة مطابقة. اضغط مطولاً على أي آية في القرآن الكريم لتعليمها.", color = MutedSandText)
                            }
                        }
                    } else {
                        items(filteredBookmarks, key = { "${it.surahNumber}_${it.ayahNumber}" }) { bm ->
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
                                    Text("لا توجد عناصر محفوظة في هذا التصنيف حالياً.", color = MutedSandText)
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
