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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.BuildConfig
import com.example.R
import com.example.data.GitHubReleaseUpdate
import com.example.data.GitHubUpdateManager
import com.example.data.IslamicStaticCatalog
import com.example.data.UpdateCheckResult
import com.example.model.CityLocation
import com.example.model.QuranBookmark
import com.example.model.QuranFontStyle
import com.example.model.SavedItem
import com.example.model.UserGender
import com.example.model.UserProfile
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldBright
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

@SuppressLint("MissingPermission")
@Composable
fun SettingsScreen(
    profile: UserProfile?,
    savedItems: List<SavedItem>,
    bookmarks: List<QuranBookmark>,
    onDeleteSavedItem: (String) -> Unit,
    onDeleteBookmark: (Int, Int) -> Unit,
    onOpenSurahAyah: (Int) -> Unit,
    onSpeakText: (String) -> Unit,
    onPromptGitHubUpdate: (GitHubReleaseUpdate) -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var displayName by remember(profile) { mutableStateOf(profile?.displayName ?: "") }
    var gender by remember(profile) { mutableStateOf(UserGender.fromRaw(profile?.gender)) }
    var selectedCity by remember(profile) {
        mutableStateOf(
            CityLocation(
                cityAr = profile?.locationCity ?: "مكة المكرمة",
                countryAr = profile?.locationCountry ?: "المملكة العربية السعودية",
                lat = profile?.latitude ?: 21.4225,
                lon = profile?.longitude ?: 39.8262,
                timezoneOffsetHours = 3.0
            )
        )
    }
    var citySearch by remember { mutableStateOf("") }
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

    val filteredCities = remember(citySearch) {
        val q = citySearch.trim()
        if (q.isEmpty()) IslamicStaticCatalog.cities
        else IslamicStaticCatalog.cities.filter { it.cityAr.contains(q) || it.countryAr.contains(q) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            LocationServices.getFusedLocationProviderClient(context).lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    var city = "موقعي الحالي"
                    var country = ""
                    try {
                        @Suppress("DEPRECATION")
                        val addr = Geocoder(context, Locale("ar")).getFromLocation(loc.latitude, loc.longitude, 1)
                        if (!addr.isNullOrEmpty()) {
                            city = addr[0].locality ?: addr[0].adminArea ?: city
                            country = addr[0].countryName ?: ""
                        }
                    } catch (_: Exception) {
                    }
                    val tz = java.util.TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3600000.0
                    selectedCity = CityLocation(city, country, loc.latitude, loc.longitude, tz)
                    gpsMsg = "تم تحديث الإحداثيات: $city"
                } else {
                    gpsMsg = "تعذّر جلب الموقع، اختر من القائمة."
                }
            }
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
                    .fillMaxSize()
                    .navigationBarsPadding()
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
                                text = "تخصيص كامل للهوية، القراء، المحفوظات وعلامات المصحف، والتحديث المباشر",
                                style = MaterialTheme.typography.bodyMedium.copy(color = SoftChampagne, fontSize = 12.sp)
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

                // Identity & Gender
                RoyalCard {
                    Text("البيانات الشخصية ونوع الصوت", style = MaterialTheme.typography.titleMedium, color = BrightGold)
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

                // Geographic Location
                RoyalCard {
                    Text("الموقع الجغرافي لمواقيت الصلاة", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "الحالي: ${selectedCity.cityAr} (${selectedCity.countryAr})",
                        color = SoftChampagne,
                        fontWeight = FontWeight.Bold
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
                        label = { Text("ابحث عن مدينة...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = RoyalGold) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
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
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 150.dp),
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
                                    Text("${c.cityAr} — ${c.countryAr}", color = if (chosen) BrightGold else IvoryText)
                                    if (chosen) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = BrightGold, modifier = Modifier.size(16.dp))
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
                                Text(v.nameAr, color = if (chosen) BrightGold else IvoryText, modifier = Modifier.padding(10.dp))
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
        }
    }
}
