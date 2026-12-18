package com.example.notifications

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.screens.Royal3DButton
import com.example.ui.theme.AldeenAlIslamiTheme
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldVelvet
import com.example.ui.theme.IvoryText
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne

class AdhanAlertActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLockscreenPresentation()
        enableEdgeToEdge()

        val initialPrayerName = intent?.getStringExtra(AdhanPlaybackService.EXTRA_PRAYER_NAME).orEmpty().ifBlank { "الصلاة" }
        val initialPrayerTime = intent?.getStringExtra(AdhanPlaybackService.EXTRA_PRAYER_TIME).orEmpty()
        val initialCityName = intent?.getStringExtra(AdhanPlaybackService.EXTRA_CITY_NAME).orEmpty().ifBlank { "مصر" }

        setContent {
            AldeenAlIslamiTheme {
                val livePlayback by AdhanPlaybackService.playbackState.collectAsStateWithLifecycle()

                LaunchedEffect(livePlayback.isPlaying, livePlayback.progressFraction) {
                    if (!livePlayback.isPlaying && livePlayback.progressFraction >= 0.98f) {
                        finish()
                    }
                }

                AdhanLockscreenContent(
                    prayerName = livePlayback.prayerName.ifBlank { initialPrayerName },
                    prayerTime = livePlayback.prayerTime.ifBlank { initialPrayerTime },
                    cityName = livePlayback.cityName.ifBlank { initialCityName },
                    livePhrase = livePlayback.currentPhrase.ifBlank { "اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ" },
                    progressFraction = livePlayback.progressFraction,
                    onStopAndClose = {
                        AdhanPlaybackService.stopAdhan(this@AdhanAlertActivity)
                        finish()
                    }
                )
            }
        }
    }

    private fun enableLockscreenPresentation() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    companion object {
        fun createLaunchIntent(
            context: Context,
            prayerId: String,
            prayerName: String,
            prayerTime: String,
            cityName: String
        ): Intent = Intent(context, AdhanAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AdhanPlaybackService.EXTRA_PRAYER_ID, prayerId)
            putExtra(AdhanPlaybackService.EXTRA_PRAYER_NAME, prayerName)
            putExtra(AdhanPlaybackService.EXTRA_PRAYER_TIME, prayerTime)
            putExtra(AdhanPlaybackService.EXTRA_CITY_NAME, cityName)
        }
    }
}

@Composable
fun AdhanLockscreenContent(
    prayerName: String,
    prayerTime: String,
    cityName: String,
    livePhrase: String,
    progressFraction: Float,
    onStopAndClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EmeraldDeep)
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount > 32f || dragAmount < -32f) {
                        onStopAndClose()
                    }
                }
            }
    ) {
        com.example.ui.screens.AsyncDrawableImage(
            drawableRes = R.drawable.img_bg_prayer_mihrab,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            targetMaxDimPx = 1080,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            EmeraldDeep.copy(alpha = 0.78f),
                            Color(0xFF3E2D0F).copy(alpha = 0.36f),
                            EmeraldDeep.copy(alpha = 0.92f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = "أذان الصلاة",
                    tint = BrightGold,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = AmiriFontFamily,
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 38.sp
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                AnimatedContent(targetState = livePhrase, label = "adhanPhrase") { phrase ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EmeraldDeep.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, RoyalGold)
                    ) {
                        Text(
                            text = phrase,
                            fontFamily = AmiriFontFamily,
                            color = SoftChampagne,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = EmeraldDeep.copy(alpha = 0.82f),
                border = BorderStroke(1.8.dp, BrightGold),
                shadowElevation = 14.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val inset = 7.dp.toPx()
                        drawRoundRect(
                            color = RoyalGold.copy(alpha = 0.55f),
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - inset * 2f, size.height - inset * 2f),
                            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mosque,
                            contentDescription = null,
                            tint = BrightGold,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "قوم صلي • حان الآن وقت $prayerName",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = AmiriFontFamily,
                                color = BrightGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 25.sp
                            ),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "حيّ على الصلاة، حيّ على الفلاح",
                            fontFamily = AmiriFontFamily,
                            fontSize = 21.sp,
                            color = SoftChampagne,
                            textAlign = TextAlign.Center
                        )
                        if (prayerTime.isNotBlank() || cityName.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = EmeraldVelvet,
                                border = BorderStroke(1.dp, RoyalGold)
                            ) {
                                val badgeText = listOfNotNull(
                                    prayerTime.takeIf { it.isNotBlank() },
                                    cityName.takeIf { it.isNotBlank() }
                                ).joinToString(" • ")
                                Text(
                                    text = badgeText,
                                    color = BrightGold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }
                        }
                        if (progressFraction > 0f) {
                            LinearProgressIndicator(
                                progress = { progressFraction.coerceIn(0f, 1f) },
                                color = BrightGold,
                                trackColor = EmeraldVelvet,
                                modifier = Modifier
                                    .fillMaxWidth(0.72f)
                                    .height(5.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Royal3DButton(
                    text = "توجهت للصلاة — إيقاف الأذان",
                    goldPrimary = true,
                    testTag = "lockscreen_stop_adhan_button",
                    onClick = onStopAndClose,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "اسحب للأعلى أو الأسفل لإغلاق الشاشة وإيقاف الأذان",
                    color = IvoryText.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
