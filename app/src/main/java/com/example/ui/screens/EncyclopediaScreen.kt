package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IslamicEncyclopediaCatalog
import com.example.model.EncyclopediaArticle
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSandText
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne

private const val PAGE_BATCH_SIZE = 12

@Composable
fun EncyclopediaScreen(
    onSaveArticle: (EncyclopediaArticle) -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedPillarId by remember { mutableStateOf<String?>(null) }
    var visibleCount by remember(searchQuery, selectedPillarId) { mutableIntStateOf(PAGE_BATCH_SIZE) }
    var expandedId by remember { mutableStateOf<String?>(null) }

    val allEntries = remember { IslamicEncyclopediaCatalog.allEntries }
    val filteredEntries by remember(searchQuery, selectedPillarId) {
        derivedStateOf {
            val byPillar = if (selectedPillarId == null) allEntries
            else allEntries.filter { it.pillarId == selectedPillarId }
            val normQ = IslamicEncyclopediaCatalog.normalizeForSearch(searchQuery)
            if (normQ.isEmpty()) byPillar
            else byPillar.filter { a ->
                IslamicEncyclopediaCatalog.normalizeForSearch(a.titleAr).contains(normQ) ||
                    IslamicEncyclopediaCatalog.normalizeForSearch(a.summaryAr).contains(normQ) ||
                    IslamicEncyclopediaCatalog.normalizeForSearch(a.bodyAr).contains(normQ) ||
                    IslamicEncyclopediaCatalog.normalizeForSearch(a.evidenceAr).contains(normQ) ||
                    IslamicEncyclopediaCatalog.normalizeForSearch(a.pillarAr).contains(normQ)
            }
        }
    }
    val shownEntries = remember(filteredEntries, visibleCount) {
        filteredEntries.take(visibleCount)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        EmeraldIslamicBackdrop()

        Column(modifier = Modifier.fillMaxSize()) {
            DistinctSectionTopBar(
                title = "الموسوعة الإسلامية",
                subtitle = "${allEntries.size} مادة موثّقة تعمل دون إنترنت",
                accentColor = BrightGold,
                onBack = onBack,
                trailingContent = {
                    Icon(
                        imageVector = Icons.Filled.LibraryBooks,
                        contentDescription = null,
                        tint = BrightGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .testTag("encyclopedia_list"),
                contentPadding = PaddingValues(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "enc_search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("ابحث في القرآن، الحديث، الفقه، السيرة، الأنبياء...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = BrightGold) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("encyclopedia_search_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrightGold,
                            unfocusedBorderColor = DeepBronzeGold,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText,
                            focusedLabelColor = BrightGold,
                            unfocusedLabelColor = MutedSandText
                        )
                    )
                }

                item(key = "enc_pillars") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "pillar_all") {
                            EncyclopediaChip(
                                label = "الكل (${allEntries.size})",
                                selected = selectedPillarId == null,
                                onClick = { selectedPillarId = null },
                                testTag = "enc_pillar_all"
                            )
                        }
                        items(IslamicEncyclopediaCatalog.pillars, key = { it.id }) { pillar ->
                            val count = remember(allEntries, pillar.id) {
                                allEntries.count { it.pillarId == pillar.id }
                            }
                            EncyclopediaChip(
                                label = "${pillar.titleAr} ($count)",
                                selected = selectedPillarId == pillar.id,
                                onClick = { selectedPillarId = pillar.id },
                                testTag = "enc_pillar_${pillar.id}"
                            )
                        }
                    }
                }

                item(key = "enc_status") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "النتائج المطابقة: ${filteredEntries.size}",
                            color = BrightGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                        Text(
                            text = "متاحة بالكامل دون إنترنت ✓",
                            color = EmeraldBright,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (filteredEntries.isEmpty()) {
                    item(key = "enc_empty") {
                        RoyalCard(borderColor = DeepBronzeGold) {
                            Text(
                                text = "لا توجد مقالات مطابقة لعبارة البحث في الموسوعة المحلية. جرّب كلمة أخرى أو اختر «الكل».",
                                color = SoftChampagne,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else {
                    items(shownEntries, key = { it.id }) { article ->
                        EncyclopediaArticleCard(
                            article = article,
                            expanded = expandedId == article.id,
                            onToggle = {
                                expandedId = if (expandedId == article.id) null else article.id
                            },
                            onSave = { onSaveArticle(article) }
                        )
                    }

                    if (filteredEntries.size > shownEntries.size) {
                        item(key = "enc_load_more") {
                            Royal3DButton(
                                text = "عرض المزيد (${filteredEntries.size - shownEntries.size} متبقية)",
                                goldPrimary = false,
                                testTag = "encyclopedia_load_more_button",
                                onClick = { visibleCount += PAGE_BATCH_SIZE },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            EmeraldSectionBottomBar(
                onHome = onBack,
                onSettings = onOpenSettings
            )
        }
    }
}

@Composable
private fun EncyclopediaChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) RoyalGold else EmeraldSurface,
        border = BorderStroke(1.dp, if (selected) BrightGold else DeepBronzeGold),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            color = if (selected) EmeraldDeep else SoftChampagne,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun EncyclopediaArticleCard(
    article: EncyclopediaArticle,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSave: () -> Unit
) {
    RoyalCard(
        modifier = Modifier
            .clickable(onClick = onToggle)
            .testTag("enc_card_${article.id}"),
        borderColor = if (expanded) BrightGold else RoyalGold.copy(alpha = 0.65f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = EmeraldCardElevated,
                border = BorderStroke(0.9.dp, RoyalGold)
            ) {
                Text(
                    text = article.pillarAr,
                    color = BrightGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "طي المقال" else "فتح المقال",
                tint = BrightGold,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = article.titleAr,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = AmiriFontFamily,
                color = BrightGold,
                fontSize = 18.5.sp,
                fontWeight = FontWeight.Bold
            ),
            lineHeight = 26.sp
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = article.summaryAr,
            color = SoftChampagne,
            fontSize = 13.sp,
            lineHeight = 20.sp
        )

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = article.bodyAr,
                    color = IvoryText,
                    fontSize = 14.5.sp,
                    lineHeight = 24.sp
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldDeep.copy(alpha = 0.8f),
                    border = BorderStroke(0.9.dp, RoyalGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "الدليل: ${article.evidenceAr}",
                            color = BrightGold,
                            fontSize = 13.sp,
                            lineHeight = 21.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "المرجع: ${article.sourceAr}",
                            color = MutedSandText,
                            fontSize = 11.5.sp
                        )
                    }
                }
                if (article.fiqhDifferenceNoteAr.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldCardElevated,
                        border = BorderStroke(0.9.dp, EmeraldBright.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Balance,
                                contentDescription = null,
                                tint = EmeraldBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "تنبيه حول الخلاف الفقهي المعتبر: ${article.fiqhDifferenceNoteAr}",
                                color = SoftChampagne,
                                fontSize = 12.5.sp,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
                Royal3DButton(
                    text = "حفظ في المحفوظات",
                    icon = Icons.Filled.BookmarkAdd,
                    goldPrimary = false,
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
