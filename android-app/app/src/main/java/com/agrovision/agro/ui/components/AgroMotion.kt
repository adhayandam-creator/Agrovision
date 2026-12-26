package com.agrovision.agro.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import android.provider.Settings
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/**
 * Honors OS-level "Remove animations" / Animator duration scale = 0 accessibility setting.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) <= 0f
        }.getOrDefault(false)
    }
}

/**
 * Staggered entrance animation (slide + fade + subtle scale), equivalent to React Bits BlurFade / Reveal.
 */
@Composable
fun AgroReveal(
    modifier: Modifier = Modifier,
    index: Int = 0,
    delayStepMs: Int = 45,
    content: @Composable () -> Unit,
) {
    val reduceMotion = rememberReducedMotion()
    var visible by remember(reduceMotion) { mutableStateOf(reduceMotion) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            visible = true
            return@LaunchedEffect
        }
        val cappedDelay = (index.coerceIn(0, 8) * delayStepMs).toLong()
        if (cappedDelay > 0L) delay(cappedDelay.milliseconds)
        visible = true
    }

    val density = LocalDensity.current
    val slideOffsetPx = with(density) { 16f * this.density }

    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "agro_reveal",
    )

    Box(
        modifier = modifier.graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * slideOffsetPx
            val scale = 0.965f + (0.035f * progress)
            scaleX = scale
            scaleY = scale
        },
    ) {
        content()
    }
}

/**
 * Word-by-word spring entrance text, equivalent to React Bits SplitText.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgroSplitWordText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    wordDelayMs: Int = 45,
) {
    val words = remember(text) { text.split(" ").filter { it.isNotBlank() } }
    val density = LocalDensity.current
    val risePx = with(density) { 10f * this.density }

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        words.forEachIndexed { idx, word ->
            var shown by remember(text, idx) { mutableStateOf(false) }
            LaunchedEffect(text, idx) {
                if (idx > 0) delay((idx.coerceAtMost(10) * wordDelayMs).milliseconds)
                shown = true
            }
            val p by animateFloatAsState(
                targetValue = if (shown) 1f else 0f,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMedium,
                ),
                label = "split_word_$idx",
            )
            Text(
                text = word,
                style = style,
                color = color,
                modifier = Modifier.graphicsLayer {
                    alpha = p
                    translationY = (1f - p) * risePx
                },
            )
        }
    }
}

/**
 * Luminous sliding highlight across text, equivalent to React Bits ShinyText.
 */
@Composable
fun AgroShinyText(
    text: String,
    style: TextStyle,
    baseColor: Color,
    modifier: Modifier = Modifier,
    highlightColor: Color = Color(0xFFFEFAE0),
    maxLines: Int = 1,
) {
    val transition = rememberInfiniteTransition(label = "shiny_text")
    val shift by transition.animateFloat(
        initialValue = -150f,
        targetValue = 650f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shiny_text_shift",
    )
    val brush = Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset(shift, 0f),
        end = Offset(shift + 180f, 40f),
    )
    Text(
        text = text,
        style = style.copy(brush = brush),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/**
 * Spring-damped tactile press feedback, equivalent to React Bits Magnet / Elastic Press.
 */
fun Modifier.agroSpringPress(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.975f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "agro_spring_press",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Animated numeric metric ticker, equivalent to React Bits CountUp.
 */
@Composable
fun AgroCountUpMetricText(
    targetValue: Float,
    formatter: (Float) -> String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    durationMs: Int = 750,
    maxLines: Int = 1,
) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(targetValue) {
        started = true
    }
    val animated by animateFloatAsState(
        targetValue = if (started) targetValue else 0f,
        animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
        label = "agro_count_up",
    )

    Text(
        text = formatter(animated),
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/**
 * Ambient radial spotlight glow, equivalent to React Bits SpotlightCard accent.
 */
fun Modifier.agroSpotlightGlow(
    glowColor: Color = Color(0xFFC0C78C),
): Modifier = this.drawBehind {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glowColor.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(size.width * 0.9f, size.height * 0.12f),
            radius = size.maxDimension * 0.55f,
        ),
    )
}

/**
 * Subtle infinite diagonal light sheen for Hero containers, equivalent to React Bits Aurora / Sheen.
 */
fun Modifier.agroHeroSheen(
    sheenColor: Color = Color(0xFFFEFAE0),
): Modifier = composed {
    if (rememberReducedMotion()) return@composed this
    val transition = rememberInfiniteTransition(label = "hero_sheen")
    val phase by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "hero_sheen_phase",
    )
    this.drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        val startX = w * phase
        val endX = startX + w * 0.45f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    sheenColor.copy(alpha = 0.08f),
                    Color.Transparent,
                ),
                start = Offset(startX, 0f),
                end = Offset(endX, h),
            ),
        )
    }
}
