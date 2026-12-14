package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.IslamicStaticCatalog
import com.example.data.PrayerTimeCalculator
import com.example.data.SoundEngine
import com.example.model.AdhanVoiceInfo
import com.example.model.AiDeliveryMode
import com.example.model.HighlightColor
import com.example.model.PrayerCalcMethod
import com.example.model.PrayerTimeEntry
import com.example.model.QuranBookmark
import com.example.model.SavedCategory
import com.example.model.SavedItem
import com.example.model.UserGender
import com.example.model.UserProfile
import com.example.notifications.AdhanAlertActivity
import com.example.notifications.AdhanPermissionsHelper
import com.example.notifications.AdhanPlaybackService
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.EmeraldDarkText
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.EmeraldVelvet
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MintCreamCard
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import com.example.viewmodel.AiTaskState
import java.util.Calendar
import java.util.TimeZone

@Composable
fun PrayersScreen(
    profile: UserProfile?,
    prayers: List<PrayerTimeEntry>,
    prayerBenefitState: AiTaskState<String>,
    isSpeaking: Boolean,
    soundEngine: SoundEngine,
    downloadedAdhanIds: Set<String> = emptySet(),
    downloadingAdhanId: String? = null,
    onSelectAdhanVoice: (String) -> Unit,
    onDownloadAdhan: (AdhanVoiceInfo) -> Unit = {},
    onDeleteOfflineAdhan: (String) -> Unit = {},
    onTriggerPrayerWakeAlert: (PrayerTimeEntry, String, String) -> Unit,
    onRequestSpokenBenefit: (String) -> Unit,
    onStopSpeech: () -> Unit,
    onSaveAdhkar: (String, String) -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var adhanReadiness by remember { mutableStateOf(AdhanPermissionsHelper.checkStatus(context)) }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        adhanReadiness = AdhanPermissionsHelper.checkStatus(context)
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                adhanReadiness = AdhanPermissionsHelper.checkStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val selectedVoice = remember(profile?.preferredAdhanVoiceId) {
        IslamicStaticCatalog.adhanVoices.firstOrNull { it.id == profile?.preferredAdhanVoiceId }
            ?: IslamicStaticCatalog.adhanVoices.first()
    }
    var previewingAdhanId by remember { mutableStateOf<String?>(null) }
    var chosenPrayerForBenefit by remember { mutableStateOf("الفجر") }
    var benefitMode by remember { mutableStateOf(AiDeliveryMode.READ) }
    var activeGuidanceTab by remember { mutableStateOf(0) } // 0: بعد الصلاة, 1: قبل الصلاة, 2: الأحكام والآداب
    val tzId = profile?.locationTimeZoneId?.takeIf { it.isNotBlank() } ?: "Africa/Cairo"
    val nextPrayer = remember(prayers) { prayers.firstOrNull { it.isNext } ?: prayers.firstOrNull() }
    val minsLeft = remember(prayers, tzId) {
        PrayerTimeCalculator.minutesUntilNextPrayer(
            prayers = prayers,
            calendar = Calendar.getInstance(TimeZone.getTimeZone(tzId))
        )
    }
    val hoursLeft = minsLeft / 60
    val remMins = minsLeft % 60
    val countdownLabel = if (hoursLeft > 0) "$hoursLeft ساعة و $remMins دقيقة" else "$remMins دقيقة"
    val city = profile?.locationCity ?: "القاهرة"
    val lat = profile?.latitude ?: 30.0444
    val lon = profile?.longitude ?: 31.2357
    val calcMethod = remember(profile?.prayerCalcMethod) { PrayerCalcMethod.fromRaw(profile?.prayerCalcMethod) }
    val dstOffsetLabel = remember(lat, lon, tzId) { PrayerTimeCalculator.effectiveUtcOffsetLabel(lat, lon, tzId) }
    val gender = remember(profile?.gender) { UserGender.fromRaw(profile?.gender) }

    DisposableEffect(Unit) {
        onDispose {
            soundEngine.stopAudioStream()
            onStopSpeech()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        EmeraldIslamicBackdrop(
            overlayImageRes = R.drawable.img_bg_prayer_mihrab,
            overlayAlpha = 0.34f,
            showSunbeams = true
        )

        Column(modifier = Modifier.fillMaxSize()) {
            DistinctSectionTopBar(
                title = "قسم الصلوات",
                subtitle = "مواقيت الصلاة والأذكار في $city",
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
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Tall Ornate Emerald Mihrab Countdown Arch Hero (matching f829f792.jpeg)
                if (nextPrayer != null) {
                    item {
                        MihrabCountdownArchHero(
                            nextPrayer = nextPrayer,
                            countdownLabel = countdownLabel,
                            city = city,
                            onTriggerWakeAlert = {
                                onTriggerPrayerWakeAlert(nextPrayer, selectedVoice.streamUrl, selectedVoice.id)
                            }
                        )
                    }
                }

                // 1b. Lockscreen & Background Adhan Readiness Card
                item {
                    val alertSample = nextPrayer ?: PrayerTimeEntry("fajr", "الفجر", "٠٤:٤٥ ص", 4, 45, true, "ركعتان سنة + ركعتان فرض")
                    RoyalCard(
                        borderColor = if (adhanReadiness.isFullyReady) EmeraldBright else BrightGold,
                        modifier = Modifier.testTag("prayers_adhan_readiness_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "جاهزية الأذان على شاشة القفل",
                                color = BrightGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (adhanReadiness.isFullyReady) EmeraldBright.copy(alpha = 0.2f) else RoyalGold.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, if (adhanReadiness.isFullyReady) EmeraldBright else BrightGold)
                            ) {
                                Text(
                                    text = if (adhanReadiness.isFullyReady) "مكتمل وجاهز ✓" else "يحتاج تفعيل",
                                    color = if (adhanReadiness.isFullyReady) EmeraldBright else BrightGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        val permRows = listOf(
                            Triple("الإشعارات (أندرويد ١٣+)", adhanReadiness.notificationsGranted) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    AdhanPermissionsHelper.safeLaunchIntent(context, AdhanPermissionsHelper.buildAppNotificationSettingsIntent(context))
                                }
                                Unit
                            },
                            Triple("المنبّهات الدقيقة", adhanReadiness.exactAlarmsAllowed) {
                                AdhanPermissionsHelper.safeLaunchIntent(context, AdhanPermissionsHelper.buildExactAlarmSettingsIntent(context))
                                Unit
                            },
                            Triple("العرض فوق شاشة القفل (١٤+)", adhanReadiness.fullScreenLockscreenAllowed) {
                                AdhanPermissionsHelper.safeLaunchIntent(context, AdhanPermissionsHelper.buildFullScreenIntentSettingsIntent(context))
                                Unit
                            },
                            Triple("استثناء توفير البطارية", adhanReadiness.batteryUnrestricted) {
                                AdhanPermissionsHelper.safeLaunchIntent(context, AdhanPermissionsHelper.buildBatteryOptimizationSettingsIntent())
                                Unit
                            }
                        )
                        permRows.forEach { (label, granted, fixAction) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (granted) "✓ $label" else "• $label",
                                    color = if (granted) EmeraldBright else SoftChampagne,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!granted) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = RoyalGold,
                                        modifier = Modifier.clickable(onClick = fixAction)
                                    ) {
                                        Text(
                                            text = "تفعيل",
                                            color = EmeraldDeep,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Royal3DButton(
                            text = "تجربة شاشة الأذان على شاشة القفل",
                            icon = Icons.Filled.NotificationsActive,
                            goldPrimary = false,
                            testTag = "test_lockscreen_adhan_button",
                            onClick = {
                                AdhanPlaybackService.startAdhanForeground(
                                    context = context,
                                    prayerId = alertSample.id,
                                    prayerName = alertSample.nameAr,
                                    prayerTime = alertSample.timeFormatted,
                                    cityName = city,
                                    voiceId = selectedVoice.id
                                )
                                context.startActivity(
                                    AdhanAlertActivity.createLaunchIntent(
                                        context = context,
                                        prayerId = alertSample.id,
                                        prayerName = alertSample.nameAr,
                                        prayerTime = alertSample.timeFormatted,
                                        cityName = city
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 2. Single Horizontal Row of 5 Portrait Mini-Mosque Cards (الفجر..العشاء)
                item {
                    val fivePrayers = remember(prayers) { prayers.take(5) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        fivePrayers.forEach { prayer ->
                            PortraitMiniPrayerCard(
                                prayer = prayer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 3. Calligraphic "اللَّهُ أَكْبَرُ" Golden Divider
                item {
                    AllahAkbarCalligraphyDivider()
                }

                // 4. Visual Prayer Preparation Illustration (Tap to zoom)
                item {
                    ZoomableIllustrationCard(
                        drawableRes = R.drawable.img_illust_prayer_steps_1797073694429,
                        title = "الطهارة واستقبال المحراب بسكينة",
                        caption = "إسباغ الوضوء والاستعداد للصلاة بطمأنينة وخشوع في وقتها يغفر الذنوب ويشرح الصدر.",
                        accentColor = BrightGold
                    )
                }

                // 5. Detailed Five-Prayer Schedule Board
                item {
                    RoyalCard(borderColor = BrightGold) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Mosque, contentDescription = null, tint = BrightGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "تفصيل مواقيت اليوم والسنن الراتبة",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrightGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        prayers.forEach { p ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (p.isNext) RoyalGold.copy(alpha = 0.24f) else EmeraldSurface,
                                border = BorderStroke(1.dp, if (p.isNext) BrightGold else DeepBronzeGold.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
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
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldCardElevated,
                            border = BorderStroke(0.8.dp, RoyalGold.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "طريقة الحساب: ${calcMethod.labelAr} • التوقيت: $dstOffsetLabel",
                                    color = BrightGold,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = calcMethod.disclaimerAr,
                                    color = SoftChampagne,
                                    fontSize = 11.sp,
                                    lineHeight = 17.sp
                                )
                                Text(
                                    text = if (profile?.notifyPrayer != false) "التنبيه المحلي للصلوات مفعّل — يمكنك تخصيص طريقة الحساب وتعديل الدقائق من الإعدادات." else "التنبيه المحلي للصلوات متوقف — يمكنك تفعيله من الإعدادات.",
                                    color = EmeraldBright,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                // 6. Adhan / Takbir Voice Selector + Preview + Real Offline Downloads
                item {
                    RoyalCard {
                        Text(
                            text = "أصوات المؤذنين والتكبير (معاينة وتحميل للأوفلاين)",
                            style = MaterialTheme.typography.titleMedium,
                            color = BrightGold,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "يمكنك الاستماع لنموذج كل صوت أو تحميله محلياً ليعمل في تنبيه الصلاة بدون إنترنت.",
                            color = MutedSandText,
                            fontSize = 11.5.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        IslamicStaticCatalog.adhanVoices.forEach { v ->
                            val chosen = v.id == selectedVoice.id
                            val isDownloaded = downloadedAdhanIds.contains(v.id)
                            val isDownloadingThis = downloadingAdhanId == v.id
                            val isPreviewingThis = previewingAdhanId == v.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (chosen) RoyalGold.copy(alpha = 0.24f) else EmeraldSurface,
                                border = BorderStroke(1.dp, if (chosen) BrightGold else DeepBronzeGold.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable { onSelectAdhanVoice(v.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(v.nameAr, color = if (chosen) BrightGold else IvoryText, fontWeight = FontWeight.Bold)
                                        Text(v.styleAr, color = MutedSandText, fontSize = 12.sp)
                                        if (v.attributionAr.isNotBlank()) {
                                            Text(v.attributionAr, color = SoftChampagne.copy(alpha = 0.85f), fontSize = 11.sp)
                                        }
                                        if (isDownloaded) {
                                            Text("محمّل للعمل بدون إنترنت ✓", color = EmeraldBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                if (isPreviewingThis) {
                                                    soundEngine.stopAudioStream()
                                                    previewingAdhanId = null
                                                } else {
                                                    previewingAdhanId = v.id
                                                    soundEngine.playAdhanVoice(
                                                        voiceId = v.id,
                                                        streamUrl = v.streamUrl,
                                                        onComplete = { if (previewingAdhanId == v.id) previewingAdhanId = null },
                                                        onErrorFallback = {
                                                            if (previewingAdhanId == v.id) previewingAdhanId = null
                                                            soundEngine.speakArabic("الله أكبر الله أكبر، ${v.nameAr}")
                                                        }
                                                    )
                                                }
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isPreviewingThis) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                                contentDescription = "معاينة صوت ${v.nameAr}",
                                                tint = BrightGold
                                            )
                                        }
                                        if (isDownloadingThis) {
                                            CircularProgressIndicator(color = BrightGold, modifier = Modifier.size(22.dp))
                                        } else if (isDownloaded) {
                                            IconButton(
                                                onClick = { onDeleteOfflineAdhan(v.id) },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(Icons.Filled.CloudDone, contentDescription = "محمّل للأوفلاين — اضغط للحذف", tint = EmeraldBright)
                                            }
                                        } else {
                                            IconButton(
                                                onClick = { onDownloadAdhan(v) },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(Icons.Filled.CloudDownload, contentDescription = "تحميل للأوفلاين", tint = RoyalGold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Spoken Prayer & Per-Rakaat Benefits
                item {
                    RoyalCard(borderColor = BrightGold) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = BrightGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "فائدة الصلاة وفائدة كل ركعة بالتحدث",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrightGold,
                                fontWeight = FontWeight.Bold
                            )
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
                                        selectedLabelColor = EmeraldDarkText,
                                        containerColor = EmeraldSurface,
                                        labelColor = IvoryText
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        AiDeliveryModeSelector(
                            selectedMode = benefitMode,
                            onSelectMode = { benefitMode = it }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Royal3DButton(
                                text = "عرض فائدة الصلاة",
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
                                AiAdaptiveResponseView(
                                    responseKey = "prayer_benefit_${chosenPrayerForBenefit}_${prayerBenefitState.data.hashCode()}",
                                    fullText = prayerBenefitState.data,
                                    mode = benefitMode,
                                    soundEngine = soundEngine,
                                    gender = gender
                                )
                            }
                            AiTaskState.Idle -> {}
                        }
                    }
                }

                // 8. Before Prayer / After Prayer Adhkar / Rulings & Etiquette
                item {
                    RoyalCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("أذكار بعد الصلاة", "قبل الصلاة", "أحكام وآداب").forEachIndexed { idx, label ->
                                FilterChip(
                                    selected = activeGuidanceTab == idx,
                                    onClick = { activeGuidanceTab = idx },
                                    label = { Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalGold,
                                        selectedLabelColor = EmeraldDarkText,
                                        containerColor = EmeraldSurface,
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
                                        color = EmeraldCardElevated,
                                        border = BorderStroke(0.9.dp, RoyalGold.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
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

                item { FixedDuaFooterCard() }
                item { Spacer(modifier = Modifier.height(8.dp)) }
            }

            EmeraldSectionBottomBar(
                onHome = {
                    onStopSpeech()
                    onBack()
                },
                onSettings = onOpenSettings
            )
        }
    }
}

@Composable
private fun MihrabCountdownArchHero(
    nextPrayer: PrayerTimeEntry,
    countdownLabel: String,
    city: String,
    onTriggerWakeAlert: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = EmeraldVelvet.copy(alpha = 0.94f),
        border = BorderStroke(1.6.dp, BrightGold),
        shadowElevation = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Double gold arch + corner filigree
            Canvas(modifier = Modifier.matchParentSize()) {
                val inset = 5.dp.toPx()
                drawRoundRect(
                    color = RoyalGold.copy(alpha = 0.4f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
                val w = size.width
                val h = size.height
                val archPath = Path().apply {
                    moveTo(22.dp.toPx(), h - 10.dp.toPx())
                    lineTo(22.dp.toPx(), h * 0.36f)
                    quadraticTo(w * 0.25f, 8.dp.toPx(), w * 0.5f, 8.dp.toPx())
                    quadraticTo(w * 0.75f, 8.dp.toPx(), w - 22.dp.toPx(), h * 0.36f)
                    lineTo(w - 22.dp.toPx(), h - 10.dp.toPx())
                }
                drawPath(
                    path = archPath,
                    brush = Brush.verticalGradient(listOf(BrightGold.copy(alpha = 0.6f), DeepBronzeGold.copy(alpha = 0.2f))),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = EmeraldCardElevated,
                    border = BorderStroke(1.2.dp, BrightGold),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Mosque, contentDescription = null, tint = BrightGold, modifier = Modifier.size(26.dp))
                    }
                }

                Text(
                    text = "الصلاة القادمة في $city",
                    color = SoftChampagne,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "صلاة ${nextPrayer.nameAr}",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = AmiriFontFamily,
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 32.sp
                    ),
                    textAlign = TextAlign.Center
                )

                Text(
                    text = nextPrayer.timeFormatted,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = IvoryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp
                    )
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = EmeraldAccent,
                    border = BorderStroke(1.2.dp, BrightGold)
                ) {
                    Text(
                        text = "متبقي $countdownLabel",
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                    )
                }

                Text(
                    text = nextPrayer.rakaatInfo,
                    color = SoftChampagne,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )

                Royal3DButton(
                    text = "تجربة نداء الصلاة والتنبيه: «قوم صلي»",
                    icon = Icons.Filled.NotificationsActive,
                    goldPrimary = true,
                    testTag = "test_prayer_wake_alert",
                    onClick = onTriggerWakeAlert,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun PortraitMiniPrayerCard(
    prayer: PrayerTimeEntry,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (prayer.isNext) EmeraldCardElevated else EmeraldDeep.copy(alpha = 0.92f),
        border = BorderStroke(
            width = if (prayer.isNext) 1.6.dp else 1.dp,
            color = if (prayer.isNext) BrightGold else RoyalGold.copy(alpha = 0.65f)
        ),
        shadowElevation = if (prayer.isNext) 8.dp else 4.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Mosque,
                contentDescription = prayer.nameAr,
                tint = if (prayer.isNext) BrightGold else RoyalGold,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = prayer.nameAr,
                color = if (prayer.isNext) BrightGold else IvoryText,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = prayer.timeFormatted,
                color = if (prayer.isNext) SoftChampagne else MutedSandText,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AllahAkbarCalligraphyDivider() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.5.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, RoyalGold)))
        )
        Text(
            text = "  اللَّهُ أَكْبَرُ  ",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = AmiriFontFamily,
                color = BrightGold,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp
            ),
            textAlign = TextAlign.Center
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.5.dp)
                .background(Brush.horizontalGradient(listOf(RoyalGold, Color.Transparent)))
        )
    }
}

@Composable
fun SavedVaultSettingsPanel(
    savedItems: List<SavedItem>,
    bookmarks: List<QuranBookmark>,
    onDeleteSavedItem: (String) -> Unit,
    onDeleteBookmark: (Int, Int) -> Unit,
    onOpenSurahAyah: (Int) -> Unit,
    onSpeakText: (String) -> Unit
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

    RoyalCard(borderColor = BrightGold) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Bookmark, contentDescription = null, tint = BrightGold)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "المحفوظات وعلامات المصحف",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrightGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "إدارة كل الآيات المعلّمة والأدعية والأحاديث والنتائج المحفوظة",
                        color = MutedSandText,
                        fontSize = 11.5.sp
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = EmeraldCardElevated,
                border = BorderStroke(1.dp, RoyalGold)
            ) {
                Text(
                    text = "${savedItems.size + bookmarks.size}",
                    color = BrightGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("ابحث في محفوظاتك أو علامات الآيات...", color = MutedSandText) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = RoyalGold) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_vault_search"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BrightGold,
                unfocusedBorderColor = DeepBronzeGold,
                focusedTextColor = IvoryText,
                unfocusedTextColor = IvoryText
            )
        )

        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = !showBookmarksTab && selectedFilter == null,
                    onClick = { showBookmarksTab = false; selectedFilter = null },
                    label = { Text("كل المحفوظات (${savedItems.size})", fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalGold,
                        selectedLabelColor = EmeraldDarkText,
                        containerColor = EmeraldSurface,
                        labelColor = IvoryText
                    )
                )
            }
            item {
                FilterChip(
                    selected = showBookmarksTab,
                    onClick = { showBookmarksTab = true },
                    label = { Text("علامات المصحف (${bookmarks.size})", fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalGold,
                        selectedLabelColor = EmeraldDarkText,
                        containerColor = EmeraldSurface,
                        labelColor = IvoryText
                    )
                )
            }
            items(SavedCategory.entries) { cat ->
                FilterChip(
                    selected = !showBookmarksTab && selectedFilter == cat,
                    onClick = { showBookmarksTab = false; selectedFilter = cat },
                    label = { Text(cat.labelAr, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalGold,
                        selectedLabelColor = EmeraldDarkText,
                        containerColor = EmeraldSurface,
                        labelColor = IvoryText
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        if (showBookmarksTab) {
            if (filteredBookmarks.isEmpty()) {
                Text(
                    text = "لا توجد علامات مصحف مطابقة. اضغط مطولاً على أي آية في القرآن الكريم لتعليمها وحفظها هنا.",
                    color = MutedSandText,
                    fontSize = 12.5.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    filteredBookmarks.forEach { bm ->
                        val hl = HighlightColor.fromRaw(bm.highlightColor)
                        OrnateParchmentCard(backgroundColor = MintCreamCard) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "سورة ${bm.surahName} — الآية ${bm.ayahNumber} (${hl.labelAr})",
                                    color = EmeraldAccent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onDeleteBookmark(bm.surahNumber.toInt(), bm.ayahNumber.toInt()) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "حذف العلامة", tint = ErrorCrimson)
                                }
                            }
                            Text(bm.ayahText, fontFamily = AmiriFontFamily, fontSize = 18.sp, color = EmeraldDarkText)
                            Spacer(modifier = Modifier.height(8.dp))
                            Royal3DButton(
                                text = "الفتح في المصحف",
                                goldPrimary = true,
                                onClick = { onOpenSurahAyah(bm.surahNumber.toInt()) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        } else {
            if (filteredItems.isEmpty()) {
                Text(
                    text = "لا توجد عناصر محفوظة في هذا التصنيف حالياً. احفظ أي آية أو حديث أو دعاء أو نتيجة وسيتاح تعديلها وحذفها من هنا.",
                    color = MutedSandText,
                    fontSize = 12.5.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    filteredItems.forEach { item ->
                        val cat = SavedCategory.fromRaw(item.category)
                        OrnateParchmentCard(backgroundColor = MintCreamCard) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = EmeraldVelvet,
                                    border = BorderStroke(1.dp, RoyalGold)
                                ) {
                                    Text(
                                        text = cat.labelAr,
                                        color = BrightGold,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Row {
                                    IconButton(onClick = { onSpeakText("${item.title}. ${item.content}") }) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "استماع", tint = EmeraldAccent)
                                    }
                                    IconButton(onClick = { onDeleteSavedItem(item.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = ErrorCrimson)
                                    }
                                }
                            }
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldDarkText,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(item.content, color = EmeraldDarkText.copy(alpha = 0.88f), lineHeight = 22.sp)
                            if (item.reference.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("المصدر: ${item.reference}", color = DeepBronzeGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
