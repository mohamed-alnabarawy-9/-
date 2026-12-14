package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.location.Geocoder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsVoice
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.auth.GooglePlayHelper
import com.example.auth.GoogleUserSession
import com.example.data.GitHubReleaseUpdate
import com.example.data.GitHubUpdateManager
import com.example.data.IslamicStaticCatalog
import com.example.data.PrayerTimeCalculator
import com.example.data.SoundEngine
import com.example.data.UpdateCheckResult
import com.example.data.VoiceAvailabilityReport
import com.example.model.CityLocation
import com.example.model.PrayerCalcMethod
import com.example.model.QuranBookmark
import com.example.model.QuranFontStyle
import com.example.model.SavedItem
import com.example.model.UserGender
import com.example.model.UserProfile
import com.example.model.VoiceGenderMode
import com.example.notifications.AdhanPermissionsHelper
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OnyxSurface
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@SuppressLint("MissingPermission")
@Composable
fun SettingsScreen(
    profile: UserProfile?,
    savedItems: List<SavedItem>,
    bookmarks: List<QuranBookmark>,
    soundEngine: SoundEngine? = null,
    googleSession: GoogleUserSession? = null,
    isAuthBusy: Boolean = false,
    authNotice: String? = null,
    onSignInGoogle: () -> Unit = {},
    onSwitchGoogleAccount: () -> Unit = {},
    onSignOutGoogle: () -> Unit = {},
    onDismissAuthNotice: () -> Unit = {},
    onDeleteSavedItem: (String) -> Unit,
    onDeleteBookmark: (Int, Int) -> Unit,
    onOpenSurahAyah: (Int) -> Unit,
    onSpeakText: (String) -> Unit,
    onPromptGitHubUpdate: (GitHubReleaseUpdate) -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var adhanStatus by remember { mutableStateOf(AdhanPermissionsHelper.checkStatus(context)) }
    var playStatus by remember { mutableStateOf(GooglePlayHelper.playServicesStatusSummaryAr(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                adhanStatus = AdhanPermissionsHelper.checkStatus(context)
                playStatus = GooglePlayHelper.playServicesStatusSummaryAr(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var displayName by remember(profile) { mutableStateOf(profile?.displayName ?: "") }
    var gender by remember(profile) { mutableStateOf(UserGender.fromRaw(profile?.gender)) }
    var selectedCity by remember(profile) {
        mutableStateOf(
            CityLocation(
                cityAr = profile?.locationCity ?: "القاهرة",
                countryAr = profile?.locationCountry ?: "جمهورية مصر العربية",
                lat = profile?.latitude ?: 30.0444,
                lon = profile?.longitude ?: 31.2357,
                timezoneOffsetHours = 2.0,
                governorateAr = profile?.locationCity ?: "القاهرة",
                timeZoneId = profile?.locationTimeZoneId?.ifBlank { "Africa/Cairo" } ?: "Africa/Cairo"
            )
        )
    }
    var citySearch by remember { mutableStateOf("") }
    var selectedGovFilter by remember { mutableStateOf<String>("الكل") }
    var calcMethod by remember(profile) { mutableStateOf(PrayerCalcMethod.fromRaw(profile?.prayerCalcMethod)) }
    var prayerOffsets by remember(profile) { mutableStateOf(PrayerTimeCalculator.parseOffsetsCsv(profile?.prayerOffsetsCsv)) }

    var notifyPrayer by remember(profile) { mutableStateOf(profile?.notifyPrayer ?: true) }
    var notifyDailyInfo by remember(profile) { mutableStateOf(profile?.notifyDailyInfo ?: true) }
    var notifyDhikr by remember(profile) { mutableStateOf(profile?.notifyDhikr ?: true) }
    var reciterId by remember(profile) { mutableStateOf(profile?.preferredReciterId ?: "minshawi") }
    var adhanId by remember(profile) { mutableStateOf(profile?.preferredAdhanVoiceId ?: "makkah") }
    var fontStyle by remember(profile) { mutableStateOf(QuranFontStyle.fromRaw(profile?.quranFontStyle)) }
    var fontSizeSp by remember(profile) { mutableIntStateOf((profile?.quranFontSizeSp ?: 22L).toInt()) }
    var gpsMsg by remember { mutableStateOf<String?>(null) }

    // GitHub Direct Update preferences
    var repoSlug by remember { mutableStateOf(GitHubUpdateManager.getRepoSlug(context)) }
    var autoCheckGitHub by remember { mutableStateOf(GitHubUpdateManager.isAutoCheckEnabled(context)) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateStatusMsg by remember { mutableStateOf<String?>(null) }
    var updateStatusError by remember { mutableStateOf(false) }

    val govFilters = remember {
        val egyptGovs = IslamicStaticCatalog.cities
            .filter { it.countryAr == "جمهورية مصر العربية" && it.governorateAr.isNotBlank() }
            .map { it.governorateAr }
            .distinct()
        listOf("الكل", "مدن عربية وعالمية") + egyptGovs
    }

    val filteredCities = remember(citySearch, selectedGovFilter) {
        val q = citySearch.trim()
        val byGov = when (selectedGovFilter) {
            "الكل" -> IslamicStaticCatalog.cities
            "مدن عربية وعالمية" -> IslamicStaticCatalog.cities.filter { it.countryAr != "جمهورية مصر العربية" }
            else -> IslamicStaticCatalog.cities.filter { it.governorateAr == selectedGovFilter }
        }
        if (q.isEmpty()) byGov
        else byGov.filter {
            it.cityAr.contains(q) || it.countryAr.contains(q) || it.governorateAr.contains(q)
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        adhanStatus = AdhanPermissionsHelper.checkStatus(context)
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            LocationServices.getFusedLocationProviderClient(context).lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    var geocodedCity: String? = null
                    var geocodedCountry: String? = null
                    try {
                        @Suppress("DEPRECATION")
                        val addr = Geocoder(context, Locale("ar")).getFromLocation(loc.latitude, loc.longitude, 1)
                        if (!addr.isNullOrEmpty()) {
                            geocodedCity = addr[0].locality ?: addr[0].adminArea
                            geocodedCountry = addr[0].countryName
                        }
                    } catch (_: Exception) {
                    }
                    val resolved = PrayerTimeCalculator.resolveCityFromCoordinates(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        geocodedCity = geocodedCity,
                        geocodedCountry = geocodedCountry
                    )
                    selectedCity = resolved
                    gpsMsg = "تم تحديث الإحداثيات: ${resolved.cityAr}"
                } else {
                    gpsMsg = "تعذّر جلب الموقع، اختر من القائمة."
                }
            }.addOnFailureListener {
                gpsMsg = "تعذّر تحديد الموقع تلقائياً، يمكنك اختيار مدينتك من القائمة."
            }
        } else {
            gpsMsg = "تم رفض إذن الموقع؛ يمكنك البحث عن مدينتك واختيارها يدوياً."
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        EmeraldIslamicBackdrop()

        Column(modifier = Modifier.fillMaxSize()) {
            DistinctSectionTopBar(
                title = "إعدادات النبراوي",
                subtitle = "الهوية والقراءة والمحفوظات والتحديثات",
                accentColor = BrightGold,
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Signature Header Card
                RoyalCard(borderColor = BrightGold) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = BrightGold, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "إعدادات النبراوي الشاملة",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = AmiriFontFamily,
                                    color = BrightGold
                                )
                            )
                            Text(
                                text = "تخصيص كامل للهوية، حساب جوجل الاختياري، المحافظات والمواقيت، والقراء والمحفوظات",
                                style = MaterialTheme.typography.bodyMedium.copy(color = SoftChampagne, fontSize = 12.sp)
                            )
                        }
                    }
                }

                // Optional Non-Blocking Google Account Management Card
                RoyalCard(borderColor = RoyalGold) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AccountCircle, contentDescription = null, tint = BrightGold, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("حساب جوجل (اختياري بالكامل)", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                            Text(
                                text = "لا يؤثر عدم تسجيل الدخول على أي ميزة من القرآن أو الأذكار أو المواقيت أو الدروس.",
                                color = MutedSandText,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (googleSession != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldCardElevated,
                            border = BorderStroke(1.dp, EmeraldBright),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(googleSession.displayName, color = BrightGold, fontWeight = FontWeight.Bold)
                                Text(googleSession.email, color = SoftChampagne, fontSize = 12.5.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Royal3DButton(
                                text = "تبديل الحساب",
                                icon = Icons.Filled.SwapHoriz,
                                goldPrimary = false,
                                enabled = !isAuthBusy,
                                testTag = "settings_switch_google_button",
                                onClick = onSwitchGoogleAccount,
                                modifier = Modifier.weight(1f)
                            )
                            Royal3DButton(
                                text = "تسجيل الخروج",
                                icon = Icons.AutoMirrored.Filled.Logout,
                                goldPrimary = false,
                                enabled = !isAuthBusy,
                                testTag = "settings_signout_google_button",
                                onClick = onSignOutGoogle,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Royal3DButton(
                            text = if (isAuthBusy) "جارٍ التحقق من حساب جوجل..." else "تسجيل الدخول بجوجل (اختياري)",
                            icon = Icons.Filled.AccountCircle,
                            goldPrimary = true,
                            enabled = !isAuthBusy,
                            testTag = "settings_signin_google_button",
                            onClick = onSignInGoogle,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (authNotice != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = OnyxSurface,
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth().clickable { onDismissAuthNotice() }
                        ) {
                            Text(
                                text = "$authNotice (اضغط للإغلاق)",
                                color = SoftChampagne,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                // Saved Items & Quran Bookmarks Management (moved into Settings!)
                SavedVaultSettingsPanel(
                    savedItems = savedItems,
                    bookmarks = bookmarks,
                    onDeleteSavedItem = onDeleteSavedItem,
                    onDeleteBookmark = onDeleteBookmark,
                    onOpenSurahAyah = onOpenSurahAyah,
                    onSpeakText = onSpeakText
                )

                // Identity & Addressing Mode (strictly grammatical addressing, independent of TTS Voice)
                RoyalCard {
                    Text("البيانات الشخصية وصيغة المخاطبة", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                    Text(
                        text = "يُستخدم هذا الخيار لصيغة الخطاب في التوجيه والشرح فقط (أخي / أختي)، ويمكنك تحديد صوت القارئ الآلي بشكل منفصل بالأسفل.",
                        color = MutedSandText,
                        fontSize = 11.5.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("الاسم") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalGold,
                            unfocusedBorderColor = DeepBronzeGold,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText,
                            focusedLabelColor = BrightGold,
                            unfocusedLabelColor = MutedSandText
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        UserGender.entries.forEach { g ->
                            FilterChip(
                                selected = gender == g,
                                onClick = { gender = g },
                                label = { Text(g.labelAr, fontWeight = FontWeight.Bold) },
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
                }

                // Explicit Independent TTS Voice Gender & Audio Controls
                if (soundEngine != null) {
                    val voiceMode by soundEngine.voiceGenderMode.collectAsStateWithLifecycle()
                    val voiceReport by soundEngine.voiceAvailability.collectAsStateWithLifecycle()
                    val speechRate by soundEngine.speechRate.collectAsStateWithLifecycle()
                    val arabicVoices by soundEngine.availableArabicVoices.collectAsStateWithLifecycle()
                    val selectedVoiceName by soundEngine.selectedVoiceName.collectAsStateWithLifecycle()
                    var ttsLaunchMsg by remember { mutableStateOf<String?>(null) }

                    RoyalCard(borderColor = RoyalGold) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = BrightGold, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("صوت القارئ الآلي والاستماع", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                                Text(
                                    text = "اختيار صريح ومستقل لصوت القراءة والشرح في وضع «استماع»",
                                    color = MutedSandText,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            VoiceGenderMode.entries.forEach { mode ->
                                val selected = voiceMode == mode
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) RoyalGold.copy(alpha = 0.24f) else OnyxSurface,
                                    border = BorderStroke(if (selected) 1.6.dp else 1.dp, if (selected) BrightGold else DeepBronzeGold),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { soundEngine.setVoiceGenderMode(mode) }
                                        .testTag("settings_voice_mode_${mode.name.lowercase()}")
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = mode.labelAr,
                                            color = if (selected) BrightGold else IvoryText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = mode.descriptionAr,
                                            color = MutedSandText,
                                            fontSize = 11.sp,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        // Honest Device Voice Capability Notice
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (voiceReport.activeVoiceMatchesRequestedGender) EmeraldCardElevated else OnyxSurface,
                            border = BorderStroke(
                                1.dp,
                                if (voiceReport.activeVoiceMatchesRequestedGender) EmeraldBright else DeepBronzeGold
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = voiceReport.honestStatusAr,
                                    color = SoftChampagne,
                                    fontSize = 12.sp,
                                    lineHeight = 19.sp
                                )
                                if (voiceReport.totalArabicVoices > 0) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "الأصوات العربية على الجهاز: ${voiceReport.totalArabicVoices} (رجولية محددة: ${voiceReport.maleVoiceNames.size} • نسائية محددة: ${voiceReport.femaleVoiceNames.size})",
                                        color = MutedSandText,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "سرعة القراءة الصوتية: ${String.format(Locale.US, "%.2fx", speechRate)}",
                            color = BrightGold,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Slider(
                            value = speechRate,
                            onValueChange = { soundEngine.setSpeechRate(it) },
                            valueRange = 0.70f..1.35f,
                            colors = SliderDefaults.colors(
                                thumbColor = BrightGold,
                                activeTrackColor = RoyalGold,
                                inactiveTrackColor = OnyxSurface
                            ),
                            modifier = Modifier.testTag("settings_tts_speed_slider")
                        )

                        if (arabicVoices.size > 1) {
                            Text("الأصوات العربية المثبتة على جهازك:", color = SoftChampagne, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selectedVoiceName == null) RoyalGold.copy(alpha = 0.24f) else OnyxSurface,
                                    border = BorderStroke(1.dp, if (selectedVoiceName == null) BrightGold else DeepBronzeGold),
                                    modifier = Modifier.clickable { soundEngine.selectArabicVoice(null) }
                                ) {
                                    Text(
                                        text = "تلقائي حسب النوع المختار",
                                        color = if (selectedVoiceName == null) BrightGold else IvoryText,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                arabicVoices.take(6).forEachIndexed { idx, vName ->
                                    val chosen = selectedVoiceName == vName
                                    val genderTag = SoundEngine.classifyVoiceNameGender(vName)?.labelAr ?: "عام"
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (chosen) RoyalGold.copy(alpha = 0.24f) else OnyxSurface,
                                        border = BorderStroke(1.dp, if (chosen) BrightGold else DeepBronzeGold),
                                        modifier = Modifier.clickable { soundEngine.selectArabicVoice(vName) }
                                    ) {
                                        Text(
                                            text = "صوت ${idx + 1} ($genderTag)",
                                            color = if (chosen) BrightGold else IvoryText,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Royal3DButton(
                                text = "تجربة الصوت الآن",
                                icon = Icons.Filled.VolumeUp,
                                goldPrimary = true,
                                testTag = "settings_test_tts_button",
                                onClick = {
                                    soundEngine.speakArabic(
                                        "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ، أَهْلاً بِكَ فِي رَفِيقِ الدِّينِ الإِسْلَامِيِّ، هٰذِهِ تَجْرِبَةٌ لِنَبْرَةِ الصَّوْتِ الْمُخْتَارَةِ."
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                            Royal3DButton(
                                text = "أصوات الجهاز",
                                icon = Icons.Filled.SettingsVoice,
                                goldPrimary = false,
                                testTag = "settings_system_tts_button",
                                onClick = {
                                    try {
                                        context.startActivity(soundEngine.buildInstallTtsDataIntent())
                                    } catch (_: Exception) {
                                        try {
                                            context.startActivity(soundEngine.buildSystemTtsSettingsIntent())
                                        } catch (_: Exception) {
                                            ttsLaunchMsg = "يمكنك تنزيل الأصوات العربية من: إعدادات الهاتف ← إمكانية الوصول ← تحويل النص إلى كلام."
                                        }
                                    }
                                },
                                modifier = Modifier.weight(0.95f)
                            )
                        }
                        if (ttsLaunchMsg != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(ttsLaunchMsg!!, color = MutedSandText, fontSize = 11.5.sp)
                        }
                    }
                }

                // Geographic Location (27 Egyptian Governorates + DST + Calculation Method + ±30m Offsets)
                RoyalCard {
                    Text("الموقع الجغرافي وحساب مواقيت الصلاة", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                    Spacer(modifier = Modifier.height(4.dp))
                    val effectiveTz = selectedCity.timeZoneId.ifBlank { profile?.locationTimeZoneId ?: "Africa/Cairo" }
                    val utcLabel = remember(selectedCity, effectiveTz) {
                        PrayerTimeCalculator.effectiveUtcOffsetLabel(selectedCity.lat, selectedCity.lon, effectiveTz)
                    }
                    Text(
                        text = "الحالي: ${selectedCity.cityAr} (${selectedCity.governorateAr.ifBlank { selectedCity.countryAr }}) • $utcLabel",
                        color = SoftChampagne,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Royal3DButton(
                        text = "تحديث عبر GPS",
                        icon = Icons.Filled.GpsFixed,
                        goldPrimary = false,
                        onClick = { locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (gpsMsg != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(gpsMsg.orEmpty(), color = BrightGold, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = citySearch,
                        onValueChange = { citySearch = it },
                        label = { Text("ابحث عن محافظة أو مركز أو مدينة...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = RoyalGold) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_city_search"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalGold,
                            unfocusedBorderColor = DeepBronzeGold,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText,
                            focusedLabelColor = BrightGold,
                            unfocusedLabelColor = MutedSandText
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(govFilters) { gov ->
                            val chosenGov = selectedGovFilter == gov
                            FilterChip(
                                selected = chosenGov,
                                onClick = { selectedGovFilter = gov },
                                label = { Text(gov, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGold,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = OnyxSurface,
                                    labelColor = IvoryText
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredCities) { c ->
                            val chosen = c.cityAr == selectedCity.cityAr
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (chosen) RoyalGold.copy(alpha = 0.22f) else OnyxSurface,
                                border = BorderStroke(1.dp, if (chosen) BrightGold else DeepBronzeGold.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth().clickable { selectedCity = c }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val sub = if (c.governorateAr.isNotBlank() && c.governorateAr != c.cityAr) " (${c.governorateAr})" else ""
                                    Text("${c.cityAr}$sub — ${c.countryAr}", color = if (chosen) BrightGold else IvoryText, modifier = Modifier.weight(1f))
                                    if (chosen) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = BrightGold, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("طريقة الحساب الفلكي:", color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PrayerCalcMethod.entries.forEach { method ->
                            val active = calcMethod == method
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) RoyalGold.copy(alpha = 0.22f) else OnyxSurface,
                                border = BorderStroke(1.dp, if (active) BrightGold else DeepBronzeGold.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth().clickable { calcMethod = method }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(method.labelAr, color = if (active) BrightGold else IvoryText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(method.disclaimerAr, color = MutedSandText, fontSize = 11.sp, lineHeight = 16.sp)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("تعديل يدوي لدقائق كل صلاة (±30 دقيقة):", color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    val prayerLabels = listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء")
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        prayerLabels.forEachIndexed { idx, pLabel ->
                            val off = prayerOffsets.getOrElse(idx) { 0 }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = OnyxSurface,
                                border = BorderStroke(0.8.dp, DeepBronzeGold.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(pLabel, color = IvoryText, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                prayerOffsets = prayerOffsets.toMutableList().also {
                                                    it[idx] = (off - 1).coerceIn(-30, 30)
                                                }
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Filled.Remove, contentDescription = "إنقاص دقيقة $pLabel", tint = BrightGold)
                                        }
                                        Text(
                                            text = if (off > 0) "+$off د" else "$off د",
                                            color = if (off == 0) MutedSandText else BrightGold,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp)
                                        )
                                        IconButton(
                                            onClick = {
                                                prayerOffsets = prayerOffsets.toMutableList().also {
                                                    it[idx] = (off + 1).coerceIn(-30, 30)
                                                }
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = "زيادة دقيقة $pLabel", tint = BrightGold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quran & Audio Preferences
                RoyalCard {
                    Text("إعدادات المصحف والقارئ والأذان", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("حجم خط المصحف: $fontSizeSp", color = IvoryText)
                    Slider(
                        value = fontSizeSp.toFloat(),
                        onValueChange = { fontSizeSp = it.toInt() },
                        valueRange = 16f..34f,
                        colors = SliderDefaults.colors(thumbColor = BrightGold, activeTrackColor = RoyalGold)
                    )
                    Text("نوع الخط العربي:", color = MutedSandText, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        QuranFontStyle.entries.forEach { style ->
                            val chosen = fontStyle == style
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (chosen) RoyalGold.copy(alpha = 0.2f) else OnyxSurface,
                                border = BorderStroke(1.dp, if (chosen) BrightGold else DeepBronzeGold.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth().clickable { fontStyle = style }
                            ) {
                                Text(style.labelAr, color = if (chosen) BrightGold else IvoryText, modifier = Modifier.padding(10.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("القارئ المفضل (نخبة قراء مصر والعالم الإسلامي):", color = MutedSandText, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 190.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(IslamicStaticCatalog.reciters) { r ->
                            val chosen = reciterId == r.id
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (chosen) RoyalGold.copy(alpha = 0.2f) else OnyxSurface,
                                border = BorderStroke(1.dp, if (chosen) BrightGold else DeepBronzeGold.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth().clickable { reciterId = r.id }
                            ) {
                                Text("${r.nameAr} (${r.originAr})", color = if (chosen) BrightGold else IvoryText, modifier = Modifier.padding(10.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("صوت الأذان والنداء:", color = MutedSandText, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        IslamicStaticCatalog.adhanVoices.forEach { v ->
                            val chosen = adhanId == v.id
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (chosen) RoyalGold.copy(alpha = 0.2f) else OnyxSurface,
                                border = BorderStroke(1.dp, if (chosen) BrightGold else DeepBronzeGold.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth().clickable { adhanId = v.id }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(v.nameAr, color = if (chosen) BrightGold else IvoryText)
                                    if (v.id == "makkah") {
                                        Text(
                                            text = "مدمج للعمل بدون إنترنت تلقائياً ✓",
                                            color = EmeraldBright,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Notifications
                RoyalCard {
                    Text("تفضيلات التنبيهات", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                    ConsentSwitchRow(
                        title = "تنبيهات الصلوات (قوم صلي)",
                        subtitle = "تنبيه عند دخول كل وقت صلاة",
                        checked = notifyPrayer,
                        onCheckedChange = {
                            notifyPrayer = it
                            if (it && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    )
                    ConsentSwitchRow(
                        title = "تجديد المعلومة اليومية (١٢ منتصف الليل)",
                        subtitle = "٣ معلومات جديدة يومياً بأجرها ودليلها",
                        checked = notifyDailyInfo,
                        onCheckedChange = { notifyDailyInfo = it }
                    )
                    ConsentSwitchRow(
                        title = "تذكير الأذكار",
                        subtitle = "أذكار الصباح والمساء وما بعد الصلاة",
                        checked = notifyDhikr,
                        onCheckedChange = { notifyDhikr = it }
                    )
                }

                // Lockscreen & Background Adhan Readiness Card
                RoyalCard(
                    borderColor = if (adhanStatus.isFullyReady) EmeraldBright else BrightGold,
                    modifier = Modifier.testTag("settings_adhan_readiness_card")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = BrightGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تجهيز الأذان على شاشة القفل والعمل بالخلفية",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrightGold
                            )
                            Text(
                                text = "لضمان عمل الأذان في موعده على أجهزة شاومي وسامسونج وأندرويد ١٤+ دون انقطاع:",
                                color = MutedSandText,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val settingsChecks = listOf(
                        Triple("إذن الإشعارات", adhanStatus.notificationsGranted) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                AdhanPermissionsHelper.safeLaunchIntent(context, AdhanPermissionsHelper.buildAppNotificationSettingsIntent(context))
                            }
                            Unit
                        },
                        Triple("إذن المنبّهات الدقيقة (Exact Alarms)", adhanStatus.exactAlarmsAllowed) {
                            AdhanPermissionsHelper.safeLaunchIntent(context, AdhanPermissionsHelper.buildExactAlarmSettingsIntent(context))
                            Unit
                        },
                        Triple("العرض فوق شاشة القفل (أندرويد ١٤+)", adhanStatus.fullScreenLockscreenAllowed) {
                            AdhanPermissionsHelper.safeLaunchIntent(context, AdhanPermissionsHelper.buildFullScreenIntentSettingsIntent(context))
                            Unit
                        },
                        Triple("استثناء البطارية للعمل بالخلفية", adhanStatus.batteryUnrestricted) {
                            AdhanPermissionsHelper.safeLaunchIntent(context, AdhanPermissionsHelper.buildBatteryOptimizationSettingsIntent())
                            Unit
                        }
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        settingsChecks.forEach { (title, granted, onFix) ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = OnyxSurface,
                                border = BorderStroke(1.dp, if (granted) EmeraldBright.copy(alpha = 0.6f) else RoyalGold.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (granted) "✓ $title" else "• $title",
                                        color = if (granted) EmeraldBright else IvoryText,
                                        fontSize = 12.5.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (granted) EmeraldCardElevated else RoyalGold,
                                        modifier = Modifier.clickable(onClick = onFix)
                                    ) {
                                        Text(
                                            text = if (granted) "مفعّل" else "فتح الإعدادات",
                                            color = if (granted) EmeraldBright else ObsidianBlack,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Google Play & Play Services Status Card
                RoyalCard(
                    borderColor = if (playStatus.first) EmeraldBright else RoyalGold,
                    modifier = Modifier.testTag("settings_google_play_card")
                ) {
                    Text(
                        text = "Google Play وخدمات النظام",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrightGold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = playStatus.second,
                        color = if (playStatus.first) EmeraldBright else SoftChampagne,
                        fontSize = 12.5.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Royal3DButton(
                            text = "فحص / تحديث Google Play",
                            goldPrimary = !playStatus.first,
                            testTag = "settings_check_play_services_button",
                            onClick = {
                                val resolved = GooglePlayHelper.resolvePlayServicesIfNeeded(context)
                                if (resolved) {
                                    playStatus = GooglePlayHelper.playServicesStatusSummaryAr(context)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Royal3DButton(
                            text = "فتح التطبيق على Google Play",
                            goldPrimary = playStatus.first,
                            testTag = "settings_open_play_store_button",
                            onClick = { GooglePlayHelper.openAppInPlayStore(context) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Direct GitHub Releases Auto-Updater Section
                RoyalCard(borderColor = BrightGold) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = null, tint = BrightGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "التحديث المباشر من جيت هوب (GitHub)",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrightGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "الإصدار الحالي المثبّت: v${BuildConfig.VERSION_NAME}",
                                color = SoftChampagne,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = repoSlug,
                        onValueChange = { repoSlug = it },
                        label = { Text("مستودع جيت هوب (مثال: username/aldeen-app)") },
                        placeholder = { Text("https://github.com/owner/repo أو owner/repo", color = MutedSandText) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_github_repo_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrightGold,
                            unfocusedBorderColor = DeepBronzeGold,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText,
                            focusedLabelColor = BrightGold,
                            unfocusedLabelColor = MutedSandText
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    ConsentSwitchRow(
                        title = "فحص التحديثات تلقائياً عند فتح التطبيق",
                        subtitle = "يسألك التطبيق مباشرة عند توفر إصدار جديد على جيت هوب لتحديثه دون حذف التطبيق",
                        checked = autoCheckGitHub,
                        onCheckedChange = { enabled ->
                            autoCheckGitHub = enabled
                            GitHubUpdateManager.setAutoCheckEnabled(context, enabled)
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Royal3DButton(
                        text = if (isCheckingUpdate) "جارٍ فحص إصدارات جيت هوب..." else "فحص وتحديث التطبيق من جيت هوب",
                        icon = Icons.Filled.CloudDownload,
                        enabled = !isCheckingUpdate,
                        goldPrimary = false,
                        testTag = "settings_check_github_update_button",
                        onClick = {
                            val normalized = GitHubUpdateManager.setRepoSlug(context, repoSlug)
                            repoSlug = normalized
                            isCheckingUpdate = true
                            updateStatusMsg = null
                            updateStatusError = false
                            scope.launch {
                                when (val res = GitHubUpdateManager.checkLatestRelease(context, normalized)) {
                                    is UpdateCheckResult.UpdateAvailable -> {
                                        updateStatusMsg = "يوجد إصدار جديد متاح: ${res.release.tagName}"
                                        updateStatusError = false
                                        onPromptGitHubUpdate(res.release)
                                    }
                                    is UpdateCheckResult.UpToDate -> {
                                        updateStatusMsg = res.latestTag?.let {
                                            "أنت تستخدم أحدث إصدار بالفعل ($it)."
                                        } ?: "لا توجد إصدارات أحدث من الإصدار الحالي (${res.currentVersion})."
                                        updateStatusError = false
                                    }
                                    UpdateCheckResult.RepoNotConfigured -> {
                                        updateStatusMsg = "يرجى إدخال اسم المستودع أولاً بصيغة: owner/repo"
                                        updateStatusError = true
                                    }
                                    is UpdateCheckResult.Error -> {
                                        updateStatusMsg = res.messageAr
                                        updateStatusError = true
                                    }
                                }
                                isCheckingUpdate = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isCheckingUpdate) {
                        Spacer(modifier = Modifier.height(8.dp))
                        CircularProgressIndicator(color = BrightGold, modifier = Modifier.size(22.dp))
                    }
                    if (updateStatusMsg != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = updateStatusMsg.orEmpty(),
                            color = if (updateStatusError) ErrorCrimson else EmeraldBright,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Royal3DButton(
                    text = "حفظ جميع تعديلات النبراوي",
                    icon = Icons.Filled.Save,
                    testTag = "settings_save_button",
                    onClick = {
                        repoSlug = GitHubUpdateManager.setRepoSlug(context, repoSlug)
                        GitHubUpdateManager.setAutoCheckEnabled(context, autoCheckGitHub)
                        val base = profile ?: UserProfile()
                        onSaveProfile(
                            base.copy(
                                displayName = displayName.trim().ifEmpty { "مسلم كريم" },
                                gender = gender.name,
                                locationCity = selectedCity.cityAr,
                                locationCountry = selectedCity.countryAr,
                                latitude = selectedCity.lat,
                                longitude = selectedCity.lon,
                                locationTimeZoneId = selectedCity.timeZoneId.ifBlank { base.locationTimeZoneId.ifBlank { "Africa/Cairo" } },
                                prayerCalcMethod = calcMethod.name,
                                prayerOffsetsCsv = PrayerTimeCalculator.formatOffsetsCsv(prayerOffsets),
                                notifyPrayer = notifyPrayer,
                                notifyDailyInfo = notifyDailyInfo,
                                notifyDhikr = notifyDhikr,
                                ambientSoundEnabled = false,
                                preferredReciterId = reciterId,
                                preferredAdhanVoiceId = adhanId,
                                quranFontStyle = fontStyle.name,
                                quranFontSizeSp = fontSizeSp.toLong(),
                                onboardingCompleted = true
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                FixedDuaFooterCard()
                Spacer(modifier = Modifier.height(14.dp))
            }

            EmeraldSectionBottomBar(
                onHome = onBack,
                onSettings = null
            )
        }
    }
}
