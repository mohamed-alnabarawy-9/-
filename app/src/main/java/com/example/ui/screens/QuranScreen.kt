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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.IslamicStaticCatalog
import com.example.model.HighlightColor
import com.example.model.QuranAyah
import com.example.model.QuranBookmark
import com.example.model.QuranFontStyle
import com.example.model.ReciterInfo
import com.example.model.UserProfile
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AyahBlueContainer
import com.example.ui.theme.AyahBlueHighlight
import com.example.ui.theme.AyahGreenHighlight
import com.example.ui.theme.AyahRubyHighlight
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.NotoNaskhArabicFontFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OnyxElevated
import com.example.ui.theme.OnyxSurface
import com.example.ui.theme.ParchmentDarkText
import com.example.ui.theme.ParchmentLight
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
        labelAr = "ورق عتيق",
        pageBg = Color(0xFFF6ECD4),
        bannerBg = Color(0xFFE7D7B1),
        textColor = Color(0xFF1F170B),
        metaTextColor = Color(0xFF6B5329),
        borderAccent = Color(0xFFB38626)
    ),
    NIGHT_MUSHAF(
        labelAr = "مصحف ليلي",
        pageBg = Color(0xFF111319),
        bannerBg = Color(0xFF1B1F29),
        textColor = Color(0xFFF6F0E1),
        metaTextColor = Color(0xFFD6C59C),
        borderAccent = Color(0xFFD4AF37)
    ),
    CRISP_IVORY(
        labelAr = "أبيض مريح",
        pageBg = Color(0xFFFCFBF7),
        bannerBg = Color(0xFFF1EBD9),
        textColor = Color(0xFF141414),
        metaTextColor = Color(0xFF5C4B28),
        borderAccent = Color(0xFF8C6B1F)
    )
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
    onSelectSurah: (Int) -> Unit,
    onUpdateDisplayPrefs: (QuranFontStyle?, Int?, String?) -> Unit,
    onBookmarkAyah: (QuranAyah, HighlightColor) -> Unit,
    onPlayAyah: (QuranAyah, ReciterInfo, Boolean) -> Unit,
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
    val fontSizeSp = (profile?.quranFontSizeSp ?: 22L).toInt().coerceIn(16, 36)

    // Authentic Mushaf page chunks (7 ayahs per gilded book page)
    val pages = remember(ayahs) {
        if (ayahs.isEmpty()) emptyList() else ayahs.chunked(7)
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
    var activeLongPressedAyah by remember { mutableStateOf<QuranAyah?>(null) }
    var paperTheme by remember { mutableStateOf(MushafPaperTheme.VINTAGE_PARCHMENT) }
    var continuousScrollMode by remember { mutableStateOf(false) }

    val fontFamily = when (fontStyle) {
        QuranFontStyle.AMIRI -> AmiriFontFamily
        QuranFontStyle.NOTO_NASKH -> NotoNaskhArabicFontFamily
        QuranFontStyle.TAJAWAL -> TajawalFontFamily
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Real wooden Rahle + open gilded Mushaf sanctuary environment
        NatureBackdrop(drawableRes = R.drawable.img_bg_mushaf_sanctuary)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            // Bespoke Mushaf Top Spine Header (completely unique to Quran section)
            Surface(
                color = ObsidianBlack.copy(alpha = 0.92f),
                border = BorderStroke(1.2.dp, RoyalGold),
                shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                                .background(OnyxElevated)
                                .border(1.dp, RoyalGold, CircleShape)
                                .testTag("section_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = BrightGold)
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = OnyxElevated,
                            border = BorderStroke(1.dp, BrightGold),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                                .clickable { showSurahSheet = true }
                                .testTag("quran_surah_picker")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = BrightGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "سورة ${currentSurahMeta.nameAr} ▾",
                                    fontFamily = AmiriFontFamily,
                                    color = BrightGold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (playingAyahKey != null) {
                            IconButton(
                                onClick = onStopAudio,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(AyahRubyHighlight)
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = "إيقاف التلاوة", tint = IvoryText)
                            }
                        } else if (ayahs.isNotEmpty()) {
                            IconButton(
                                onClick = { onPlayAyah(ayahs.first(), currentReciter, true) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(RoyalGold)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "تشغيل التلاوة", tint = ObsidianBlack)
                            }
                        }
                    }

                    // Mushaf Reading Studio Toolbar (Paper theme, Flip vs Scroll mode, Reciter, Font)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Cycle 3 Mushaf paper themes
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = paperTheme.pageBg,
                            border = BorderStroke(1.dp, RoyalGold),
                            modifier = Modifier.clickable {
                                val nextOrd = (paperTheme.ordinal + 1) % MushafPaperTheme.entries.size
                                paperTheme = MushafPaperTheme.entries[nextOrd]
                            }
                        ) {
                            Text(
                                text = paperTheme.labelAr,
                                color = paperTheme.textColor,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        // Toggle Page Flip vs Continuous Scroll
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = OnyxElevated,
                            border = BorderStroke(1.dp, DeepBronzeGold),
                            modifier = Modifier.clickable { continuousScrollMode = !continuousScrollMode }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (continuousScrollMode) Icons.Filled.ViewAgenda else Icons.Filled.Swipe,
                                    contentDescription = null,
                                    tint = BrightGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (continuousScrollMode) "متصلة" else "تقليب",
                                    color = SoftChampagne,
                                    fontSize = 11.5.sp
                                )
                            }
                        }

                        // Reciter selector pill
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = OnyxElevated,
                            border = BorderStroke(1.dp, DeepBronzeGold),
                            modifier = Modifier
                                .clickable { showReciterSheet = true }
                                .testTag("quran_reciter_picker")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = currentReciter.nameAr.removePrefix("الشيخ ").take(12),
                                    color = IvoryText,
                                    fontSize = 11.5.sp,
                                    maxLines = 1
                                )
                            }
                        }

                        // Font size & font family quick controls
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onUpdateDisplayPrefs(null, (fontSizeSp - 2).coerceAtLeast(16), null) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "تصغير الخط", tint = BrightGold, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { showTypographySheet = true },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Filled.FormatSize, contentDescription = "الخط", tint = RoyalGold, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onUpdateDisplayPrefs(null, (fontSizeSp + 2).coerceAtMost(36), null) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "تكبير الخط", tint = BrightGold, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            if (isSurahLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    RoyalCard(modifier = Modifier.padding(24.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CircularProgressIndicator(color = RoyalGold)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("جارٍ فتح صفحات المصحف الشريف...", color = BrightGold)
                        }
                    }
                }
            } else if (continuousScrollMode) {
                // Continuous Reading Mushaf Scroll Mode
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        MushafOpenBookPageFrame(
                            paperTheme = paperTheme,
                            surahName = currentSurahMeta.nameAr,
                            subtitle = "${currentSurahMeta.revelationTypeAr} • ${currentSurahMeta.ayahCount} آية • قراءة متصلة",
                            showBismillah = selectedSurahNumber != 1 && selectedSurahNumber != 9,
                            fontFamily = fontFamily,
                            fontSizeSp = fontSizeSp,
                            pageAyahs = ayahs,
                            bookmarks = bookmarks,
                            playingAyahKey = playingAyahKey,
                            currentReciter = currentReciter,
                            onPlayAyah = { ayah -> onPlayAyah(ayah, currentReciter, true) },
                            onLongClickAyah = { ayah -> activeLongPressedAyah = ayah }
                        )
                    }
                }
            } else {
                // Authentic Open Book Mushaf with 3D Page-Turn Curl Effect
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { pageIndex ->
                    val pageAyahs = pages.getOrElse(pageIndex) { emptyList() }
                    val pageOffset = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationY = pageOffset * -28f
                                cameraDistance = 12f * density
                                val absOff = pageOffset.absoluteValue.coerceIn(0f, 1f)
                                scaleY = 1f - (absOff * 0.05f)
                                alpha = 1f - (absOff * 0.25f)
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                        ) {
                            MushafOpenBookPageFrame(
                                paperTheme = paperTheme,
                                surahName = currentSurahMeta.nameAr,
                                subtitle = "${currentSurahMeta.revelationTypeAr} • صفحة ${pageIndex + 1} من ${pages.size}",
                                showBismillah = pageIndex == 0 && selectedSurahNumber != 1 && selectedSurahNumber != 9,
                                fontFamily = fontFamily,
                                fontSizeSp = fontSizeSp,
                                pageAyahs = pageAyahs,
                                bookmarks = bookmarks,
                                playingAyahKey = playingAyahKey,
                                currentReciter = currentReciter,
                                onPlayAyah = { ayah -> onPlayAyah(ayah, currentReciter, true) },
                                onLongClickAyah = { ayah -> activeLongPressedAyah = ayah }
                            )
                        }
                    }
                }

                // Bottom Authentic Page Flip Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Royal3DButton(
                        text = "الصفحة السابقة",
                        goldPrimary = false,
                        enabled = pagerState.currentPage > 0,
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = CircleShape,
                        color = ObsidianBlack.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, RoyalGold)
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1}/${pages.size.coerceAtLeast(1)}",
                            color = BrightGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    Royal3DButton(
                        text = "الصفحة التالية",
                        goldPrimary = true,
                        enabled = pagerState.currentPage < pages.lastIndex,
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(pages.lastIndex)) }
                        },
                        modifier = Modifier.weight(1f)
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
            containerColor = ObsidianBlack,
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

                Text("تعليم الآية (خط أزرق أو لون مخصص):", color = MutedSandText, fontSize = 13.sp)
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
                            val targetPage = ((prevAyah.ayahNumber - 1) / 7).coerceIn(0, (pages.size - 1).coerceAtLeast(0))
                            scope.launch { pagerState.animateScrollToPage(targetPage) }
                            onPlayAyah(prevAyah, currentReciter, true)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Royal3DButton(
                    text = "حفظ الآية في خانة الحفظ",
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

    // Surah Index Sheet (All 114 Surahs)
    if (showSurahSheet) {
        var search by remember { mutableStateOf("") }
        val filtered = remember(search) {
            val q = search.trim()
            if (q.isEmpty()) IslamicStaticCatalog.surahs
            else IslamicStaticCatalog.surahs.filter { it.nameAr.contains(q) || it.number.toString() == q }
        }
        ModalBottomSheet(onDismissRequest = { showSurahSheet = false }, containerColor = ObsidianBlack) {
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
                            color = if (meta.number == selectedSurahNumber) RoyalGold.copy(alpha = 0.22f) else OnyxSurface,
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

    // Reciter Selection Sheet
    if (showReciterSheet) {
        ModalBottomSheet(onDismissRequest = { showReciterSheet = false }, containerColor = ObsidianBlack) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("اختر الشيخ القارئ", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(IslamicStaticCatalog.reciters) { r ->
                        val chosen = r.id == currentReciter.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (chosen) RoyalGold.copy(alpha = 0.22f) else OnyxSurface,
                            border = BorderStroke(1.dp, if (chosen) BrightGold else DeepBronzeGold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth().clickable {
                                onUpdateDisplayPrefs(null, null, r.id)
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

    // Font Style Sheet
    if (showTypographySheet) {
        ModalBottomSheet(onDismissRequest = { showTypographySheet = false }, containerColor = ObsidianBlack) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("اختر الخط العربي المريح للعين", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                QuranFontStyle.entries.forEach { st ->
                    val chosen = st == fontStyle
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (chosen) RoyalGold.copy(alpha = 0.22f) else OnyxSurface,
                        border = BorderStroke(1.dp, if (chosen) BrightGold else DeepBronzeGold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().clickable {
                            onUpdateDisplayPrefs(st, null, null)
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
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MushafOpenBookPageFrame(
    paperTheme: MushafPaperTheme,
    surahName: String,
    subtitle: String,
    showBismillah: Boolean,
    fontFamily: FontFamily,
    fontSizeSp: Int,
    pageAyahs: List<QuranAyah>,
    bookmarks: List<QuranBookmark>,
    playingAyahKey: String?,
    currentReciter: ReciterInfo,
    onPlayAyah: (QuranAyah) -> Unit,
    onLongClickAyah: (QuranAyah) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = paperTheme.pageBg.copy(alpha = 0.97f),
        border = BorderStroke(2.5.dp, paperTheme.borderAccent),
        shadowElevation = 14.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle gilded book-spine shadow and double inner border drawn on Canvas
            Canvas(modifier = Modifier.matchParentSize()) {
                val inset = 9.dp.toPx()
                drawRect(
                    color = paperTheme.borderAccent.copy(alpha = 0.45f),
                    topLeft = Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2),
                    style = Stroke(width = 1.dp.toPx())
                )
                // Book binding edge shadow along right side (RTL spine)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.14f)),
                        startX = size.width - 24.dp.toPx(),
                        endX = size.width
                    ),
                    topLeft = Offset(size.width - 24.dp.toPx(), 0f),
                    size = androidx.compose.ui.geometry.Size(24.dp.toPx(), size.height)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                // Ornate Gilded Surah Title Cartouche
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = paperTheme.bannerBg,
                    border = BorderStroke(1.4.dp, paperTheme.borderAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "سُورَةُ $surahName",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = AmiriFontFamily,
                                color = if (paperTheme == MushafPaperTheme.NIGHT_MUSHAF) BrightGold else Color(0xFF5A3F09),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(color = paperTheme.metaTextColor)
                        )
                    }
                }

                if (showBismillah) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                        fontFamily = fontFamily,
                        fontSize = (fontSizeSp + 2).sp,
                        color = if (paperTheme == MushafPaperTheme.NIGHT_MUSHAF) BrightGold else Color(0xFF6B4C0E),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "اضغط للتلاوة • اضغط مطولاً لتعليم الآية أو مشاهدتها في التفسير المرئي",
                    style = MaterialTheme.typography.labelSmall.copy(color = paperTheme.metaTextColor),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))

                pageAyahs.forEach { ayah ->
                    val bookmark = bookmarks.firstOrNull {
                        it.surahNumber.toInt() == ayah.surahNumber && it.ayahNumber.toInt() == ayah.ayahNumber
                    }
                    val hlColor = HighlightColor.fromRaw(bookmark?.highlightColor)
                    val isPlaying = playingAyahKey == "${ayah.surahNumber}:${ayah.ayahNumber}"
                    val lightPaper = paperTheme != MushafPaperTheme.NIGHT_MUSHAF

                    val highlightBg = when {
                        isPlaying -> RoyalGold.copy(alpha = 0.25f)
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
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(highlightBg)
                            .then(
                                if (borderAccent != Color.Transparent) {
                                    Modifier.border(1.3.dp, borderAccent, RoundedCornerShape(12.dp))
                                } else Modifier
                            )
                            .combinedClickable(
                                onClick = { onPlayAyah(ayah) },
                                onLongClick = { onLongClickAyah(ayah) }
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp)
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
            }
        }
    }
}
