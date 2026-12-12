package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IslamicStaticCatalog
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CreamParchment
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.EmeraldBannerBg
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.EmeraldDarkText
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.EmeraldVelvet
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.IvoryText
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftChampagne

@Composable
fun NatureBackdrop(
    @DrawableRes drawableRes: Int,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = drawableRes),
        contentDescription = "خلفية تعبّر عن أجواء القسم",
        contentScale = ContentScale.Crop,
        modifier = modifier.fillMaxSize()
    )
}

/**
 * Unified Royal Islamic Emerald & Luminous Gold Lattice Backdrop matching all 12 screens.
 */
@Composable
fun EmeraldIslamicBackdrop(
    modifier: Modifier = Modifier,
    @DrawableRes overlayImageRes: Int? = null,
    overlayAlpha: Float = 0.24f,
    showSunbeams: Boolean = false
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(EmeraldDeep, EmeraldVelvet, EmeraldSurface, EmeraldDeep)
                )
            )
    ) {
        if (overlayImageRes != null) {
            Image(
                painter = painterResource(id = overlayImageRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(overlayAlpha)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                EmeraldDeep.copy(alpha = 0.85f),
                                EmeraldVelvet.copy(alpha = 0.42f),
                                EmeraldDeep.copy(alpha = 0.90f)
                            )
                        )
                    )
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 64.dp.toPx()
            val cols = (size.width / step).toInt() + 2
            val rows = (size.height / step).toInt() + 2
            val latticeColor = RoyalGold.copy(alpha = 0.065f)

            for (r in 0..rows) {
                for (c in 0..cols) {
                    val cx = c * step
                    val cy = r * step
                    val radius = step * 0.34f
                    drawRect(
                        color = latticeColor,
                        topLeft = Offset(cx - radius, cy - radius),
                        size = Size(radius * 2f, radius * 2f),
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                    rotate(45f, pivot = Offset(cx, cy)) {
                        drawRect(
                            color = latticeColor,
                            topLeft = Offset(cx - radius, cy - radius),
                            size = Size(radius * 2f, radius * 2f),
                            style = Stroke(width = 0.9.dp.toPx())
                        )
                    }
                }
            }

            if (showSunbeams) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GoldHighlight.copy(alpha = 0.22f),
                            RoyalGold.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, 0f),
                        radius = size.height * 0.6f
                    )
                )
            }

            // Delicate top-left and top-right filigree corner accents
            drawCornerFlourish(Offset(14.dp.toPx(), 14.dp.toPx()), flipX = false, flipY = false)
            drawCornerFlourish(Offset(size.width - 14.dp.toPx(), 14.dp.toPx()), flipX = true, flipY = false)
        }
    }
}

private fun DrawScope.drawCornerFlourish(origin: Offset, flipX: Boolean, flipY: Boolean) {
    val sx = if (flipX) -1f else 1f
    val sy = if (flipY) -1f else 1f
    val span = 34.dp.toPx()
    val p = Path().apply {
        moveTo(origin.x, origin.y + sy * span)
        lineTo(origin.x, origin.y)
        lineTo(origin.x + sx * span, origin.y)
    }
    drawPath(p, color = RoyalGold.copy(alpha = 0.45f), style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round))
    drawCircle(
        color = BrightGold.copy(alpha = 0.55f),
        radius = 3.dp.toPx(),
        center = Offset(origin.x + sx * 10.dp.toPx(), origin.y + sy * 10.dp.toPx())
    )
}

