package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IslamicStaticCatalog
import com.example.model.HighlightColor
import com.example.model.QuranAyah
import com.example.model.QuranBookmark
import com.example.model.QuranFontStyle
import com.example.model.QuranReadMode
import com.example.model.ReciterInfo
import com.example.model.UserProfile
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AyahBlueContainer
import com.example.ui.theme.AyahBlueHighlight
import com.example.ui.theme.AyahGreenHighlight
import com.example.ui.theme.AyahRubyHighlight
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CreamParchment
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.EmeraldDarkText
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.NotoNaskhArabicFontFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OnyxElevated
import com.example.ui.theme.OnyxSurface
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import com.example.ui.theme.TajawalFontFamily
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private enum class MushafPaperTheme(
    val labelAr: String,
    val pageBg: Color,
    val bannerBg: Color,
    val textColor: Color,
    val metaTextColor: Color,
    val borderAccent: Color
) {
    VINTAGE_PARCHMENT(
        labelAr = "ورق مصحف",
        pageBg = CreamParchment,
        bannerBg = Color(0xFFEDE2C7),
        textColor = Color(0xFF1A221B),
        metaTextColor = Color(0xFF6B5329),
        borderAccent = Color(0xFFC59B38)
    ),
    NIGHT_MUSHAF(
        labelAr = "مصحف ليلي",
        pageBg = Color(0xFF073327),
        bannerBg = Color(0xFF0C4838),
        textColor = Color(0xFFFAF5E8),
        metaTextColor = Color(0xFFE6CE8D),
        borderAccent = Color(0xFFD9B25F)
    ),
    CRISP_IVORY(
        labelAr = "عاجي نقي",
        pageBg = Color(0xFFFCFBF7),
        bannerBg = Color(0xFFF1EBD9),
        textColor = Color(0xFF141414),
        metaTextColor = Color(0xFF5C4B28),
        borderAccent = Color(0xFFA07A2A)
    )
}

