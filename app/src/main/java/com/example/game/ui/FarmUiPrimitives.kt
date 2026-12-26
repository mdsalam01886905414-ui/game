package com.example.game.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.assets.SpriteBank
import com.example.ui.theme.ParchmentBg
import com.example.ui.theme.WoodBorder
import com.example.ui.theme.WoodDark
import com.example.ui.theme.WoodHighlight
import com.example.ui.theme.WoodLight
import com.example.ui.theme.WoodMedium
import kotlin.math.hypot

@Composable
fun SpriteImage(
    sprites: SpriteBank,
    key: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
) {
    val bmp = remember(key) { sprites.get(key) }
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
            filterQuality = FilterQuality.None,
        )
    }
}

@Composable
fun WoodPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    contentPadding: PaddingValues = PaddingValues(10.dp),
    parchmentInner: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val bgBrush = if (parchmentInner) {
        Brush.verticalGradient(listOf(Color(0xFFFFF8E8), ParchmentBg))
    } else {
        Brush.verticalGradient(listOf(WoodLight, WoodMedium))
    }
    val borderColor = if (parchmentInner) WoodBorder else WoodDark
    val innerRim = if (parchmentInner) WoodLight.copy(alpha = 0.65f) else WoodHighlight.copy(alpha = 0.55f)

    Box(
        modifier = modifier
            .shadow(6.dp, shape)
            .clip(shape)
            .background(bgBrush)
            .border(2.5.dp, borderColor, shape)
            .padding(2.dp)
            .border(1.2.dp, innerRim, RoundedCornerShape((cornerRadius - 2.dp).coerceAtLeast(2.dp)))
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun WoodButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    topColor: Color = WoodLight,
    bottomColor: Color = WoodMedium,
    cornerRadius: Dp = 12.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    testTag: String? = null,
    contentDesc: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "wood_btn_scale",
    )
    val shape = RoundedCornerShape(cornerRadius)
    val grad = when {
        !enabled -> Brush.verticalGradient(listOf(Color(0xFFA9957E), Color(0xFF83715D)))
        active -> Brush.verticalGradient(listOf(Color(0xFF89D45F), Color(0xFF4E9E3C)))
        else -> Brush.verticalGradient(listOf(topColor, bottomColor))
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .scale(scale)
            .shadow(if (pressed) 1.dp else 4.dp, shape)
            .clip(shape)
            .background(grad)
            .border(2.dp, if (active) Color(0xFF285B1E) else WoodDark, shape)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .let { if (contentDesc != null) it.semantics { contentDescription = contentDesc } else it }
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = ripple(color = Color.White),
                onClick = onClick,
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun FarmJoystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val maxRadiusPx = 76f

    Box(
        modifier = modifier
            .size(116.dp)
            .semantics { contentDescription = "Walk joystick" }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val delta = start - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > maxRadiusPx) delta * (maxRadiusPx / dist) else delta
                        knobOffset = clamped
                        onMove(clamped.x / maxRadiusPx, clamped.y / maxRadiusPx)
                    },
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knobOffset + dragAmount
                        val dist = hypot(raw.x, raw.y)
                        val clamped = if (dist > maxRadiusPx) raw * (maxRadiusPx / dist) else raw
                        knobOffset = clamped
                        onMove(clamped.x / maxRadiusPx, clamped.y / maxRadiusPx)
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension / 2f - 6f
            drawCircle(color = Color(0x704A2811), radius = r, center = c)
            drawCircle(color = Color(0xBBE6B678), radius = r, center = c, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f))
            // Direction pips
            val pipColor = Color(0xAAFFF8E8)
            drawCircle(pipColor, 4f, Offset(c.x, c.y - r * 0.68f))
            drawCircle(pipColor, 4f, Offset(c.x, c.y + r * 0.68f))
            drawCircle(pipColor, 4f, Offset(c.x - r * 0.68f, c.y))
            drawCircle(pipColor, 4f, Offset(c.x + r * 0.68f, c.y))
            // Thumb knob
            val knobCenter = c + Offset(knobOffset.x * 0.52f, knobOffset.y * 0.52f)
            drawCircle(color = Color(0xCCFFF8E8), radius = r * 0.36f, center = knobCenter)
            drawCircle(color = Color(0xFF6B3A18), radius = r * 0.36f, center = knobCenter, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.5f))
        }
    }
}