@Composable
fun DistinctSectionTopBar(
    title: String,
    subtitle: String,
    accentColor: Color = BrightGold,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailingContent: @Composable () -> Unit = { Spacer(modifier = Modifier.size(48.dp)) }
) {
    Surface(
        color = EmeraldDeep.copy(alpha = 0.94f),
        border = BorderStroke(1.3.dp, RoyalGold.copy(alpha = 0.8f)),
        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
        shadowElevation = 10.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val inset = 6.dp.toPx()
                drawRoundRect(
                    color = RoyalGold.copy(alpha = 0.25f),
                    topLeft = Offset(inset, 2.dp.toPx()),
                    size = Size(size.width - inset * 2f, size.height - 8.dp.toPx()),
                    cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                    style = Stroke(width = 0.8.dp.toPx())
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(EmeraldCardElevated)
                            .border(1.1.dp, RoyalGold.copy(alpha = 0.85f), CircleShape)
                            .testTag("section_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = BrightGold
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            EightPointStarBadge(size = 18.dp, tint = RoyalGold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = AmiriFontFamily,
                                    color = BrightGold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 23.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            EightPointStarBadge(size = 18.dp, tint = RoyalGold)
                        }
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = SoftChampagne,
                                    fontSize = 11.5.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        trailingContent()
                    }
                }
            }
        }
    }
}

@Composable
fun EightPointStarBadge(
    size: Dp = 20.dp,
    tint: Color = BrightGold,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val side = this.size.minDimension * 0.62f
        val tl = Offset((this.size.width - side) / 2f, (this.size.height - side) / 2f)
        drawRect(
            color = tint,
            topLeft = tl,
            size = Size(side, side),
            style = Stroke(width = 1.4.dp.toPx())
        )
        rotate(45f, pivot = center) {
            drawRect(
                color = tint,
                topLeft = tl,
                size = Size(side, side),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }
        drawCircle(color = tint, radius = this.size.minDimension * 0.11f, center = center)
    }
}

@Composable
fun AtmosphericCornerAccent(
    accentColor: Color = BrightGold,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxWidth().height(18.dp)) {
        val midX = size.width / 2f
        val y = size.height / 2f
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, accentColor.copy(alpha = 0.85f), Color.Transparent)
            ),
            start = Offset(20f, y),
            end = Offset(size.width - 20f, y),
            strokeWidth = 2f,
            cap = StrokeCap.Round
        )
        val diamond = Path().apply {
            moveTo(midX, y - 6.dp.toPx())
            lineTo(midX + 8.dp.toPx(), y)
            lineTo(midX, y + 6.dp.toPx())
            lineTo(midX - 8.dp.toPx(), y)
            close()
        }
        drawPath(diamond, color = accentColor)
        drawPath(diamond, color = EmeraldDeep, style = Stroke(width = 1.2f))
    }
}

@Composable
fun IllustrativeConceptBanner(
    @DrawableRes drawableRes: Int,
    title: String,
    subtitle: String,
    accentColor: Color = BrightGold,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = EmeraldBannerBg.copy(alpha = 0.94f),
        border = BorderStroke(1.3.dp, RoyalGold.copy(alpha = 0.78f)),
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = SoftChampagne,
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                )
            }
        }
    }
}

/**
 * Ornate notched Emerald & Gold tile matching the Home Dashboard reference design.
 * Displays section title + gold line icon + clear Arabic subtitle directly inside the tile.
 */
