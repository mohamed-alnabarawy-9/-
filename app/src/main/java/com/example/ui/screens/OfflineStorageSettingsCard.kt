package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DownloadedSurahSummary
import com.example.data.OfflineStorageManager
import com.example.data.QuranOfflineDownloadManager
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OnyxSurface
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne

/**
 * Full «التخزين دون إنترنت» panel inside SettingsScreen:
 * - Storage cap presets (500 MB .. 10 GB) + custom MB clamped to device free space
 * - Exact usage breakdown (Quran audio, Tafsir/data, Adhan, remaining, free space)
 * - Wi-Fi-only download preference
 * - Per-reciter/surah downloaded list with safe delete confirmation dialogs
 * - Bulk Tafsir offline caching & clear cache with confirmation
 */
@Composable
fun OfflineStorageSettingsCard() {
    val context = LocalContext.current
    val snapshot by OfflineStorageManager.snapshot.collectAsStateWithLifecycle()
    val summaries by QuranOfflineDownloadManager.downloadedSummaries.collectAsStateWithLifecycle()
    val tafsirProgress by QuranOfflineDownloadManager.tafsirBulkProgress.collectAsStateWithLifecycle()

    var customMbInput by remember { mutableStateOf(snapshot.limitMb.toString()) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }

    var pendingDeleteSurah by remember { mutableStateOf<DownloadedSurahSummary?>(null) }
    var showConfirmClearTafsir by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        OfflineStorageManager.refreshSnapshot(context)
        QuranOfflineDownloadManager.refreshSummaries(context)
    }

    RoyalCard(
        borderColor = BrightGold,
        modifier = Modifier.testTag("settings_offline_storage_card")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Storage, contentDescription = null, tint = BrightGold, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "التخزين دون إنترنت وإدارة التنزيلات",
                    style = MaterialTheme.typography.titleMedium,
                    color = BrightGold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "تحكم كامل في المساحة المسموح باستخدامها والتنزيلات المحفوظة",
                    color = MutedSandText,
                    fontSize = 11.5.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Real usage bar & breakdown
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = OnyxSurface,
            border = BorderStroke(1.dp, DeepBronzeGold.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "المستخدم: ${OfflineStorageManager.formatBytesAr(snapshot.totalUsedBytes)}",
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                    Text(
                        text = "الحد: ${OfflineStorageManager.formatLimitLabelAr(snapshot.limitMb)}",
                        color = SoftChampagne,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
                LinearProgressIndicator(
                    progress = { snapshot.usageFraction },
                    color = if (snapshot.usageFraction >= 0.9f) ErrorCrimson else BrightGold,
                    trackColor = EmeraldDeep,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Text(
                    text = "المتبقي من الحد: ${OfflineStorageManager.formatBytesAr(snapshot.remainingBytes)} • المتاح على الهاتف: ${OfflineStorageManager.formatBytesAr(snapshot.deviceFreeBytes)}",
                    color = MutedSandText,
                    fontSize = 11.sp
                )
                Text(
                    text = "• تلاوات القرآن المحمّلة: ${OfflineStorageManager.formatBytesAr(snapshot.quranAudioBytes)}\n" +
                        "• التفسير وبيانات المصحف المحفوظة: ${OfflineStorageManager.formatBytesAr(snapshot.quranDataAndTafsirBytes)} (${snapshot.cachedTafsirSurahCount} من 114 سورة)\n" +
                        "• أصوات الأذان المحمّلة: ${OfflineStorageManager.formatBytesAr(snapshot.adhanBytes)}",
                    color = IvoryText,
                    fontSize = 11.5.sp,
                    lineHeight = 19.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text("اختر المساحة المسموح للتطبيق باستخدامها:", color = SoftChampagne, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(OfflineStorageManager.PRESET_LIMITS_MB) { mb ->
                val active = snapshot.limitMb == mb
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (active) RoyalGold else OnyxSurface,
                    border = BorderStroke(1.dp, if (active) BrightGold else DeepBronzeGold),
                    modifier = Modifier
                        .clickable {
                            val saved = OfflineStorageManager.setLimitMb(context, mb)
                            customMbInput = saved.toString()
                            statusMsg = if (saved < mb) {
                                "تم ضبط الحد على ${OfflineStorageManager.formatLimitLabelAr(saved)} حسب المساحة المتاحة بهاتفك."
                            } else {
                                "تم تحديث حد التخزين إلى ${OfflineStorageManager.formatLimitLabelAr(saved)}."
                            }
                            statusIsError = false
                        }
                        .testTag("storage_preset_$mb")
                ) {
                    Text(
                        text = OfflineStorageManager.formatLimitLabelAr(mb),
                        color = if (active) ObsidianBlack else IvoryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = customMbInput,
                onValueChange = { customMbInput = it.filter { ch -> ch.isDigit() } },
                label = { Text("مساحة مخصصة (MB)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("storage_custom_mb_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrightGold,
                    unfocusedBorderColor = DeepBronzeGold,
                    focusedTextColor = IvoryText,
                    unfocusedTextColor = IvoryText,
                    focusedLabelColor = BrightGold,
                    unfocusedLabelColor = MutedSandText
                )
            )
            Royal3DButton(
                text = "تطبيق",
                goldPrimary = false,
                testTag = "storage_apply_custom_button",
                onClick = {
                    val req = customMbInput.toLongOrNull()
                    if (req == null || req < OfflineStorageManager.MIN_LIMIT_MB) {
                        statusMsg = "أدخل رقماً لا يقل عن ${OfflineStorageManager.MIN_LIMIT_MB} ميجابايت."
                        statusIsError = true
                    } else {
                        val saved = OfflineStorageManager.setLimitMb(context, req)
                        customMbInput = saved.toString()
                        statusMsg = "تم حفظ الحد المخصص: ${OfflineStorageManager.formatLimitLabelAr(saved)}."
                        statusIsError = false
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        ConsentSwitchRow(
            title = "التنزيل عبر Wi-Fi فقط",
            subtitle = "يمنع تنزيل التلاوات والتفسير عبر باقة الهاتف لتوفير البيانات",
            checked = snapshot.wifiOnlyDownloads,
            onCheckedChange = { enabled ->
                OfflineStorageManager.setWifiOnlyEnabled(context, enabled)
            }
        )

        Spacer(modifier = Modifier.height(8.dp))
        if (tafsirProgress != null) {
            val (done, total) = tafsirProgress!!
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "جارٍ حفظ التفسير الميسّر للعمل دون إنترنت: $done / $total سورة",
                    color = BrightGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                LinearProgressIndicator(
                    progress = { if (total > 0) done.toFloat() / total.toFloat() else 0f },
                    color = BrightGold,
                    trackColor = EmeraldDeep,
                    modifier = Modifier.fillMaxWidth().height(6.dp)
                )
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Royal3DButton(
                    text = "حفظ التفسير دون إنترنت",
                    icon = Icons.Filled.CloudDownload,
                    goldPrimary = false,
                    testTag = "storage_cache_tafsir_button",
                    onClick = {
                        statusMsg = null
                        QuranOfflineDownloadManager.cacheAllTafsirForOffline(context) { cached, err ->
                            if (err != null) {
                                statusMsg = err
                                statusIsError = true
                            } else {
                                statusMsg = "تم حفظ تفسير $cached سورة للعمل دون إنترنت ✓"
                                statusIsError = false
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                if (snapshot.cachedTafsirSurahCount > 0) {
                    Royal3DButton(
                        text = "مسح التفسير",
                        icon = Icons.Filled.Delete,
                        goldPrimary = false,
                        testTag = "storage_clear_tafsir_button",
                        onClick = { showConfirmClearTafsir = true },
                        modifier = Modifier.weight(0.7f)
                    )
                }
            }
        }

        if (statusMsg != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = statusMsg.orEmpty(),
                color = if (statusIsError) ErrorCrimson else EmeraldBright,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (summaries.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "السور المحمّلة على هاتفك (${summaries.size}):",
                color = BrightGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                summaries.forEach { s ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldCardElevated,
                        border = BorderStroke(0.8.dp, RoyalGold.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "سورة ${s.surahNameAr} — ${s.reciterNameAr}",
                                    color = IvoryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                                Text(
                                    text = "${s.downloadedAyahCount}/${s.expectedAyahCount} آية • ${OfflineStorageManager.formatBytesAr(s.totalBytes)}" +
                                        if (s.isComplete) " • مكتملة ✓" else " • غير مكتملة",
                                    color = if (s.isComplete) EmeraldBright else SoftChampagne,
                                    fontSize = 11.sp
                                )
                            }
                            IconButton(
                                onClick = { pendingDeleteSurah = s },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف سورة ${s.surahNameAr}", tint = ErrorCrimson)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "ملاحظة تقنية: نصوص القرآن (114 سورة)، والموسوعة، وتصحيح المفاهيم، وقاعدة المعرفة المحلية لـ «اسأل الشيخ» متاحة بالكامل دون إنترنت. أما نموذج الذكاء الاصطناعي السحابي فيتطلب الإنترنت، ولا يتم تضمين نموذج محلي ضخم داخل التطبيق لأنه يحتاج عادةً 2 إلى 4 جيجابايت وذاكرة مرتفعة لا تناسب أغلب الهواتف.",
            color = MutedSandText,
            fontSize = 11.sp,
            lineHeight = 17.sp
        )
    }

    pendingDeleteSurah?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSurah = null },
            containerColor = EmeraldDeep,
            title = { Text("تأكيد حذف التلاوة", color = BrightGold, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "هل تريد حذف تلاوة سورة ${target.surahNameAr} بصوت ${target.reciterNameAr} (${OfflineStorageManager.formatBytesAr(target.totalBytes)}) من هاتفك؟",
                    color = IvoryText
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val freed = QuranOfflineDownloadManager.deleteSurahAudio(context, target.reciterId, target.surahNumber)
                    statusMsg = "تم حذف تلاوة سورة ${target.surahNameAr} وتحرير ${OfflineStorageManager.formatBytesAr(freed)}."
                    statusIsError = false
                    pendingDeleteSurah = null
                }) {
                    Text("حذف", color = ErrorCrimson, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSurah = null }) {
                    Text("إلغاء", color = SoftChampagne)
                }
            }
        )
    }

    if (showConfirmClearTafsir) {
        AlertDialog(
            onDismissRequest = { showConfirmClearTafsir = false },
            containerColor = EmeraldDeep,
            title = { Text("تأكيد مسح التفسير المحفوظ", color = BrightGold, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "سيتم مسح ملفات التفسير المحفوظة محلياً فقط، مع بقاء المصحف الكامل وجميع التلاوات المحمّلة دون مساس.",
                    color = IvoryText
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val freed = OfflineStorageManager.clearTafsirCache(context)
                    statusMsg = "تم مسح ذاكرة التفسير وتحرير ${OfflineStorageManager.formatBytesAr(freed)}."
                    statusIsError = false
                    showConfirmClearTafsir = false
                }) {
                    Text("مسح", color = ErrorCrimson, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClearTafsir = false }) {
                    Text("إلغاء", color = SoftChampagne)
                }
            }
        )
    }
}
