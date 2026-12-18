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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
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
import com.example.data.IslamicStaticCatalog
import com.example.data.PrayerTimeCalculator
import com.example.data.SoundEngine
import com.example.model.CityLocation
import com.example.model.PrayerCalcMethod
import com.example.model.QuranBookmark
import com.example.model.QuranFontStyle
import com.example.model.SavedItem
import com.example.model.UserGender
import com.example.model.UserProfile
import com.example.notifications.AdhanPermissionsHelper
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OnyxSurface
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import com.google.android.gms.location.LocationServices
import java.util.Locale

@SuppressLint("MissingPermission")
@Composable
fun SettingsScreen(
    profile: UserProfile?,
    savedItems: List<SavedItem>,
    bookmarks: List<QuranBookmark>,
    @Suppress("UNUSED_PARAMETER") soundEngine: SoundEngine? = null,
    onDeleteSavedItem: (String) -> Unit,
    onDeleteBookmark: (Int, Int) -> Unit,
    onOpenSurahAyah: (Int) -> Unit,
    onSpeakText: (String) -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var adhanStatus by remember { mutableStateOf(AdhanPermissionsHelper.checkStatus(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                adhanStatus = AdhanPermissionsHelper.checkStatus(context)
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
                title = "إعدادات التطبيق",
                subtitle = "المواقيت والقراءة والتنبيهات والمحفوظات",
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
                                text = "إعدادات رفيق الدين الإسلامي",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = AmiriFontFamily,
                                    color = BrightGold
                                )
                            )
                            Text(
                                text = "تخصيص المواقيت والأذان والقراءة والتنبيهات والمحفوظات",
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

                // Offline Storage Budget, Wi-Fi-Only Toggle & Downloaded Content Manager
                OfflineStorageSettingsCard()

                // Identity & Addressing Mode (strictly grammatical addressing, independent of TTS Voice)
                RoyalCard {
                    Text("البيانات الشخصية وصيغة المخاطبة", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                    Text(
                        text = "يُستخدم هذا الخيار لصيغة الخطاب في التوجيه والشرح فقط (أخي / أختي).",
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

                Royal3DButton(
                    text = "حفظ جميع الإعدادات",
                    icon = Icons.Filled.Save,
                    testTag = "settings_save_button",
                    onClick = {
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