@Composable
fun Royal3DSectionTile(
    title: String,
    description: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 600f),
        label = "tileScale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(8.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(EmeraldCardElevated, EmeraldVelvet, EmeraldDeep)
                )
            )
            .border(
                width = 1.4.dp,
                brush = Brush.verticalGradient(listOf(BrightGold, DeepBronzeGold)),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = BrightGold),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .testTag(testTag)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val inset = 5.dp.toPx()
            drawRoundRect(
                color = RoyalGold.copy(alpha = 0.42f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                cornerRadius = CornerRadius(13.dp.toPx(), 13.dp.toPx()),
                style = Stroke(width = 0.8.dp.toPx())
            )
            // Corner diamonds
            val d = 4.dp.toPx()
            listOf(
                Offset(inset + d, inset + d),
                Offset(size.width - inset - d, inset + d),
                Offset(inset + d, size.height - inset - d),
                Offset(size.width - inset - d, size.height - inset - d)
            ).forEach { pt ->
                drawCircle(color = BrightGold.copy(alpha = 0.55f), radius = 2.dp.toPx(), center = pt)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = AmiriFontFamily,
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.5.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = BrightGold,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = SoftChampagne,
                    fontSize = 11.5.sp,
                    lineHeight = 16.5.sp
                ),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun Royal3DButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    goldPrimary: Boolean = true,
    testTag: String = "royal_button"
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 600f),
        label = "btnOffset"
    )

    Box(
        modifier = modifier
            .height(52.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .align(Alignment.BottomCenter)
                .shadow(8.dp, RoundedCornerShape(50))
                .clip(RoundedCornerShape(50))
                .background(if (goldPrimary) DeepBronzeGold else RoyalGold.copy(alpha = 0.5f))
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .offset(y = pressOffset)
                .clip(RoundedCornerShape(50))
                .background(
                    if (goldPrimary) {
                        Brush.horizontalGradient(listOf(DeepBronzeGold, BrightGold, GoldHighlight, RoyalGold))
                    } else {
                        Brush.verticalGradient(listOf(EmeraldCardElevated, EmeraldDeep))
                    }
                )
                .border(
                    1.3.dp,
                    if (goldPrimary) GoldHighlight else RoyalGold,
                    RoundedCornerShape(50)
                )
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(
                        color = if (goldPrimary) EmeraldDarkText else BrightGold
                    ),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                )
                .testTag(testTag)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (goldPrimary) EmeraldDarkText else BrightGold,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = if (goldPrimary) EmeraldDarkText else BrightGold,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Ornate Royal Emerald & Double Gold Frame Card matching the Dua, Daily Info, Growth, and Concept designs.
 */
@Composable
fun RoyalCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    borderColor: Color = RoyalGold.copy(alpha = 0.85f),
    containerColor: Color = EmeraldVelvet.copy(alpha = 0.94f),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.3.dp, borderColor),
        shadowElevation = 8.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val inset = 5.dp.toPx()
                drawRoundRect(
                    color = borderColor.copy(alpha = 0.34f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(15.dp.toPx(), 15.dp.toPx()),
                    style = Stroke(width = 0.8.dp.toPx())
                )
            }
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

/**
 * Ornate Warm Cream / Mint-Cream Parchment Card with Gold Double Frame & Filigree Corners
 * matching Recitation, Hadith, and Sheikh Q&A designs.
 */
@Composable
fun OrnateParchmentCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = CreamParchment,
    borderColor: Color = RoyalGold,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = backgroundColor,
        border = BorderStroke(1.8.dp, borderColor),
        shadowElevation = 10.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val inset = 7.dp.toPx()
                drawRoundRect(
                    color = DeepBronzeGold.copy(alpha = 0.45f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

/**
 * Respectful bottom bar matching the Dua screen reference image, honoring WindowInsets.navigationBars.
 */
@Composable
fun EmeraldSectionBottomBar(
    onHome: () -> Unit,
    onSaved: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = EmeraldDeep.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        shadowElevation = 10.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onHome, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.Home, contentDescription = "الرئيسية", tint = BrightGold, modifier = Modifier.size(26.dp))
            }
            if (onSaved != null) {
                IconButton(onClick = onSaved, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Bookmark, contentDescription = "المحفوظات", tint = RoyalGold, modifier = Modifier.size(25.dp))
                }
            }
            if (onSettings != null) {
                IconButton(onClick = onSettings, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Settings, contentDescription = "الإعدادات", tint = RoyalGold, modifier = Modifier.size(25.dp))
                }
            }
        }
    }
}

@Composable
fun FixedDuaFooterCard(modifier: Modifier = Modifier) {
    RoyalCard(
        modifier = modifier,
        borderColor = RoyalGold,
        containerColor = EmeraldBannerBg.copy(alpha = 0.95f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = BrightGold,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "دعاء لأمواتنا وأموات المسلمين ولصاحب التطبيق",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = BrightGold,
                    fontWeight = FontWeight.Bold
                )
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = IslamicStaticCatalog.FIXED_APP_DUA,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = IvoryText,
                lineHeight = 23.sp
            )
        )
    }
}
