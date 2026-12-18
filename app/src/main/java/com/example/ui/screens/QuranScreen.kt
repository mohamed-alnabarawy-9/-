package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.IslamicStaticCatalog
import com.example.data.OfflineStorageManager
import com.example.data.QuranDownloadPhase
import com.example.data.QuranNetworkRepository
import com.example.data.QuranOfflineDownloadManager
import com.example.data.QuranPlaybackStatus
import com.example.data.QuranTajweedAnnotator
import com.example.data.TajweedRuleType
import com.example.model.TafsirEntry
import com.example.model.HighlightColor
import com.example.model.QuranAyah
import com.example.model.QuranBookmark
import com.example.model.QuranFontStyle
import com.example.model.QuranReadMode
import com.example.model.ReciterInfo
import com.example.model.UserProfile
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AmiriQuranFontFamily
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
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import com.example.ui.theme.TajawalFontFamily
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.absoluteValue
import kotlin.math.cos
import kotlin.math.sin

private val MushafSkyTop = Color(0xFF031F1A)
private val MushafSkyMid = Color(0xFF06372C)
private val MushafFrameEmerald = Color(0xFF073A29)
private val MushafFrameDarkEmerald = Color(0xFF032117)
private val MushafGoldBright = Color(0xFFF3CE6B)
private val MushafGoldDeep = Color(0xFFB38422)
private val MushafCrimsonRed = Color(0xFFE52424)
private val MushafCrimsonDark = Color(0xFFA91111)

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
        pageBg = Color(0xFFF7EED5),
        bannerBg = Color(0xFFEDE0BD),
        textColor = Color(0xFF1A1710),
        metaTextColor = Color(0xFF6B5224),
        borderAccent = Color(0xFFC59B38)
    ),
    CRISP_IVORY(
        labelAr = "عاجي نقي",
        pageBg = Color(0xFFFCFBF7),
        bannerBg = Color(0xFFF1EBD9),
        textColor = Color(0xFF141414),
        metaTextColor = Color(0xFF5C4B28),
        borderAccent = Color(0xFFA07A2A)
    ),
    NIGHT_MUSHAF(
        labelAr = "مصحف ليلي",
        pageBg = Color(0xFF073327),
        bannerBg = Color(0xFF0C4838),
        textColor = Color(0xFFFAF5E8),
        metaTextColor = Color(0xFFE6CE8D),
        borderAccent = Color(0xFFD9B25F)
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    playbackStatus: QuranPlaybackStatus = QuranPlaybackStatus.IDLE,
    playbackError: String? = null,
    waveformLevels: List<Float> = emptyList(),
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
    val cleanReciterDisplay = remember(currentReciter.nameAr) {
        currentReciter.nameAr.removePrefix("الشيخ ").trim()
    }
    val fontStyle = remember(profile?.quranFontStyle) {
        QuranFontStyle.fromRaw(profile?.quranFontStyle)
    }
    val readMode = remember(profile?.quranReadMode) {
        QuranReadMode.fromRaw(profile?.quranReadMode)
    }
    val fontSizeSp = if (readMode == QuranReadMode.ORIGINAL_MUSHAF_PAGE) {
        23
    } else {
        (profile?.quranFontSizeSp ?: 24L).toInt().coerceIn(18, 36)
    }

    // Authentic Madinah Mushaf page grouping by ayah.page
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
    var showOptionsSheet by remember { mutableStateOf(false) }
    var showTajweedLegendSheet by remember { mutableStateOf(false) }
    var showRangeSheet by remember { mutableStateOf(false) }
    var activeSelectedAyah by remember { mutableStateOf<QuranAyah?>(null) }
    var tafsirAyah by remember { mutableStateOf<QuranAyah?>(null) }
    var tafsirEntries by remember { mutableStateOf<List<TafsirEntry>>(emptyList()) }
    var isTafsirLoading by remember { mutableStateOf(false) }
    var tafsirIsOfflineNotice by remember { mutableStateOf(false) }
    var paperTheme by remember { mutableStateOf(MushafPaperTheme.VINTAGE_PARCHMENT) }
    var continuousScrollMode by remember { mutableStateOf(false) }
    var showFullSurahVideoEdit by remember { mutableStateOf(false) }
    val quranContext = LocalContext.current
    val downloadState by QuranOfflineDownloadManager.downloadState.collectAsStateWithLifecycle()
    val downloadedSummaries by QuranOfflineDownloadManager.downloadedSummaries.collectAsStateWithLifecycle()
    var showLargeDownloadConfirm by remember { mutableStateOf(false) }
    var showDeleteSurahAudioConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(tafsirAyah?.surahNumber) {
        val target = tafsirAyah ?: return@LaunchedEffect
        isTafsirLoading = true
        try {
            val (entries, isLive) = QuranNetworkRepository.getSurahTafsir(target.surahNumber)
            tafsirEntries = entries
            tafsirIsOfflineNotice = !isLive
        } catch (_: Exception) {
            tafsirEntries = emptyList()
            tafsirIsOfflineNotice = true
        } finally {
            isTafsirLoading = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopAudio()
        }
    }

    val fontFamily = if (readMode == QuranReadMode.ORIGINAL_MUSHAF_PAGE) {
        AmiriQuranFontFamily
    } else {
        when (fontStyle) {
            QuranFontStyle.AMIRI -> AmiriQuranFontFamily
            QuranFontStyle.NOTO_NASKH -> NotoNaskhArabicFontFamily
            QuranFontStyle.TAJAWAL -> TajawalFontFamily
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MushafSkyTop, MushafSkyMid, MushafFrameDarkEmerald, MushafSkyTop)
                )
            )
    ) {
        // Moonlit mosque sanctuary sky backdrop along upper header area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .align(Alignment.TopCenter)
        ) {
            AsyncDrawableImage(
                drawableRes = R.drawable.img_bg_mushaf_sanctuary,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                targetMaxDimPx = 900,
                alpha = 0.45f,
                modifier = Modifier.fillMaxSize()
            )
            MushafNightSkyAtmosphere(modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MushafSkyTop.copy(alpha = 0.32f),
                                MushafFrameDarkEmerald.copy(alpha = 0.94f)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. TOP HEADER BAR (Fixed physical layout: Options left, Reciter/Surah panel upper-right, Red X top-right)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Subtle Mushaf Display & Surah Options button (top-left)
                    IconButton(
                        onClick = { showOptionsSheet = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(EmeraldCardElevated.copy(alpha = 0.92f))
                            .border(1.3.dp, MushafGoldBright, CircleShape)
                            .testTag("quran_options_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "خيارات المصحف والخط",
                            tint = MushafGoldBright
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Upper-Right Reciter & Surah Information Panel
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.TopEnd
                    ) {
                        UpperRightReciterAndSurahCard(
                            reciterNameDisplay = "الشيخ $cleanReciterDisplay",
                            surahNameDisplay = "سورة ${currentSurahMeta.nameAr}",
                            onClickReciter = { showReciterSheet = true },
                            onClickSurah = { showSurahSheet = true },
                            modifier = Modifier.widthIn(max = 264.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Top-Right Crimson Red X Close Button
                    IconButton(
                        onClick = {
                            onStopAudio()
                            onBack()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .shadow(10.dp, CircleShape)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(MushafCrimsonRed, MushafCrimsonDark)
                                )
                            )
                            .border(1.8.dp, Color.White.copy(alpha = 0.92f), CircleShape)
                            .testTag("section_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "إغلاق",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            // 2. GOLDEN BASMALA STRIP WITH ARABESQUE FLOURISHES (Matching reference image)
            GoldenBasmalaHeaderRow(
                text = if (selectedSurahNumber == 9) {
                    "أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ"
                } else {
                    "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
                }
            )

            Spacer(modifier = Modifier.height(4.dp))

            // 3. MAIN ILLUMINATED MADINAH MUSHAF PARCHMENT FRAME
            MushafIlluminatedBorderBox(
                paperTheme = paperTheme,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("quran_mushaf_page")
            ) {
                if (isSurahLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = paperTheme.borderAccent)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "جارٍ فتح صفحات المصحف الشريف...",
                                color = paperTheme.metaTextColor,
                                fontFamily = AmiriFontFamily,
                                fontSize = 16.sp
                            )
                        }
                    }
                } else if (continuousScrollMode && readMode == QuranReadMode.FLEXIBLE_TEXT) {
                    val firstAyah = ayahs.firstOrNull()
                    val juz = firstAyah?.juz ?: 1
                    val hizb = (((firstAyah?.hizbQuarter ?: 1) - 1).coerceAtLeast(0) / 4) + 1
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        MushafParchmentPageContent(
                            paperTheme = paperTheme,
                            surahNumber = selectedSurahNumber,
                            surahName = currentSurahMeta.nameAr,
                            revelationAndJuz = "${currentSurahMeta.revelationTypeAr} • الجزء ${QuranTajweedAnnotator.toArabicIndicDigits(juz)} • الحزب ${QuranTajweedAnnotator.toArabicIndicDigits(hizb)}",
                            pageNumber = currentSurahMeta.startPage,
                            showSurahBanner = true,
                            showInnerBasmala = selectedSurahNumber != 1 && selectedSurahNumber != 9,
                            fontFamily = fontFamily,
                            fontSizeSp = fontSizeSp,
                            pageAyahs = ayahs,
                            bookmarks = bookmarks,
                            hasPreviousPage = false,
                            hasNextPage = false,
                            onPreviousPage = {},
                            onNextPage = {},
                            onSelectAyah = { activeSelectedAyah = it }
                        )
                    }
                } else {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { pageIndex ->
                        val (realPageNum, pageAyahs) = pages.getOrElse(pageIndex) {
                            (currentSurahMeta.startPage + pageIndex) to emptyList()
                        }
                        val firstAyah = pageAyahs.firstOrNull()
                        val juz = firstAyah?.juz ?: 1
                        val hizb = (((firstAyah?.hizbQuarter ?: 1) - 1).coerceAtLeast(0) / 4) + 1
                        val pageOffset = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    rotationY = pageOffset * -18f
                                    cameraDistance = 12f * density
                                    val absOff = pageOffset.absoluteValue.coerceIn(0f, 1f)
                                    alpha = 1f - (absOff * 0.18f)
                                }
                                .verticalScroll(rememberScrollState())
                        ) {
                            MushafParchmentPageContent(
                                paperTheme = paperTheme,
                                surahNumber = selectedSurahNumber,
                                surahName = currentSurahMeta.nameAr,
                                revelationAndJuz = "${currentSurahMeta.revelationTypeAr} • الجزء ${QuranTajweedAnnotator.toArabicIndicDigits(juz)} • الحزب ${QuranTajweedAnnotator.toArabicIndicDigits(hizb)}",
                                pageNumber = realPageNum,
                                showSurahBanner = pageIndex == 0,
                                showInnerBasmala = pageIndex == 0 && selectedSurahNumber != 1 && selectedSurahNumber != 9,
                                fontFamily = fontFamily,
                                fontSizeSp = fontSizeSp,
                                pageAyahs = pageAyahs,
                                bookmarks = bookmarks,
                                hasPreviousPage = pageIndex > 0,
                                hasNextPage = pageIndex < pages.lastIndex,
                                onPreviousPage = {
                                    scope.launch { pagerState.animateScrollToPage((pageIndex - 1).coerceAtLeast(0)) }
                                },
                                onNextPage = {
                                    scope.launch { pagerState.animateScrollToPage((pageIndex + 1).coerceAtMost(pages.lastIndex)) }
                                },
                                onSelectAyah = { activeSelectedAyah = it }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 4. BOTTOM TAJWEED GUIDE ONLY (No listening controls or audio player underneath the Mushaf)
            TajweedGuideCard(
                lightPaper = paperTheme != MushafPaperTheme.NIGHT_MUSHAF,
                onClick = { showTajweedLegendSheet = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quran_tajweed_guide")
            )
        }
    }

    // ---- Ayah Tap / Long-Press Quick Action Sheet (Reading Bookmarks & Visual Tafsir) ----
    val targetAyah = activeSelectedAyah
    if (targetAyah != null) {
        ModalBottomSheet(
            onDismissRequest = { activeSelectedAyah = null },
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
                    text = "سورة ${targetAyah.surahName} — الآية ${QuranTajweedAnnotator.toArabicIndicDigits(targetAyah.ayahNumber)}",
                    style = MaterialTheme.typography.titleLarge,
                    color = BrightGold
                )
                Text(
                    text = targetAyah.text,
                    fontFamily = AmiriQuranFontFamily,
                    fontSize = 20.sp,
                    lineHeight = 34.sp,
                    color = SoftChampagne
                )
                Text("تمييز الآية أثناء القراءة:", color = MutedSandText, fontSize = 13.sp)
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
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    onBookmarkAyah(targetAyah, hl)
                                    activeSelectedAyah = null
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
                    text = "قراءة التفسير الميسّر للآية",
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    goldPrimary = true,
                    testTag = "quran_written_tafsir_button",
                    onClick = {
                        tafsirAyah = targetAyah
                        activeSelectedAyah = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Royal3DButton(
                    text = "حفظ الآية في المحفوظات",
                    icon = Icons.Filled.BookmarkAdd,
                    goldPrimary = false,
                    onClick = {
                        onSaveAyahToVault(targetAyah)
                        activeSelectedAyah = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = {
                        onBookmarkAyah(targetAyah, HighlightColor.NONE)
                        activeSelectedAyah = null
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("إزالة العلامة عن هذه الآية", color = MutedSandText)
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    // ---- Written Tafsir (التفسير الميسّر) Inline Sheet ----
    val activeTafsirAyah = tafsirAyah
    if (activeTafsirAyah != null) {
        val matchedTafsir = remember(tafsirEntries, activeTafsirAyah.ayahNumber) {
            tafsirEntries.firstOrNull { it.ayahNumber == activeTafsirAyah.ayahNumber }
        }
        ModalBottomSheet(
            onDismissRequest = { tafsirAyah = null },
            containerColor = EmeraldDeep,
            contentColor = IvoryText
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "التفسير الميسّر — سورة ${activeTafsirAyah.surahName} (${QuranTajweedAnnotator.toArabicIndicDigits(activeTafsirAyah.ayahNumber)})",
                    style = MaterialTheme.typography.titleLarge,
                    color = BrightGold
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldSurface,
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = activeTafsirAyah.text,
                        fontFamily = AmiriQuranFontFamily,
                        fontSize = 20.sp,
                        lineHeight = 36.sp,
                        color = SoftChampagne,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                if (isTafsirLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(color = BrightGold, modifier = Modifier.size(22.dp))
                        Text("جارٍ جلب التفسير الميسّر للآية...", color = SoftChampagne)
                    }
                } else if (matchedTafsir != null) {
                    Text(
                        text = matchedTafsir.tafsirText,
                        color = IvoryText,
                        fontSize = 16.sp,
                        lineHeight = 27.sp
                    )
                    Text(
                        text = if (tafsirIsOfflineNotice) {
                            "المصدر: ${matchedTafsir.sourceAr} (نسخة محفوظة محلياً)"
                        } else {
                            "المصدر: ${matchedTafsir.sourceAr}"
                        },
                        color = MutedSandText,
                        fontSize = 12.sp
                    )
                } else {
                    Text(
                        text = "تعذّر جلب تفسير هذه الآية حالياً. تحقق من اتصال الإنترنت ثم أعد المحاولة.",
                        color = SoftChampagne,
                        fontSize = 14.sp,
                        lineHeight = 22.sp
                    )
                }
                Royal3DButton(
                    text = "إغلاق التفسير",
                    goldPrimary = false,
                    onClick = { tafsirAyah = null },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    // ---- Mushaf Display, Paper Theme, Typography & Separate Listening Launcher Sheet ----
    if (showOptionsSheet) {
        ModalBottomSheet(onDismissRequest = { showOptionsSheet = false }, containerColor = EmeraldDeep) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("إعدادات المصحف والقراءة", style = MaterialTheme.typography.titleLarge, color = BrightGold)

                // Surah & Reciter Quick Switchers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Royal3DButton(
                        text = "اختيار السورة",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        goldPrimary = false,
                        onClick = {
                            showOptionsSheet = false
                            showSurahSheet = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Royal3DButton(
                        text = "اختيار القارئ",
                        icon = Icons.Filled.Mosque,
                        goldPrimary = false,
                        onClick = {
                            showOptionsSheet = false
                            showReciterSheet = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Paper Theme Selector
                Text("لون ورق المصحف:", color = SoftChampagne, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MushafPaperTheme.entries.forEach { theme ->
                        val chosen = theme == paperTheme
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = theme.pageBg,
                            border = BorderStroke(if (chosen) 2.2.dp else 1.dp, if (chosen) BrightGold else DeepBronzeGold),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { paperTheme = theme }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = theme.labelAr,
                                    color = theme.textColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Read Mode & Continuous Scroll
                Text("نظام العرض:", color = SoftChampagne, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuranReadMode.entries.forEach { modeOpt ->
                        val chosen = modeOpt == readMode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (chosen) RoyalGold else EmeraldSurface,
                            border = BorderStroke(1.2.dp, BrightGold),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable {
                                    onUpdateDisplayPrefs(null, null, null, modeOpt)
                                    if (modeOpt == QuranReadMode.ORIGINAL_MUSHAF_PAGE) {
                                        continuousScrollMode = false
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = modeOpt.labelAr,
                                    color = if (chosen) EmeraldDarkText else SoftChampagne,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                if (readMode == QuranReadMode.FLEXIBLE_TEXT) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("حجم الخط ($fontSizeSp)", color = SoftChampagne, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(
                                onClick = { onUpdateDisplayPrefs(null, (fontSizeSp - 2).coerceAtLeast(18), null, null) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldCardElevated)
                                    .border(1.dp, RoyalGold, CircleShape)
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "تصغير الخط", tint = BrightGold)
                            }
                            IconButton(
                                onClick = { onUpdateDisplayPrefs(null, (fontSizeSp + 2).coerceAtMost(36), null, null) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldCardElevated)
                                    .border(1.dp, RoyalGold, CircleShape)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "تكبير الخط", tint = BrightGold)
                            }
                        }
                    }
                }

                // Font Selector
                Text("خط المصحف:", color = SoftChampagne, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                QuranFontStyle.entries.forEach { st ->
                    val chosen = st == fontStyle
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (chosen) RoyalGold.copy(alpha = 0.22f) else EmeraldSurface,
                        border = BorderStroke(1.dp, if (chosen) BrightGold else DeepBronzeGold.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onUpdateDisplayPrefs(st, null, null, null)
                            }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = if (st == QuranFontStyle.AMIRI) "خط المصحف العثماني (أميري قرآن)" else st.labelAr,
                                color = BrightGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                            Text(
                                text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                fontFamily = when (st) {
                                    QuranFontStyle.AMIRI -> AmiriQuranFontFamily
                                    QuranFontStyle.NOTO_NASKH -> NotoNaskhArabicFontFamily
                                    QuranFontStyle.TAJAWAL -> TajawalFontFamily
                                },
                                fontSize = 20.sp,
                                color = IvoryText
                            )
                        }
                    }
                }

                // Offline Surah Audio Download Card (per-reciter, resume-safe, budget-aware)
                val existingSummary = remember(downloadedSummaries, currentReciter.id, currentSurahMeta.number) {
                    downloadedSummaries.firstOrNull {
                        it.reciterId == currentReciter.id && it.surahNumber == currentSurahMeta.number
                    }
                }
                val estimatedBytes = remember(currentSurahMeta.ayahCount, currentReciter.id) {
                    QuranOfflineDownloadManager.estimateSurahDownloadBytes(currentSurahMeta.ayahCount, currentReciter)
                }
                val isDownloadingThisSurah = downloadState.reciterId == currentReciter.id &&
                    downloadState.surahNumber == currentSurahMeta.number &&
                    (downloadState.phase == QuranDownloadPhase.DOWNLOADING ||
                        downloadState.phase == QuranDownloadPhase.PAUSED ||
                        downloadState.phase == QuranDownloadPhase.ERROR)

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldSurface,
                    border = BorderStroke(1.dp, DeepBronzeGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quran_offline_download_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudDownload,
                                    contentDescription = null,
                                    tint = BrightGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "تنزيل السورة للاستماع دون إنترنت",
                                        color = BrightGold,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "سورة ${currentSurahMeta.nameAr} • ${currentReciter.nameAr} • الحجم التقريبي: ${OfflineStorageManager.formatBytesAr(estimatedBytes)}",
                                        color = SoftChampagne,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            if (existingSummary != null) {
                                IconButton(
                                    onClick = { showDeleteSurahAudioConfirm = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("quran_delete_offline_surah_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "حذف تنزيل السورة",
                                        tint = MushafCrimsonRed,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        if (existingSummary != null && !isDownloadingThisSurah) {
                            Text(
                                text = if (existingSummary.isComplete) {
                                    "محمّلة بالكامل (${existingSummary.downloadedAyahCount} آية • ${OfflineStorageManager.formatBytesAr(existingSummary.totalBytes)}) — تعمل دون إنترنت."
                                } else {
                                    "محمّل جزء منها (${existingSummary.downloadedAyahCount} من ${existingSummary.expectedAyahCount} آية • ${OfflineStorageManager.formatBytesAr(existingSummary.totalBytes)})."
                                },
                                color = BrightGold,
                                fontSize = 11.5.sp
                            )
                        }

                        if (isDownloadingThisSurah) {
                            LinearProgressIndicator(
                                progress = { downloadState.progress },
                                color = BrightGold,
                                trackColor = EmeraldDeep,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Text(
                                text = downloadState.messageAr.ifBlank {
                                    "${downloadState.completedAyahs} من ${downloadState.totalAyahs} آية"
                                },
                                color = if (downloadState.phase == QuranDownloadPhase.ERROR) MushafCrimsonRed else SoftChampagne,
                                fontSize = 11.5.sp
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (downloadState.phase == QuranDownloadPhase.DOWNLOADING) {
                                    Royal3DButton(
                                        text = "إيقاف مؤقت",
                                        icon = Icons.Filled.Pause,
                                        goldPrimary = false,
                                        onClick = { QuranOfflineDownloadManager.pauseDownload() },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Royal3DButton(
                                        text = "استئناف",
                                        icon = Icons.Filled.PlayArrow,
                                        goldPrimary = true,
                                        onClick = { QuranOfflineDownloadManager.resumeDownload(quranContext) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                TextButton(
                                    onClick = { QuranOfflineDownloadManager.cancelDownload() },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("إلغاء", color = MushafCrimsonRed, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else if (existingSummary?.isComplete != true) {
                            Royal3DButton(
                                text = if (existingSummary != null) "استكمال تنزيل السورة" else "تنزيل سورة ${currentSurahMeta.nameAr}",
                                icon = Icons.Filled.CloudDownload,
                                goldPrimary = false,
                                onClick = {
                                    if (QuranOfflineDownloadManager.isLargeDownload(currentSurahMeta.ayahCount, currentReciter)) {
                                        showLargeDownloadConfirm = true
                                    } else {
                                        QuranOfflineDownloadManager.startDownload(quranContext, currentReciter, currentSurahMeta.number)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quran_download_surah_button")
                            )
                        }
                    }
                }

                // Separate Immersive Listening Screen Launcher
                Royal3DButton(
                    text = "سماع السورة كاملة (شاشة الاستماع المنفصلة)",
                    icon = Icons.Filled.Headphones,
                    goldPrimary = true,
                    onClick = {
                        showOptionsSheet = false
                        onStopAudio()
                        showFullSurahVideoEdit = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quran_full_surah_edit_button")
                )

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    if (showLargeDownloadConfirm) {
        val estBytes = QuranOfflineDownloadManager.estimateSurahDownloadBytes(currentSurahMeta.ayahCount, currentReciter)
        AlertDialog(
            onDismissRequest = { showLargeDownloadConfirm = false },
            containerColor = EmeraldDeep,
            title = { Text("تنبيه حجم التنزيل", color = BrightGold, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "حجم تنزيل سورة ${currentSurahMeta.nameAr} بصوت ${currentReciter.nameAr} يُقدّر بنحو ${OfflineStorageManager.formatBytesAr(estBytes)}. هل ترغب في بدء التنزيل الآن؟",
                    color = IvoryText,
                    lineHeight = 22.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLargeDownloadConfirm = false
                        QuranOfflineDownloadManager.startDownload(quranContext, currentReciter, currentSurahMeta.number)
                    }
                ) {
                    Text("بدء التنزيل", color = BrightGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLargeDownloadConfirm = false }) {
                    Text("إلغاء", color = SoftChampagne)
                }
            }
        )
    }

    if (showDeleteSurahAudioConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteSurahAudioConfirm = false },
            containerColor = EmeraldDeep,
            title = { Text("حذف تلاوة السورة المحمّلة؟", color = BrightGold, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "سيتم حذف الملفات الصوتية المحلية لسورة ${currentSurahMeta.nameAr} بصوت ${currentReciter.nameAr} فقط، ولن يتأثر نص المصحف أو العلامات المرجعية.",
                    color = IvoryText,
                    lineHeight = 22.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteSurahAudioConfirm = false
                        QuranOfflineDownloadManager.deleteSurahAudio(quranContext, currentReciter.id, currentSurahMeta.number)
                    }
                ) {
                    Text("حذف", color = MushafCrimsonRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteSurahAudioConfirm = false }) {
                    Text("إلغاء", color = SoftChampagne)
                }
            }
        )
    }

    // ---- Tajweed Rules Legend Sheet ----
    if (showTajweedLegendSheet) {
        ModalBottomSheet(onDismissRequest = { showTajweedLegendSheet = false }, containerColor = EmeraldDeep) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "دليل ألوان التجويد المعتمد",
                    style = MaterialTheme.typography.titleLarge,
                    color = BrightGold
                )
                TajweedRuleType.entries.forEach { rule ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldSurface,
                        border = BorderStroke(1.dp, rule.colorDarkPaper.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(rule.colorLightPaper)
                                    .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(rule.labelAr, color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(rule.descriptionAr, color = SoftChampagne, fontSize = 13.sp, lineHeight = 20.sp)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    // ---- Surah Picker Sheet (114 Surahs) ----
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectSurah(meta.number)
                                    showSurahSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${QuranTajweedAnnotator.toArabicIndicDigits(meta.number)}. سورة ${meta.nameAr}", color = BrightGold, fontWeight = FontWeight.Bold)
                                Text("${meta.revelationTypeAr} • ${QuranTajweedAnnotator.toArabicIndicDigits(meta.ayahCount)} آية", color = MutedSandText, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    // ---- Reciter Picker Sheet ----
    if (showReciterSheet) {
        ModalBottomSheet(onDismissRequest = { showReciterSheet = false }, containerColor = EmeraldDeep) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("اختر الشيخ القارئ", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                LazyColumn(modifier = Modifier.heightIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(IslamicStaticCatalog.reciters) { r ->
                        val chosen = r.id == currentReciter.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (chosen) RoyalGold.copy(alpha = 0.22f) else EmeraldSurface,
                            border = BorderStroke(1.dp, if (chosen) BrightGold else DeepBronzeGold.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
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
            }
        }
    }

    // ---- Separate Full-Surah Immersive Listening Screen (preserved cleanly) ----
    if (showFullSurahVideoEdit) {
        val activeAyahNum = remember(playingAyahKey, selectedSurahNumber, ayahs) {
            playingAyahKey
                ?.takeIf { it.startsWith("$selectedSurahNumber:") }
                ?.substringAfter(":")
                ?.toIntOrNull()
                ?: ayahs.firstOrNull()?.ayahNumber
                ?: 1
        }
        ImmersiveVerticalQuranOverlay(
            reciter = currentReciter,
            waveformLevels = waveformLevels,
            playbackStatus = playbackStatus,
            playbackError = playbackError,
            onStartPlayback = {
                if (playingAyahKey == null && ayahs.isNotEmpty()) {
                    onStartFullSurah(currentReciter, 1)
                }
            },
            onTogglePlay = {
                when (playbackStatus) {
                    QuranPlaybackStatus.PLAYING -> onPauseAudio()
                    QuranPlaybackStatus.PAUSED -> onResumeAudio()
                    else -> onStartFullSurah(currentReciter, if (playingAyahKey != null) activeAyahNum else 1)
                }
            },
            onPrevious = {
                val prevNum = (activeAyahNum - 1).coerceAtLeast(1)
                onRestartSurahFromAyah(currentReciter, prevNum)
            },
            onNext = {
                val maxAyah = ayahs.lastOrNull()?.ayahNumber ?: activeAyahNum
                val nextNum = (activeAyahNum + 1).coerceAtMost(maxAyah)
                onRestartSurahFromAyah(currentReciter, nextNum)
            },
            onDismiss = {
                showFullSurahVideoEdit = false
                onStopAudio()
            }
        )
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
                    text = "سماع نطاق آيات (سورة ${currentSurahMeta.nameAr})",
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
                            focusedBorderColor = RoyalGold,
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
                            focusedBorderColor = RoyalGold,
                            unfocusedBorderColor = DeepBronzeGold,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText
                        )
                    )
                }
                Royal3DButton(
                    text = "تشغيل النطاق بصوت $cleanReciterDisplay",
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
private fun MushafNightSkyAtmosphere(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val moonCenter = Offset(w * 0.24f, h * 0.26f)
            val lanternLeft = Offset(w * 0.08f, h * 0.36f)
            val lanternRight = Offset(w * 0.94f, h * 0.42f)

            val moonGlow = Brush.radialGradient(
                colors = listOf(Color(0xFFFFF4C8).copy(alpha = 0.55f), MushafGoldBright.copy(alpha = 0.16f), Color.Transparent),
                center = moonCenter,
                radius = 48.dp.toPx()
            )
            val lanternGlowLeft = Brush.radialGradient(
                colors = listOf(Color(0xFFFFC14D).copy(alpha = 0.42f), Color.Transparent),
                center = lanternLeft,
                radius = 44.dp.toPx()
            )
            val lanternGlowRight = Brush.radialGradient(
                colors = listOf(Color(0xFFFFC14D).copy(alpha = 0.38f), Color.Transparent),
                center = lanternRight,
                radius = 44.dp.toPx()
            )
            onDrawBehind {
                drawRect(brush = moonGlow)
                drawCircle(color = Color(0xFFFFF8DF).copy(alpha = 0.85f), radius = 15.dp.toPx(), center = moonCenter)
                drawRect(brush = lanternGlowLeft)
                drawRect(brush = lanternGlowRight)
            }
        }
    )
}

@Composable
private fun UpperRightReciterAndSurahCard(
    reciterNameDisplay: String,
    surahNameDisplay: String,
    onClickReciter: () -> Unit,
    onClickSurah: () -> Unit,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MushafFrameDarkEmerald.copy(alpha = 0.92f),
            border = BorderStroke(1.6.dp, MushafGoldBright),
            shadowElevation = 10.dp,
            modifier = modifier
        ) {
            Box(
                modifier = Modifier
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MushafFrameEmerald.copy(alpha = 0.96f),
                                MushafFrameDarkEmerald.copy(alpha = 0.96f)
                            )
                        )
                    )
                    .padding(3.dp)
                    .border(0.7.dp, MushafGoldDeep.copy(alpha = 0.65f), RoundedCornerShape(15.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Ornate Scholar/Mushaf Crest Medallion on right edge of card
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(EmeraldCardElevated, MushafFrameDarkEmerald)
                                )
                            )
                            .border(1.5.dp, MushafGoldBright, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mosque,
                            contentDescription = null,
                            tint = MushafGoldBright,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Reciter + Surah info stacked neatly on the right with full 48dp touch targets
                    Column(
                        modifier = Modifier.weight(1f, fill = false),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onClickReciter)
                                .padding(horizontal = 2.dp, vertical = 4.dp)
                                .testTag("quran_reciter_picker")
                        ) {
                            Text(
                                text = reciterNameDisplay,
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                lineHeight = 18.sp,
                                color = SoftChampagne,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(
                                imageVector = Icons.Filled.ExpandMore,
                                contentDescription = "تغيير القارئ",
                                tint = MushafGoldBright,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        // Delicate gold ornament divider line
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .drawWithCache {
                                    val cy = size.height * 0.5f
                                    val midX = size.width * 0.5f
                                    val diamond = Path().apply {
                                        moveTo(midX, cy - 2.5.dp.toPx())
                                        lineTo(midX + 4.dp.toPx(), cy)
                                        lineTo(midX, cy + 2.5.dp.toPx())
                                        lineTo(midX - 4.dp.toPx(), cy)
                                        close()
                                    }
                                    val brush = Brush.horizontalGradient(
                                        colors = listOf(Color.Transparent, MushafGoldBright, Color.Transparent)
                                    )
                                    onDrawBehind {
                                        drawLine(brush = brush, start = Offset(0f, cy), end = Offset(size.width, cy), strokeWidth = 1.dp.toPx())
                                        drawPath(diamond, color = MushafGoldBright)
                                    }
                                }
                        )

                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onClickSurah)
                                .padding(horizontal = 2.dp, vertical = 4.dp)
                                .testTag("quran_surah_picker")
                        ) {
                            Text(
                                text = surahNameDisplay,
                                fontFamily = AmiriQuranFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                color = MushafGoldBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(
                                imageVector = Icons.Filled.ExpandMore,
                                contentDescription = "تغيير السورة",
                                tint = MushafGoldBright,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoldenBasmalaHeaderRow(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        GoldFlourishWing(flip = false, modifier = Modifier.weight(1f).height(14.dp))
        Text(
            text = text,
            fontFamily = AmiriQuranFontFamily,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = MushafGoldBright,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        GoldFlourishWing(flip = true, modifier = Modifier.weight(1f).height(14.dp))
    }
}

@Composable
private fun GoldFlourishWing(flip: Boolean, modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val cy = h * 0.5f
            val dir = if (flip) -1f else 1f
            val startX = if (flip) w else 0f
            val endX = if (flip) 0f else w
            val stroke = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
            val scrollPath = Path().apply {
                moveTo(startX, cy)
                lineTo(endX - dir * 12.dp.toPx(), cy)
                quadraticTo(endX - dir * 6.dp.toPx(), cy - 5.dp.toPx(), endX - dir * 2.dp.toPx(), cy)
                quadraticTo(endX - dir * 6.dp.toPx(), cy + 5.dp.toPx(), endX - dir * 12.dp.toPx(), cy)
            }
            val lineBrush = Brush.horizontalGradient(
                colors = if (flip) listOf(MushafGoldBright, Color.Transparent) else listOf(Color.Transparent, MushafGoldBright)
            )
            onDrawBehind {
                drawPath(path = scrollPath, brush = lineBrush, style = stroke)
                drawCircle(color = MushafGoldBright, radius = 2.dp.toPx(), center = Offset(endX - dir * 8.dp.toPx(), cy))
            }
        }
    )
}

@Composable
private fun MushafIlluminatedBorderBox(
    paperTheme: MushafPaperTheme,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .shadow(16.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(MushafFrameDarkEmerald)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val outerPad = 2.dp.toPx()
                val band = 11.dp.toPx()
                val goldBright = MushafGoldBright
                val goldDeep = MushafGoldDeep
                val filigreePath = Path().apply {
                    val step = 18.dp.toPx()
                    val r = 3.5.dp.toPx()
                    // Top & Bottom ornamental diamonds along emerald frame band
                    var x = band + step * 0.5f
                    while (x < w - band) {
                        val topY = band * 0.55f
                        val botY = h - band * 0.55f
                        moveTo(x, topY - r); lineTo(x + r, topY); lineTo(x, topY + r); lineTo(x - r, topY); close()
                        moveTo(x, botY - r); lineTo(x + r, botY); lineTo(x, botY + r); lineTo(x - r, botY); close()
                        x += step
                    }
                    // Left & Right ornamental diamonds along emerald frame band
                    var y = band + step * 0.5f
                    while (y < h - band) {
                        val leftX = band * 0.55f
                        val rightX = w - band * 0.55f
                        moveTo(leftX, y - r); lineTo(leftX + r, y); lineTo(leftX, y + r); lineTo(leftX - r, y); close()
                        moveTo(rightX, y - r); lineTo(rightX + r, y); lineTo(rightX, y + r); lineTo(rightX - r, y); close()
                        y += step
                    }
                }
                val outerStroke = Stroke(width = 1.6.dp.toPx())
                val innerStroke = Stroke(width = 1.1.dp.toPx())
                val patternStroke = Stroke(width = 0.85.dp.toPx())

                onDrawBehind {
                    // Outer double gold rule
                    drawRoundRect(
                        color = goldBright,
                        topLeft = Offset(outerPad, outerPad),
                        size = Size(w - outerPad * 2f, h - outerPad * 2f),
                        cornerRadius = CornerRadius(12.dp.toPx()),
                        style = outerStroke
                    )
                    drawPath(path = filigreePath, color = goldBright.copy(alpha = 0.72f), style = patternStroke)
                    // Inner gold border wrapping parchment
                    drawRoundRect(
                        color = goldDeep,
                        topLeft = Offset(band, band),
                        size = Size(w - band * 2f, h - band * 2f),
                        cornerRadius = CornerRadius(8.dp.toPx()),
                        style = innerStroke
                    )
                }
            }
            .padding(12.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        paperTheme.pageBg,
                        paperTheme.bannerBg.copy(alpha = 0.45f)
                    )
                )
            )
            .background(paperTheme.pageBg.copy(alpha = 0.90f))
            .border(1.2.dp, paperTheme.borderAccent, RoundedCornerShape(8.dp))
    ) {
        content()
    }
}

@Composable
private fun MushafParchmentPageContent(
    paperTheme: MushafPaperTheme,
    surahNumber: Int,
    surahName: String,
    revelationAndJuz: String,
    pageNumber: Int,
    showSurahBanner: Boolean,
    showInnerBasmala: Boolean,
    fontFamily: FontFamily,
    fontSizeSp: Int,
    pageAyahs: List<QuranAyah>,
    bookmarks: List<QuranBookmark>,
    hasPreviousPage: Boolean,
    hasNextPage: Boolean,
    onPreviousPage: () -> Unit,
    onNextPage: () -> Unit,
    onSelectAyah: (QuranAyah) -> Unit
) {
    val lightPaper = paperTheme != MushafPaperTheme.NIGHT_MUSHAF

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val lineColor = paperTheme.borderAccent.copy(alpha = 0.16f)
                val innerFrameColor = paperTheme.borderAccent.copy(alpha = 0.42f)
                val inset = 5.dp.toPx()
                val step = 36.dp.toPx()
                val startY = if (showSurahBanner) 114.dp.toPx() else 28.dp.toPx()
                onDrawBehind {
                    // Subtle parchment inner double frame
                    drawRoundRect(
                        color = innerFrameColor,
                        topLeft = Offset(inset, inset),
                        size = Size(w - inset * 2f, h - inset * 2f),
                        cornerRadius = CornerRadius(6.dp.toPx()),
                        style = Stroke(width = 0.8.dp.toPx())
                    )
                    // Delicate printed Mushaf horizontal guide rules
                    var y = startY
                    while (y < h - 38.dp.toPx()) {
                        drawLine(
                            color = lineColor,
                            start = Offset(14.dp.toPx(), y),
                            end = Offset(w - 14.dp.toPx(), y),
                            strokeWidth = 0.75.dp.toPx()
                        )
                        y += step
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showSurahBanner) {
                MushafSurahHeadingCartouche(
                    surahName = surahName,
                    subtitle = revelationAndJuz,
                    paperTheme = paperTheme
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            if (showInnerBasmala) {
                Text(
                    text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                    fontFamily = AmiriQuranFontFamily,
                    fontSize = (fontSizeSp + 1).sp,
                    color = if (lightPaper) Color(0xFF4A3306) else BrightGold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                )
            }

            // Build verified Uthmani AnnotatedString with Tajweed spans + Inline Verse Medallions
            val bookmarkMap = remember(bookmarks) {
                bookmarks.associateBy { "${it.surahNumber}:${it.ayahNumber}" }
            }
            val pageTextBundle = remember(pageAyahs, bookmarkMap, paperTheme) {
                val ranges = ArrayList<Pair<IntRange, QuranAyah>>(pageAyahs.size)
                val inlineMap = LinkedHashMap<String, InlineTextContent>(pageAyahs.size)

                val annotated = buildAnnotatedString {
                    pageAyahs.forEachIndexed { idx, ayah ->
                        val startOffset = length
                        val tajweedSpans = QuranTajweedAnnotator.analyzeTajweedSpans(ayah.text)
                        val bm = bookmarkMap["${ayah.surahNumber}:${ayah.ayahNumber}"]
                        val hlColor = HighlightColor.fromRaw(bm?.highlightColor)

                        val ayahHighlightBg = when (hlColor) {
                            HighlightColor.BLUE -> AyahBlueHighlight.copy(alpha = if (lightPaper) 0.16f else 0.28f)
                            HighlightColor.GOLD -> RoyalGold.copy(alpha = 0.22f)
                            HighlightColor.GREEN -> AyahGreenHighlight.copy(alpha = 0.20f)
                            HighlightColor.RUBY -> AyahRubyHighlight.copy(alpha = 0.20f)
                            HighlightColor.NONE -> Color.Transparent
                        }

                        val baseColor = if (hlColor == HighlightColor.BLUE && lightPaper) {
                            AyahBlueContainer
                        } else {
                            paperTheme.textColor
                        }

                        pushStyle(
                            SpanStyle(
                                color = baseColor,
                                background = ayahHighlightBg
                            )
                        )
                        append(ayah.text)
                        pop()

                        // Apply verified Tajweed coloring onto exact Uthmani character spans
                        tajweedSpans.forEach { span ->
                            val absStart = (startOffset + span.start).coerceIn(startOffset, length)
                            val absEnd = (startOffset + span.end).coerceIn(absStart, length)
                            if (absEnd > absStart) {
                                addStyle(
                                    style = SpanStyle(
                                        color = if (lightPaper) span.rule.colorLightPaper else span.rule.colorDarkPaper
                                    ),
                                    start = absStart,
                                    end = absEnd
                                )
                            }
                        }

                        val badgeId = "ayah_medallion_${ayah.surahNumber}_${ayah.ayahNumber}"
                        val arabicDigits = QuranTajweedAnnotator.toArabicIndicDigits(ayah.ayahNumber)
                        append(" ")
                        appendInlineContent(badgeId, "﴿$arabicDigits﴾")
                        if (idx != pageAyahs.lastIndex) {
                            append(if (surahNumber == 1 || pageAyahs.size <= 7) "\n" else " ")
                        }

                        val endOffset = length
                        ranges.add((startOffset until endOffset) to ayah)

                        inlineMap[badgeId] = InlineTextContent(
                            placeholder = Placeholder(
                                width = 32.sp,
                                height = 32.sp,
                                placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                            )
                        ) {
                            MushafVerseNumberMedallion(
                                arabicDigits = arabicDigits,
                                paperTheme = paperTheme
                            )
                        }
                    }
                }
                Triple(annotated, inlineMap, ranges)
            }

            var textLayoutResult by remember(pageAyahs) { mutableStateOf<TextLayoutResult?>(null) }
            val useCenteredFatihahStyle = surahNumber == 1 || pageAyahs.size <= 7

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = pageTextBundle.first,
                    inlineContent = pageTextBundle.second,
                    style = TextStyle(
                        fontFamily = fontFamily,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * if (useCenteredFatihahStyle) 1.95f else 1.85f).sp,
                        textAlign = if (useCenteredFatihahStyle) TextAlign.Center else TextAlign.Justify,
                        textDirection = TextDirection.Rtl,
                        color = paperTheme.textColor
                    ),
                    onTextLayout = { textLayoutResult = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .pointerInput(pageTextBundle.third) {
                            detectTapGestures(
                                onTap = { offset ->
                                    val layout = textLayoutResult ?: return@detectTapGestures
                                    val charIdx = layout.getOffsetForPosition(offset)
                                    val hit = pageTextBundle.third.firstOrNull { (range, _) -> charIdx in range }?.second
                                        ?: pageAyahs.firstOrNull()
                                    if (hit != null) onSelectAyah(hit)
                                },
                                onLongPress = { offset ->
                                    val layout = textLayoutResult ?: return@detectTapGestures
                                    val charIdx = layout.getOffsetForPosition(offset)
                                    val hit = pageTextBundle.third.firstOrNull { (range, _) -> charIdx in range }?.second
                                        ?: pageAyahs.firstOrNull()
                                    if (hit != null) onSelectAyah(hit)
                                }
                            )
                        }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Subtle printed Mushaf page-number & flip footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasPreviousPage) {
                    IconButton(onClick = onPreviousPage, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "الصفحة السابقة",
                            tint = paperTheme.metaTextColor
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                Text(
                    text = "صفحة ${QuranTajweedAnnotator.toArabicIndicDigits(pageNumber)}",
                    color = paperTheme.metaTextColor,
                    fontFamily = AmiriFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )

                if (hasNextPage) {
                    IconButton(onClick = onNextPage, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "الصفحة التالية",
                            tint = paperTheme.metaTextColor
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }
        }
    }
}

@Composable
private fun MushafSurahHeadingCartouche(
    surahName: String,
    subtitle: String,
    paperTheme: MushafPaperTheme
) {
    val lightPaper = paperTheme != MushafPaperTheme.NIGHT_MUSHAF
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = paperTheme.bannerBg.copy(alpha = 0.92f),
                shape = RoundedCornerShape(10.dp)
            )
            .border(1.4.dp, paperTheme.borderAccent, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IlluminatedRosetteEndcap(borderColor = paperTheme.borderAccent, modifier = Modifier.size(42.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "سُورَةُ $surahName",
                fontFamily = AmiriQuranFontFamily,
                fontSize = 23.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Bold,
                color = if (lightPaper) Color(0xFF2B210B) else BrightGold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontFamily = TajawalFontFamily,
                fontSize = 10.5.sp,
                color = paperTheme.metaTextColor,
                textAlign = TextAlign.Center
            )
        }

        IlluminatedRosetteEndcap(borderColor = paperTheme.borderAccent, modifier = Modifier.size(42.dp))
    }
}

@Composable
private fun IlluminatedRosetteEndcap(borderColor: Color, modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier.drawWithCache {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val r = size.minDimension * 0.44f
            val starPath = Path().apply {
                for (i in 0 until 16) {
                    val angle = (i * PI / 8.0).toFloat()
                    val rad = if (i % 2 == 0) r else r * 0.68f
                    val px = cx + cos(angle) * rad
                    val py = cy + sin(angle) * rad
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            onDrawBehind {
                drawPath(path = starPath, color = MushafFrameEmerald)
                drawPath(path = starPath, color = borderColor, style = Stroke(width = 1.4.dp.toPx()))
                drawCircle(color = MushafGoldBright.copy(alpha = 0.85f), radius = r * 0.34f, center = Offset(cx, cy))
                drawCircle(color = MushafFrameEmerald, radius = r * 0.16f, center = Offset(cx, cy))
            }
        }
    )
}

@Composable
private fun MushafVerseNumberMedallion(
    arabicDigits: String,
    paperTheme: MushafPaperTheme
) {
    val lightPaper = paperTheme != MushafPaperTheme.NIGHT_MUSHAF
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val outerR = size.minDimension * 0.46f
                    val octagram = Path().apply {
                        for (i in 0 until 16) {
                            val angle = (i * PI / 8.0).toFloat()
                            val rad = if (i % 2 == 0) outerR else outerR * 0.78f
                            val px = cx + cos(angle) * rad
                            val py = cy + sin(angle) * rad
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    onDrawBehind {
                        drawPath(path = octagram, color = paperTheme.borderAccent)
                        drawPath(
                            path = octagram,
                            color = MushafFrameDarkEmerald,
                            style = Stroke(width = 1.1.dp.toPx())
                        )
                        drawCircle(
                            color = paperTheme.pageBg,
                            radius = outerR * 0.60f,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = paperTheme.borderAccent,
                            radius = outerR * 0.60f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 0.9.dp.toPx())
                        )
                    }
                }
        )
        Text(
            text = arabicDigits,
            fontFamily = AmiriFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (arabicDigits.length >= 3) 9.sp else 11.sp,
            color = if (lightPaper) Color(0xFF1F190D) else CreamParchment,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TajweedGuideCard(
    lightPaper: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MushafFrameDarkEmerald.copy(alpha = 0.96f),
            border = BorderStroke(1.6.dp, MushafGoldBright),
            shadowElevation = 10.dp,
            modifier = modifier
                .heightIn(min = 48.dp)
                .clickable(onClick = onClick)
        ) {
            Column(
                modifier = Modifier
                    .padding(3.dp)
                    .border(0.7.dp, MushafGoldDeep.copy(alpha = 0.65f), RoundedCornerShape(19.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    GoldFlourishWing(flip = false, modifier = Modifier.weight(1f).height(10.dp))
                    Text(
                        text = "دليل التجويد",
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = MushafGoldBright,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                    GoldFlourishWing(flip = true, modifier = Modifier.weight(1f).height(10.dp))
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TajweedRuleType.entries.forEach { rule ->
                        val dotColor = if (lightPaper) rule.colorLightPaper else rule.colorDarkPaper
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .border(0.8.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                            )
                            Text(
                                text = rule.labelAr,
                                fontFamily = TajawalFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = IvoryText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