private val MushafPointedArchShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val springY = h * 0.14f
    moveTo(w * 0.5f, 0f)
    quadraticTo(w * 0.12f, springY * 0.45f, 0f, springY)
    lineTo(0f, h - 18f)
    quadraticTo(0f, h, 18f, h)
    lineTo(w - 18f, h)
    quadraticTo(w, h, w, h - 18f)
    lineTo(w, springY)
    quadraticTo(w * 0.88f, springY * 0.45f, w * 0.5f, 0f)
    close()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun QuranScreen(
    profile: UserProfile?,
    selectedSurahNumber: Int,
    ayahs: List<QuranAyah>,
    isSurahLoading: Boolean,
    bookmarks: List<QuranBookmark>,
    playingAyahKey: String?,
    audioProgress: Float = 0f,
    isAudioStreaming: Boolean = false,
    onSelectSurah: (Int) -> Unit,
    onUpdateDisplayPrefs: (QuranFontStyle?, Int?, String?, QuranReadMode?) -> Unit,
    onBookmarkAyah: (QuranAyah, HighlightColor) -> Unit,
    onPlayAyah: (QuranAyah, ReciterInfo, Boolean) -> Unit,
    onPlayAyahRange: (Int, Int, ReciterInfo) -> Unit,
    onStartFullSurah: (ReciterInfo, Int) -> Unit,
    onRestartSurahFromAyah: (ReciterInfo, Int) -> Unit,
    onPauseAudio: () -> Unit,
    onResumeAudio: () -> Unit,
    onStopAudio: () -> Unit,
    onOpenVisualTafsirForAyah: (QuranAyah) -> Unit,
    onSaveAyahToVault: (QuranAyah) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val currentSurahMeta = remember(selectedSurahNumber) {
        IslamicStaticCatalog.surahs.firstOrNull { it.number == selectedSurahNumber }
            ?: IslamicStaticCatalog.surahs.first()
    }
    val currentReciter = remember(profile?.preferredReciterId) {
        IslamicStaticCatalog.reciters.firstOrNull { it.id == profile?.preferredReciterId }
            ?: IslamicStaticCatalog.reciters.first()
    }
    val fontStyle = remember(profile?.quranFontStyle) {
        QuranFontStyle.fromRaw(profile?.quranFontStyle)
    }
    val readMode = remember(profile?.quranReadMode) {
        QuranReadMode.fromRaw(profile?.quranReadMode)
    }
    val fontSizeSp = if (readMode == QuranReadMode.ORIGINAL_MUSHAF_PAGE) 20 else (profile?.quranFontSizeSp ?: 22L).toInt().coerceIn(16, 36)

    // Authentic Mushaf page grouping by ayah.page (fall back safely if empty)
    val pages = remember(ayahs) {
        if (ayahs.isEmpty()) emptyList()
        else ayahs.groupBy { it.page }.entries.sortedBy { it.key }.map { it.key to it.value }
    }
    val pagerState = rememberPagerState(pageCount = { pages.size.coerceAtLeast(1) })

    LaunchedEffect(selectedSurahNumber) {
        if (pagerState.currentPage != 0) {
            pagerState.scrollToPage(0)
        }
    }

    var showSurahSheet by remember { mutableStateOf(false) }
    var showReciterSheet by remember { mutableStateOf(false) }
    var showTypographySheet by remember { mutableStateOf(false) }
    var showRangeSheet by remember { mutableStateOf(false) }
    var showMushafLockBanner by remember { mutableStateOf(false) }
    var activeLongPressedAyah by remember { mutableStateOf<QuranAyah?>(null) }
    var paperTheme by remember { mutableStateOf(MushafPaperTheme.VINTAGE_PARCHMENT) }
    var continuousScrollMode by remember { mutableStateOf(false) }
    var showFullSurahVideoEdit by remember { mutableStateOf(false) }
    var isLandscapeGateReady by remember { mutableStateOf(false) }

    LaunchedEffect(showFullSurahVideoEdit, isLandscapeGateReady, selectedSurahNumber) {
        if (showFullSurahVideoEdit) {
            if (isLandscapeGateReady) {
                if (playingAyahKey == null && ayahs.isNotEmpty()) {
                    onStartFullSurah(currentReciter, 1)
                }
            } else {
                onStopAudio()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopAudio()
        }
    }

    val fontFamily = if (readMode == QuranReadMode.ORIGINAL_MUSHAF_PAGE) {
        AmiriFontFamily
    } else {
        when (fontStyle) {
            QuranFontStyle.AMIRI -> AmiriFontFamily
            QuranFontStyle.NOTO_NASKH -> NotoNaskhArabicFontFamily
            QuranFontStyle.TAJAWAL -> TajawalFontFamily
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        EmeraldIslamicBackdrop(showSunbeams = true)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Row: Back + Glass Oval "اختر السورة" Pill + Paper/Font tools
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        onStopAudio()
                        onBack()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(EmeraldCardElevated)
                        .border(1.2.dp, RoyalGold, CircleShape)
                        .testTag("section_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = BrightGold)
                }

                // Glossy Glass Oval Pill: "اختر السورة"
                GlassEmeraldOvalPill(
                    label = "اختر السورة • ${currentSurahMeta.nameAr}",
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    onClick = { showSurahSheet = true },
                    testTag = "quran_surah_picker",
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )

                IconButton(
                    onClick = { showTypographySheet = true },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(EmeraldCardElevated)
                        .border(1.2.dp, RoyalGold, CircleShape)
                ) {
                    Icon(Icons.Filled.FormatSize, contentDescription = "الخط وحجم النص", tint = BrightGold)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Top 3 Golden Circular Orb Controls + Quick Style Tools
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GoldOrbControlButton(
                    icon = if (playingAyahKey != null) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = if (playingAyahKey != null) "إيقاف التلاوة" else "بدء التلاوة",
                    onClick = {
                        if (playingAyahKey != null) onStopAudio()
                        else ayahs.firstOrNull()?.let { onPlayAyah(it, currentReciter, true) }
                    }
                )
                GoldOrbControlButton(
                    icon = Icons.Filled.FastForward,
                    contentDescription = "الصفحة التالية",
                    onClick = {
                        if (!continuousScrollMode && pagerState.currentPage < pages.lastIndex) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    }
                )
                GoldOrbControlButton(
                    icon = Icons.Filled.Repeat,
                    contentDescription = "تبديل وضع القراءة",
                    onClick = { continuousScrollMode = !continuousScrollMode }
                )

                // Paper Theme & Font Size Mini Controls
                Surface(
                    shape = RoundedCornerShape(50),
                    color = paperTheme.pageBg,
                    border = BorderStroke(1.2.dp, RoyalGold),
                    modifier = Modifier.clickable {
                        val nextOrd = (paperTheme.ordinal + 1) % MushafPaperTheme.entries.size
                        paperTheme = MushafPaperTheme.entries[nextOrd]
                    }
                ) {
                    Text(
                        text = paperTheme.labelAr,
                        color = paperTheme.textColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (readMode == QuranReadMode.ORIGINAL_MUSHAF_PAGE) {
                                showMushafLockBanner = true
                            } else {
                                onUpdateDisplayPrefs(null, (fontSizeSp - 2).coerceAtLeast(16), null, null)
                            }
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "تصغير الخط", tint = BrightGold, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            if (readMode == QuranReadMode.ORIGINAL_MUSHAF_PAGE) {
                                showMushafLockBanner = true
                            } else {
                                onUpdateDisplayPrefs(null, (fontSizeSp + 2).coerceAtMost(36), null, null)
                            }
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "تكبير الخط", tint = BrightGold, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Read Mode Switcher: Original Mushaf Page vs Flexible Text + Range Recitation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuranReadMode.entries.forEach { modeOpt ->
                    val chosen = modeOpt == readMode
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (chosen) RoyalGold else EmeraldCardElevated,
                        border = BorderStroke(1.dp, BrightGold),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                onUpdateDisplayPrefs(null, null, null, modeOpt)
                                if (modeOpt == QuranReadMode.ORIGINAL_MUSHAF_PAGE) {
                                    continuousScrollMode = false
                                } else {
                                    showMushafLockBanner = false
                                }
                            }
                            .testTag("quran_read_mode_${modeOpt.name.lowercase()}")
                    ) {
                        Text(
                            text = modeOpt.labelAr,
                            color = if (chosen) EmeraldDarkText else SoftChampagne,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = EmeraldCardElevated,
                    border = BorderStroke(1.dp, RoyalGold),
                    modifier = Modifier
                        .clickable { showRangeSheet = true }
                        .testTag("quran_ayah_range_button")
                ) {
                    Text(
                        text = "نطاق آيات",
                        color = BrightGold,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            if (showMushafLockBanner && readMode == QuranReadMode.ORIGINAL_MUSHAF_PAGE) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldCardElevated,
                    border = BorderStroke(1.dp, BrightGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "حجم الخط ثابت في وضع صفحة المصحف الأصلية للحفاظ على ترقيم الصفحات.",
                            color = SoftChampagne,
                            fontSize = 11.sp,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            onUpdateDisplayPrefs(null, null, null, QuranReadMode.FLEXIBLE_TEXT)
                            showMushafLockBanner = false
                        }) {
                            Text("القراءة المرنة", color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        }
                    }
                }
            }

            // Prominent "سماع السورة كاملة" Mode Launcher (Fade Out/In + Landscape Nature Edit)
            GlassEmeraldOvalPill(
                label = "وضع الاستماع الكامل • عرض أفقي بالطبيعة",
                icon = Icons.Filled.AutoAwesome,
                onClick = {
                    onStopAudio()
                    showFullSurahVideoEdit = true
                },
                testTag = "quran_full_surah_edit_button",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Main Pointed Arch Mushaf Parchment Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (isSurahLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        RoyalCard(modifier = Modifier.padding(20.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CircularProgressIndicator(color = BrightGold)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("جارٍ فتح صفحات المصحف الشريف...", color = BrightGold)
                            }
                        }
                    }
                } else if (continuousScrollMode && readMode == QuranReadMode.FLEXIBLE_TEXT) {
                    val firstAyah = ayahs.firstOrNull()
                    val juz = firstAyah?.juz ?: 1
                    val hizb = (((firstAyah?.hizbQuarter ?: 1) - 1).coerceAtLeast(0) / 4) + 1
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            MushafArchPageFrame(
                                paperTheme = paperTheme,
                                surahName = currentSurahMeta.nameAr,
                                subtitle = "${currentSurahMeta.revelationTypeAr} • الجزء $juz • الحزب $hizb • قراءة متصلة",
                                pageBadge = "ص ${currentSurahMeta.startPage}",
                                showBismillah = selectedSurahNumber != 1 && selectedSurahNumber != 9,
                                fontFamily = fontFamily,
                                fontSizeSp = fontSizeSp,
                                pageAyahs = ayahs,
                                bookmarks = bookmarks,
                                playingAyahKey = playingAyahKey,
                                currentReciter = currentReciter,
                                onPlayAyah = { ayah -> onPlayAyah(ayah, currentReciter, true) },
                                onLongClickAyah = { ayah -> activeLongPressedAyah = ayah },
                                onFlipNext = null
                            )
                        }
                    }
                } else {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { pageIndex ->
                        val (realPageNum, pageAyahs) = pages.getOrElse(pageIndex) { (currentSurahMeta.startPage + pageIndex) to emptyList() }
                        val firstAyah = pageAyahs.firstOrNull()
                        val juz = firstAyah?.juz ?: 1
                        val hizb = (((firstAyah?.hizbQuarter ?: 1) - 1).coerceAtLeast(0) / 4) + 1
                        val pageOffset = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    rotationY = pageOffset * -24f
                                    cameraDistance = 12f * density
                                    val absOff = pageOffset.absoluteValue.coerceIn(0f, 1f)
                                    scaleY = 1f - (absOff * 0.04f)
                                    alpha = 1f - (absOff * 0.22f)
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                MushafArchPageFrame(
                                    paperTheme = paperTheme,
                                    surahName = currentSurahMeta.nameAr,
                                    subtitle = "${currentSurahMeta.revelationTypeAr} • الجزء $juz • الحزب $hizb",
                                    pageBadge = "ص $realPageNum",
                                    showBismillah = pageIndex == 0 && selectedSurahNumber != 1 && selectedSurahNumber != 9,
                                    fontFamily = fontFamily,
                                    fontSizeSp = fontSizeSp,
                                    pageAyahs = pageAyahs,
                                    bookmarks = bookmarks,
                                    playingAyahKey = playingAyahKey,
                                    currentReciter = currentReciter,
                                    onPlayAyah = { ayah -> onPlayAyah(ayah, currentReciter, true) },
                                    onLongClickAyah = { ayah -> activeLongPressedAyah = ayah },
                                    onFlipNext = if (pageIndex < pages.lastIndex) {
                                        {
                                            scope.launch { pagerState.animateScrollToPage(pageIndex + 1) }
                                        }
                                    } else null
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom 3 Golden Circular Orb Controls (matching reference layout)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GoldOrbControlButton(
                    icon = if (playingAyahKey != null) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = "تشغيل أو إيقاف",
                    onClick = {
                        if (playingAyahKey != null) onStopAudio()
                        else {
                            val pageStart = pages.getOrNull(pagerState.currentPage)?.second?.firstOrNull() ?: ayahs.firstOrNull()
                            pageStart?.let { onPlayAyah(it, currentReciter, true) }
                        }
                    }
                )
                Spacer(modifier = Modifier.width(18.dp))
                GoldOrbControlButton(
                    icon = Icons.Filled.FastRewind,
                    contentDescription = "الصفحة السابقة",
                    onClick = {
                        if (!continuousScrollMode && pagerState.currentPage > 0) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        }
                    }
                )
                Spacer(modifier = Modifier.width(18.dp))
                GoldOrbControlButton(
                    icon = if (continuousScrollMode) Icons.Filled.ViewAgenda else Icons.Filled.Swipe,
                    contentDescription = "تبديل التقليب",
                    onClick = { continuousScrollMode = !continuousScrollMode }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom Glass Oval Pill "اختر القارئ" + Flip Page quick footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassEmeraldOvalPill(
                    label = "اختر القارئ • ${currentReciter.nameAr.removePrefix("الشيخ ").take(14)}",
                    icon = Icons.Filled.RecordVoiceOver,
                    onClick = { showReciterSheet = true },
                    testTag = "quran_reciter_picker",
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = EmeraldCardElevated.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, RoyalGold),
                    modifier = Modifier.clickable {
                        if (!continuousScrollMode && pagerState.currentPage < pages.lastIndex) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    }
                ) {
                    Text(
                        text = if (continuousScrollMode) "متصلة" else "اقلب الصفحة ↺",
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }

    // Long-Press Quick Action Menu on Ayah
    val targetAyah = activeLongPressedAyah
    if (targetAyah != null) {
        ModalBottomSheet(
            onDismissRequest = { activeLongPressedAyah = null },
            containerColor = EmeraldDeep,
            contentColor = IvoryText
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "خيارات الآية ${targetAyah.ayahNumber} — سورة ${targetAyah.surahName}",
                    style = MaterialTheme.typography.titleLarge,
                    color = BrightGold
                )
                Text(
                    text = targetAyah.text,
                    fontFamily = AmiriFontFamily,
                    fontSize = 18.sp,
                    color = SoftChampagne
                )
                Text("تعليم الآية:", color = MutedSandText, fontSize = 13.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        HighlightColor.BLUE to AyahBlueHighlight,
                        HighlightColor.GOLD to RoyalGold,
                        HighlightColor.GREEN to AyahGreenHighlight,
                        HighlightColor.RUBY to AyahRubyHighlight
                    ).forEach { (hl, swatch) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = swatch.copy(alpha = 0.25f),
                            border = BorderStroke(1.5.dp, swatch),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onBookmarkAyah(targetAyah, hl)
                                    activeLongPressedAyah = null
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Filled.ColorLens, contentDescription = hl.labelAr, tint = swatch, modifier = Modifier.size(18.dp))
                                Text(hl.labelAr.split(" ").first(), color = IvoryText, fontSize = 11.sp)
                            }
                        }
                    }
                }
                Royal3DButton(
                    text = "مشاهدة التفسير المرئي للآية",
                    icon = Icons.Filled.AutoAwesome,
                    goldPrimary = true,
                    onClick = {
                        activeLongPressedAyah = null
                        onOpenVisualTafsirForAyah(targetAyah)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Royal3DButton(
                    text = "الرجوع وسماع الآية السابقة",
                    icon = Icons.Filled.FastRewind,
                    goldPrimary = false,
                    onClick = {
                        val prevAyah = ayahs.firstOrNull { it.ayahNumber == (targetAyah.ayahNumber - 1).coerceAtLeast(1) }
                            ?: ayahs.firstOrNull()
                        activeLongPressedAyah = null
                        if (prevAyah != null) {
                            val targetPage = pages.indexOfFirst { (_, list) -> list.any { it.ayahNumber == prevAyah.ayahNumber } }.coerceAtLeast(0)
                            scope.launch { pagerState.animateScrollToPage(targetPage) }
                            onPlayAyah(prevAyah, currentReciter, true)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Royal3DButton(
                    text = "حفظ الآية (إدارة المحفوظات بالإعدادات)",
                    icon = Icons.Filled.BookmarkAdd,
                    goldPrimary = false,
                    onClick = {
                        onSaveAyahToVault(targetAyah)
                        activeLongPressedAyah = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = {
                        onBookmarkAyah(targetAyah, HighlightColor.NONE)
                        activeLongPressedAyah = null
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("إزالة العلامة عن هذه الآية", color = MutedSandText)
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    if (showSurahSheet) {
        var search by remember { mutableStateOf("") }
        val filtered = remember(search) {
            val q = search.trim()
            if (q.isEmpty()) IslamicStaticCatalog.surahs
            else IslamicStaticCatalog.surahs.filter { it.nameAr.contains(q) || it.number.toString() == q }
        }
        ModalBottomSheet(onDismissRequest = { showSurahSheet = false }, containerColor = EmeraldDeep) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("فهرس المصحف الشريف (١١٤ سورة)", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("ابحث باسم السورة أو رقمها...") },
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
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered) { meta ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (meta.number == selectedSurahNumber) RoyalGold.copy(alpha = 0.22f) else EmeraldSurface,
                            border = BorderStroke(1.dp, if (meta.number == selectedSurahNumber) BrightGold else DeepBronzeGold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth().clickable {
                                onSelectSurah(meta.number)
                                showSurahSheet = false
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${meta.number}. سورة ${meta.nameAr}", color = BrightGold, fontWeight = FontWeight.Bold)
                                Text("${meta.revelationTypeAr} • ${meta.ayahCount} آية", color = MutedSandText, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReciterSheet) {
        ModalBottomSheet(onDismissRequest = { showReciterSheet = false }, containerColor = EmeraldDeep) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("اختر الشيخ القارئ (نخبة قراء مصر والعالم الإسلامي)", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(IslamicStaticCatalog.reciters) { r ->
                        val chosen = r.id == currentReciter.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (chosen) RoyalGold.copy(alpha = 0.22f) else EmeraldSurface,
                            border = BorderStroke(1.dp, if (chosen) BrightGold else DeepBronzeGold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth().clickable {
                                onUpdateDisplayPrefs(null, null, r.id, null)
                                showReciterSheet = false
                            }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(r.nameAr, color = BrightGold, fontWeight = FontWeight.Bold)
                                Text("${r.originAr} • ${r.styleAr}", color = MutedSandText, fontSize = 12.sp)
                            }
                        }
                    }
                }
                Royal3DButton(
                    text = "بدء سماع السورة كاملة بهذا القارئ (عرض أفقي)",
                    icon = Icons.Filled.PlayArrow,
                    goldPrimary = true,
                    onClick = {
                        showReciterSheet = false
                        onStopAudio()
                        showFullSurahVideoEdit = true
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showFullSurahVideoEdit) {
        val activeAyah = remember(ayahs, playingAyahKey, selectedSurahNumber) {
            val activeNum = playingAyahKey
                ?.takeIf { it.startsWith("$selectedSurahNumber:") }
                ?.substringAfter(":")
                ?.toIntOrNull()
            ayahs.firstOrNull { it.ayahNumber == activeNum } ?: ayahs.firstOrNull()
        }
        val ayahNum = activeAyah?.ayahNumber ?: 1
        CinematicLandscapeVideoEditOverlay(
            headerTitle = "سورة ${currentSurahMeta.nameAr}",
            sceneIndexBadge = "",
            currentArabicText = activeAyah?.text
                ?: "جارٍ تحميل سورة ${currentSurahMeta.nameAr}...",
            secondaryCaption = null,
            progress = audioProgress,
            isPlaying = isAudioStreaming,
            sceneStepIndex = (ayahNum - 1).coerceAtLeast(0),
            preferredBackdropRes = null,
            reciters = IslamicStaticCatalog.reciters,
            selectedReciter = currentReciter,
            hideVerseNumbersAndBadges = true,
            onSelectReciter = { chosenReciter ->
                onUpdateDisplayPrefs(null, null, chosenReciter.id, null)
                if (isLandscapeGateReady) {
                    onRestartSurahFromAyah(chosenReciter, ayahNum)
                }
            },
            onTogglePlay = {
                if (isAudioStreaming) {
                    onPauseAudio()
                } else if (playingAyahKey != null) {
                    onResumeAudio()
                } else {
                    onStartFullSurah(currentReciter, ayahNum)
                }
            },
            onPrevious = {
                val prevNum = (ayahNum - 1).coerceAtLeast(1)
                onRestartSurahFromAyah(currentReciter, prevNum)
            },
            onNext = {
                val maxAyah = ayahs.lastOrNull()?.ayahNumber ?: ayahNum
                val nextNum = (ayahNum + 1).coerceAtMost(maxAyah)
                onRestartSurahFromAyah(currentReciter, nextNum)
            },
            onLandscapeGateStateChanged = { ready ->
                isLandscapeGateReady = ready
            },
            onDismiss = {
                showFullSurahVideoEdit = false
                isLandscapeGateReady = false
                onStopAudio()
            }
        )
    }

    if (showTypographySheet) {
        ModalBottomSheet(onDismissRequest = { showTypographySheet = false }, containerColor = EmeraldDeep) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("اختر الخط العربي المريح للعين", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                QuranFontStyle.entries.forEach { st ->
                    val chosen = st == fontStyle
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (chosen) RoyalGold.copy(alpha = 0.22f) else EmeraldSurface,
                        border = BorderStroke(1.dp, if (chosen) BrightGold else DeepBronzeGold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().clickable {
                            onUpdateDisplayPrefs(st, null, null, null)
                            showTypographySheet = false
                        }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(st.labelAr, color = BrightGold, fontWeight = FontWeight.Bold)
                            Text(
                                text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                fontFamily = when (st) {
                                    QuranFontStyle.AMIRI -> AmiriFontFamily
                                    QuranFontStyle.NOTO_NASKH -> NotoNaskhArabicFontFamily
                                    QuranFontStyle.TAJAWAL -> TajawalFontFamily
                                },
                                fontSize = 20.sp,
                                color = IvoryText
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRangeSheet) {
        var fromInput by remember(selectedSurahNumber) { mutableStateOf("1") }
        var toInput by remember(selectedSurahNumber) { mutableStateOf(currentSurahMeta.ayahCount.coerceAtMost(10).toString()) }
        ModalBottomSheet(onDismissRequest = { showRangeSheet = false }, containerColor = EmeraldDeep) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "سماع نطاق آيات متواصل (سورة ${currentSurahMeta.nameAr})",
                    style = MaterialTheme.typography.titleLarge,
                    color = BrightGold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = fromInput,
                        onValueChange = { fromInput = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("من آية") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrightGold,
                            unfocusedBorderColor = DeepBronzeGold,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText
                        )
                    )
                    OutlinedTextField(
                        value = toInput,
                        onValueChange = { toInput = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("إلى آية (حتى ${currentSurahMeta.ayahCount})") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrightGold,
                            unfocusedBorderColor = DeepBronzeGold,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText
                        )
                    )
                }
                Royal3DButton(
                    text = "تشغيل النطاق بصوت ${currentReciter.nameAr.removePrefix("الشيخ ")}",
                    icon = Icons.Filled.PlayArrow,
                    goldPrimary = true,
                    onClick = {
                        val s = fromInput.toIntOrNull()?.coerceIn(1, currentSurahMeta.ayahCount) ?: 1
                        val e = toInput.toIntOrNull()?.coerceIn(s, currentSurahMeta.ayahCount) ?: s
                        showRangeSheet = false
                        onPlayAyahRange(s, e, currentReciter)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun GlassEmeraldOvalPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = EmeraldCardElevated.copy(alpha = 0.85f),
        border = BorderStroke(1.5.dp, BrightGold),
        shadowElevation = 8.dp,
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(EmeraldDeep.copy(alpha = 0.85f), EmeraldCardElevated.copy(alpha = 0.9f), EmeraldDeep.copy(alpha = 0.85f))
                    )
                )
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = BrightGold, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                fontFamily = AmiriFontFamily,
                color = BrightGold,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GoldOrbControlButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(GoldHighlight, BrightGold, DeepBronzeGold)
                )
            )
            .border(1.2.dp, GoldHighlight, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = EmeraldDarkText,
            modifier = Modifier.size(24.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MushafArchPageFrame(
    paperTheme: MushafPaperTheme,
    surahName: String,
    subtitle: String,
    pageBadge: String,
    showBismillah: Boolean,
    fontFamily: FontFamily,
    fontSizeSp: Int,
    pageAyahs: List<QuranAyah>,
    bookmarks: List<QuranBookmark>,
    playingAyahKey: String?,
    currentReciter: ReciterInfo,
    onPlayAyah: (QuranAyah) -> Unit,
    onLongClickAyah: (QuranAyah) -> Unit,
    onFlipNext: (() -> Unit)?
) {
    Surface(
        shape = MushafPointedArchShape,
        color = paperTheme.pageBg.copy(alpha = 0.98f),
        border = BorderStroke(2.2.dp, paperTheme.borderAccent),
        shadowElevation = 14.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Double inner arch filigree + delicate horizontal ruled lines
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val inset = 9.dp.toPx()
                val springY = h * 0.14f
                val innerArch = Path().apply {
                    moveTo(w * 0.5f, inset)
                    quadraticTo(w * 0.14f, springY * 0.48f + inset, inset, springY + inset * 0.5f)
                    lineTo(inset, h - inset)
                    lineTo(w - inset, h - inset)
                    lineTo(w - inset, springY + inset * 0.5f)
                    quadraticTo(w * 0.86f, springY * 0.48f + inset, w * 0.5f, inset)
                    close()
                }
                drawPath(innerArch, color = paperTheme.borderAccent.copy(alpha = 0.5f), style = Stroke(width = 1.dp.toPx()))

                // Subtle lined page stripes matching the Mushaf reference image
                val startY = (h * 0.25f).coerceAtLeast(130.dp.toPx())
                val lineSpacing = 34.dp.toPx()
                var y = startY
                while (y < h - 42.dp.toPx()) {
                    drawLine(
                        color = paperTheme.borderAccent.copy(alpha = 0.14f),
                        start = Offset(22.dp.toPx(), y),
                        end = Offset(w - 22.dp.toPx(), y),
                        strokeWidth = 0.8.dp.toPx()
                    )
                    y += lineSpacing
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                EightPointStarBadge(size = 24.dp, tint = paperTheme.borderAccent)
                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = paperTheme.bannerBg,
                    border = BorderStroke(1.3.dp, paperTheme.borderAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "سُورَةُ $surahName",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = AmiriFontFamily,
                                color = if (paperTheme == MushafPaperTheme.NIGHT_MUSHAF) BrightGold else Color(0xFF5A3F09),
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "$subtitle • $pageBadge",
                            style = MaterialTheme.typography.labelSmall.copy(color = paperTheme.metaTextColor)
                        )
                    }
                }

                if (showBismillah) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                        fontFamily = fontFamily,
                        fontSize = (fontSizeSp + 2).sp,
                        color = if (paperTheme == MushafPaperTheme.NIGHT_MUSHAF) BrightGold else Color(0xFF6B4C0E),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "اضغط للتلاوة • اضغط مطولاً للتفسير المرئي أو التلوين",
                    style = MaterialTheme.typography.labelSmall.copy(color = paperTheme.metaTextColor),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                pageAyahs.forEach { ayah ->
                    val bookmark = bookmarks.firstOrNull {
                        it.surahNumber.toInt() == ayah.surahNumber && it.ayahNumber.toInt() == ayah.ayahNumber
                    }
                    val hlColor = HighlightColor.fromRaw(bookmark?.highlightColor)
                    val isPlaying = playingAyahKey == "${ayah.surahNumber}:${ayah.ayahNumber}"
                    val lightPaper = paperTheme != MushafPaperTheme.NIGHT_MUSHAF

                    val highlightBg = when {
                        isPlaying -> RoyalGold.copy(alpha = 0.24f)
                        bookmark == null -> Color.Transparent
                        hlColor == HighlightColor.BLUE -> AyahBlueHighlight.copy(alpha = if (lightPaper) 0.14f else 0.28f)
                        hlColor == HighlightColor.GOLD -> RoyalGold.copy(alpha = 0.22f)
                        hlColor == HighlightColor.GREEN -> AyahGreenHighlight.copy(alpha = 0.22f)
                        hlColor == HighlightColor.RUBY -> AyahRubyHighlight.copy(alpha = 0.22f)
                        else -> Color.Transparent
                    }

                    val borderAccent = when {
                        isPlaying -> RoyalGold
                        bookmark != null && hlColor == HighlightColor.BLUE -> AyahBlueHighlight
                        bookmark != null && hlColor == HighlightColor.GOLD -> RoyalGold
                        bookmark != null && hlColor == HighlightColor.GREEN -> AyahGreenHighlight
                        bookmark != null && hlColor == HighlightColor.RUBY -> AyahRubyHighlight
                        else -> Color.Transparent
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(highlightBg)
                            .then(
                                if (borderAccent != Color.Transparent) {
                                    Modifier.border(1.2.dp, borderAccent, RoundedCornerShape(12.dp))
                                } else Modifier
                            )
                            .combinedClickable(
                                onClick = { onPlayAyah(ayah) },
                                onLongClick = { onLongClickAyah(ayah) }
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("ayah_${ayah.surahNumber}_${ayah.ayahNumber}")
                    ) {
                        Column {
                            Text(
                                text = "${ayah.text}  ﴿${ayah.ayahNumber}﴾",
                                fontFamily = fontFamily,
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * 1.7f).sp,
                                color = if (bookmark != null && hlColor == HighlightColor.BLUE && lightPaper) {
                                    AyahBlueContainer
                                } else paperTheme.textColor,
                                textDecoration = if (bookmark != null && hlColor == HighlightColor.BLUE) {
                                    TextDecoration.Underline
                                } else TextDecoration.None
                            )
                            if (isPlaying) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "يتلو الآن: ${currentReciter.nameAr}",
                                        fontSize = 11.sp,
                                        color = if (lightPaper) Color(0xFF6B4C0E) else BrightGold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pageBadge,
                        color = paperTheme.metaTextColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (onFlipNext != null) {
                        Text(
                            text = "اقلب الصفحة ←",
                            color = if (paperTheme == MushafPaperTheme.NIGHT_MUSHAF) BrightGold else Color(0xFF6B4C0E),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable(onClick = onFlipNext)
                        )
                    }
                }
            }
        }
    }
}
