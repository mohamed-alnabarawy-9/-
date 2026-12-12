package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.IslamicStaticCatalog
import com.example.model.CityLocation
import com.example.model.UserGender
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OnyxSurface
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne
import com.google.android.gms.location.LocationServices
import java.util.Locale

@Composable
fun GoogleAuthGateScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var autoSignInJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    LaunchedEffect(Unit) {
        autoSignInJob = attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { /* wait for interactive Google Sign-In */ },
            scope = scope
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Pure, crisp 4K nature landscape with NO blur and NO dark overlay
        NatureBackdrop(drawableRes = R.drawable.img_nature_mountains_sunrise)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Sovereign Emblem Card
            RoyalCard(
                modifier = Modifier.padding(top = 12.dp),
                borderColor = RoyalGold
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "الدين الإسلامي",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = AmiriFontFamily,
                            color = BrightGold,
                            fontSize = 38.sp
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "﴿سَنُرِيهِمْ آيَاتِنَا فِي الْآفَاقِ وَفِي أَنفُسِهِمْ حَتَّىٰ يَتَبَيَّنَ لَهُمْ أَنَّهُ الْحَقُّ﴾",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = AmiriFontFamily,
                            color = SoftChampagne,
                            fontSize = 18.sp
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Bottom Sign-In Card
            RoyalCard(borderColor = RoyalGold) {
                Text(
                    text = "مرحباً بك في رفيقك اليومي",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = BrightGold,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "سجّل الدخول بحساب جوجل لحفظ تفضيلاتك، آياتك المعلّمة، محفوظاتك، وجداولك اليومية بأمان.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = IvoryText)
                )
                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium.copy(color = ErrorCrimson)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                if (isLoading) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("جارٍ ربط حساب جوجل...", color = SoftChampagne)
                    }
                } else {
                    Royal3DButton(
                        text = "تسجيل الدخول وربط حساب جوجل",
                        icon = Icons.Filled.AccountCircle,
                        testTag = "google_signin_button",
                        onClick = {
                            autoSignInJob?.cancel()
                            isLoading = true
                            errorMsg = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMsg = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = IslamicStaticCatalog.FIXED_APP_DUA,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MutedSandText,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun FirstTimeOnboardingScreen(
    initialDisplayName: String,
    googleEmail: String?,
    onComplete: (
        displayName: String,
        gender: UserGender,
        city: CityLocation,
        notifyPrayer: Boolean,
        notifyDailyInfo: Boolean,
        notifyDhikr: Boolean,
        ambientSoundEnabled: Boolean
    ) -> Unit
) {
    val context = LocalContext.current

    var displayName by remember { mutableStateOf(initialDisplayName.ifBlank { "مسلم كريم" }) }
    var selectedGender by remember { mutableStateOf(UserGender.MALE) }
    var selectedCity by remember { mutableStateOf(IslamicStaticCatalog.cities.first()) }
    var citySearchQuery by remember { mutableStateOf("") }
    var gpsStatusMsg by remember { mutableStateOf<String?>(null) }

    var notifyPrayer by remember { mutableStateOf(true) }
    var notifyDailyInfo by remember { mutableStateOf(true) }
    var notifyDhikr by remember { mutableStateOf(true) }
    var ambientEnabled by remember { mutableStateOf(true) }

    val filteredCities = remember(citySearchQuery) {
        val q = citySearchQuery.trim()
        if (q.isEmpty()) IslamicStaticCatalog.cities
        else IslamicStaticCatalog.cities.filter {
            it.cityAr.contains(q) || it.countryAr.contains(q)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            gpsStatusMsg = "يمكنك تفعيل إذن الإشعارات لاحقاً من إعدادات الهاتف."
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val client = LocationServices.getFusedLocationProviderClient(context)
            client.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    val nearest = IslamicStaticCatalog.cities.minByOrNull { c ->
                        val dLat = c.lat - loc.latitude
                        val dLon = c.lon - loc.longitude
                        dLat * dLat + dLon * dLon
                    }
                    var resolvedCityName = nearest?.cityAr ?: "موقعي الحالي"
                    var resolvedCountry = nearest?.countryAr ?: ""
                    try {
                        @Suppress("DEPRECATION")
                        val addresses = Geocoder(context, Locale("ar")).getFromLocation(loc.latitude, loc.longitude, 1)
                        if (!addresses.isNullOrEmpty()) {
                            resolvedCityName = addresses[0].locality ?: addresses[0].adminArea ?: resolvedCityName
                            resolvedCountry = addresses[0].countryName ?: resolvedCountry
                        }
                    } catch (_: Exception) {
                    }
                    val tzOffset = java.util.TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3600000.0
                    selectedCity = CityLocation(resolvedCityName, resolvedCountry, loc.latitude, loc.longitude, tzOffset)
                    gpsStatusMsg = "تم تحديد موقعك بدقة: $resolvedCityName ($resolvedCountry)"
                } else {
                    gpsStatusMsg = "تعذّر الحصول على إشارة GPS حالياً، اختر مدينتك من القائمة."
                }
            }.addOnFailureListener {
                gpsStatusMsg = "تعذّر تحديد الموقع تلقائياً، اختر مدينتك من القائمة."
            }
        } else {
            gpsStatusMsg = "تم رفض إذن الموقع؛ يمكنك البحث عن مدينتك واختيارها يدوياً."
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NatureBackdrop(drawableRes = R.drawable.img_nature_mountains_sunrise)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            RoyalCard(borderColor = RoyalGold) {
                Text(
                    text = "إعداد الدخول الأول والموافقات",
                    style = MaterialTheme.typography.headlineMedium.copy(color = BrightGold)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (!googleEmail.isNullOrBlank()) {
                        "الحساب المرتبط: $googleEmail"
                    } else {
                        "اضبط بياناتك لتخصيص الصوت والتخاطب ومواقيت الصلاة بدقة."
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(color = SoftChampagne)
                )
            }

            // 1. Name & Gender
            RoyalCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = BrightGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("الاسم والنوع (لضبط نبرة الصوت والتخاطب)", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("الاسم الكامل") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalGold,
                        unfocusedBorderColor = DeepBronzeGold,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText,
                        focusedLabelColor = BrightGold,
                        unfocusedLabelColor = MutedSandText
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    UserGender.entries.forEach { g ->
                        val selected = selectedGender == g
                        FilterChip(
                            selected = selected,
                            onClick = { selectedGender = g },
                            label = {
                                Text(
                                    text = if (g == UserGender.MALE) "ذكر (صوت رجولي وقور)" else "أنثى (صوت نسائي طبيعي)",
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGold,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = OnyxSurface,
                                labelColor = IvoryText
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gender_${g.name.lowercase()}")
                        )
                    }
                }
            }

            // 2. Geographic Location (GPS + Searchable City List)
            RoyalCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = BrightGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تحديد الموقع الجغرافي لمواقيت الصلاة", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "الموقع المختار حالياً: ${selectedCity.cityAr} - ${selectedCity.countryAr}",
                    style = MaterialTheme.typography.bodyMedium.copy(color = SoftChampagne, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(10.dp))

                Royal3DButton(
                    text = "تحديد موقعي الجغرافي تلقائياً (GPS)",
                    icon = Icons.Filled.GpsFixed,
                    goldPrimary = false,
                    testTag = "detect_gps_button",
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        } else {
                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (gpsStatusMsg != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(gpsStatusMsg.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = BrightGold)
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = citySearchQuery,
                    onValueChange = { citySearchQuery = it },
                    label = { Text("ابحث عن مدينتك أو دولتك...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = RoyalGold) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("city_search_input"),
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 170.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredCities) { city ->
                        val isChosen = city.cityAr == selectedCity.cityAr
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isChosen) RoyalGold.copy(alpha = 0.22f) else OnyxSurface,
                            border = BorderStroke(1.dp, if (isChosen) BrightGold else DeepBronzeGold.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedCity = city }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${city.cityAr} — ${city.countryAr}",
                                    color = if (isChosen) BrightGold else IvoryText,
                                    fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal
                                )
                                if (isChosen) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = BrightGold, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 3. Explicit Notification & Ambient Sound Consents
            RoyalCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = BrightGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("موافقات الإشعارات والصوت البيئي", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                ConsentSwitchRow(
                    title = "تنبيهات مواقيت الصلاة (قوم صلي)",
                    subtitle = "أوافق على تلقي إشعار وتنبيه صوتي عند دخول وقت كل صلاة.",
                    checked = notifyPrayer,
                    onCheckedChange = { checked ->
                        notifyPrayer = checked
                        if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
                ConsentSwitchRow(
                    title = "المعلومة اليومية (١٢ منتصف الليل)",
                    subtitle = "أوافق على تنبيهي بـ ٣ معلومات دينية متجددة يومياً.",
                    checked = notifyDailyInfo,
                    onCheckedChange = { notifyDailyInfo = it }
                )
                ConsentSwitchRow(
                    title = "تذكير الأذكار والورد اليومي",
                    subtitle = "أوافق على تذكيري بأذكار الصباح والمساء وما بعد الصلاة.",
                    checked = notifyDhikr,
                    onCheckedChange = { notifyDhikr = it }
                )
                ConsentSwitchRow(
                    title = "صوت الطبيعة الهادئ عند الدخول",
                    subtitle = "أوافق على تشغيل صوت المياه والمطر والعصافير الهادئ تلقائياً.",
                    checked = ambientEnabled,
                    onCheckedChange = { ambientEnabled = it },
                    icon = Icons.AutoMirrored.Filled.VolumeUp
                )
            }

            Royal3DButton(
                text = "اعتماد الموافقات والدخول للتطبيق",
                icon = Icons.Filled.CheckCircle,
                testTag = "complete_onboarding_button",
                onClick = {
                    onComplete(
                        displayName,
                        selectedGender,
                        selectedCity,
                        notifyPrayer,
                        notifyDailyInfo,
                        notifyDhikr,
                        ambientEnabled
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun ConsentSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(title, style = MaterialTheme.typography.bodyLarge.copy(color = IvoryText, fontWeight = FontWeight.Bold))
            }
            Text(subtitle, style = MaterialTheme.typography.bodyMedium.copy(color = MutedSandText, fontSize = 12.sp))
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = RoyalGold,
                uncheckedThumbColor = MutedSandText,
                uncheckedTrackColor = OnyxSurface
            )
        )
    }
}
