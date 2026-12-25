package com.stone.tiktoksave.ui.effects

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max

private val SmootherStepEasing = Easing { fraction -> LoadingModel.smootherStep(fraction) }

/** The soft dark shadow of the light design (a dark slate at partial opacity). */
private val LightShadow = Color(0xFF0F172A).copy(alpha = 0.35f)

/** Everything one ball needs to be drawn, shared by the layers below (tail, halo, shape, label). */
private class BallState(
    val index: Int,
    val ball: BallSpec,
    val label: String,
    val targetWidth: Float,
    val morph: State<Float>,
    val color: State<Color>,
    val tailAlpha: State<Float>
)

/**
 * The loading animation: a core, and five coloured balls on two counter-rotating rings. Each ball is one real step of
 * the download. A step that has been reached "awakens" (grey to its colour); the current step morphs into a rounded
 * label; when the download is done ([converging]) every ball spirals into the core and fades out.
 *
 * Effects (see the loading_animation spec): the balls first split off from the core ([intro]); every awakened ball
 * trails a comet tail whose length follows its speed; the core and the balls merge like liquid (the gooey filter, on
 * Android 12 and newer only: older phones keep separate balls). Two designs, chosen from the theme (light: soft
 * shadows and a core that turns gold; dark: white core with a halo and neon glow).
 *
 * Behind it, golden wings (light) or comet streaks (dark) fall across the screen while the download runs
 * ([particles] = false turns them off).
 *
 * [activeIndex] is the current step (0 to 4), [labels] the five step names, [percentText] the real download percent
 * shown in the core (or null). [animate] = false keeps everything still (system animations are off).
 */
@Composable
fun LoadingOrbit(
    activeIndex: Int,
    labels: List<String>,
    percentText: String?,
    converging: Boolean,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    intro: Boolean = !converging,
    particles: Boolean = true
) {
    val density = LocalDensity.current
    val d = density.density
    val look = LoadingModel.lookFor(MaterialTheme.colorScheme.surface.luminance())
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold)

    // Time in seconds since the animation started; it is read only while drawing, so it never recomposes the screen.
    var elapsed by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animate) {
        if (!animate) {
            elapsed = 0f
            return@LaunchedEffect
        }
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { elapsed = (it - start) / 1_000_000_000f }
        }
    }
    val converge = animateFloatAsState(
        targetValue = if (converging) 1f else 0f,
        animationSpec = tween(durationMillis = 900, delayMillis = if (converging) 700 else 0, easing = SmootherStepEasing),
        label = "converge"
    )
    // The core changes with the job: light turns from grey to gold, dark stays white (the halo follows the core).
    val coreColor = animateColorAsState(
        targetValue = Color(if (converging) look.coreDoneArgb else look.coreArgb),
        animationSpec = tween(durationMillis = 600),
        label = "core"
    )
    val coreGlow = animateColorAsState(
        targetValue = Color(if (converging) look.coreDoneGlowArgb else look.coreGlowArgb),
        animationSpec = tween(durationMillis = 600),
        label = "coreGlow"
    )
    val balls = LoadingModel.BALLS.mapIndexed { index, ball ->
        rememberBallState(index, ball, activeIndex, look, labels, density, measurer, labelStyle)
    }
    // How far a ball is out of the core: all the way when there is no intro (finished screen, or animations off).
    val out: (Int) -> Float = { index -> if (intro && animate) LoadingModel.introProgress(index, elapsed) else 1f }
    // The liquid merge needs Android 12 (API 31). The explicit SDK check is what lets Android lint accept the call.
    val gooey = remember(animate, d) {
        if (animate && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && LoadingModel.supportsGooey(Build.VERSION.SDK_INT)) {
            gooeyRenderEffect(d)
        } else {
            null
        }
    }
    val currentElapsed: () -> Float = { elapsed }
    // The falling wings / comet streaks fade in while the download runs and out when it is done.
    val particleFade = animateFloatAsState(
        targetValue = if (particles && animate && !converging) 1f else 0f,
        animationSpec = tween(durationMillis = 600),
        label = "particles"
    )
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp

    Box(modifier = modifier.size(290.dp), contentAlignment = Alignment.Center) {
        // 0. Falling decorations over a field as wide as the screen, centred on the animation.
        FallingParticles(
            light = look === LoadingModel.LIGHT,
            seconds = currentElapsed,
            fade = particleFade,
            modifier = Modifier.requiredSize(width = screenWidth, height = 640.dp)
        )
        // 1. Comet tails, behind everything.
        Canvas(modifier = Modifier.size(290.dp)) {
            val center = Offset(size.width / 2, size.height / 2)
            balls.forEach { b ->
                val inward = (1f - LoadingModel.smootherStep(converge.value)) * out(b.index)
                val strength = b.tailAlpha.value * (1f - converge.value) * out(b.index)
                if (inward < 0.02f || strength < 0.01f) return@forEach
                val color = Color(b.ball.colorArgb)
                LoadingModel.tail(b.ball, currentElapsed(), strength).forEach { s ->
                    val from = Offset(center.x + s.x0 * inward * d, center.y + s.y0 * inward * d)
                    val to = Offset(center.x + s.x1 * inward * d, center.y + s.y1 * inward * d)
                    if (look.neonGlow) {
                        drawLine(color.copy(alpha = s.alphaStart * 0.22f), from, to, strokeWidth = (s.width + 8f) * d, cap = StrokeCap.Round)
                    }
                    drawLine(
                        brush = Brush.linearGradient(listOf(color.copy(alpha = s.alphaStart), color.copy(alpha = s.alphaEnd)), from, to),
                        start = from,
                        end = to,
                        strokeWidth = s.width * d,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        // 2. Halos (glow or shadow). They stay out of the gooey layer, which would turn a soft glow into a hard edge.
        Box(
            modifier = Modifier
                .size(LoadingModel.CORE_SIZE.dp)
                .halo(coreGlow.value, (LoadingModel.CORE_SIZE / 2).dp, look.glowOffsetY.dp)
        )
        balls.forEach { b ->
            val pill = LoadingModel.pill(b.morph.value, b.targetWidth)
            BallFrame(b, pill, currentElapsed, converge, out, d, Modifier.halo(
                color = if (look.neonGlow) b.color.value else LightShadow,
                radius = pill.radius.dp,
                offsetY = if (look.neonGlow) 0.dp else 2.dp
            )) { }
        }
        // 3. The shapes. With the gooey filter, the core and the balls blur into each other and snap back sharp.
        Box(
            modifier = Modifier
                .requiredSize(420.dp)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    renderEffect = gooey
                },
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.size(LoadingModel.CORE_SIZE.dp).clip(CircleShape).background(coreColor.value))
            balls.forEach { b ->
                val pill = LoadingModel.pill(b.morph.value, b.targetWidth)
                BallFrame(b, pill, currentElapsed, converge, out, d, Modifier.clip(RoundedCornerShape(pill.radius.dp)).background(b.color.value)) { }
            }
        }
        // 4. Text on top, never blurred: the percent in the core and the label of the current step.
        if (percentText != null) {
            Text(
                text = percentText,
                color = Color(look.coreTextArgb),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentWidth(unbounded = true)
            )
        }
        balls.forEach { b ->
            val pill = LoadingModel.pill(b.morph.value, b.targetWidth)
            BallFrame(b, pill, currentElapsed, converge, out, d) {
                Text(
                    text = b.label,
                    style = labelStyle,
                    color = if (LoadingModel.darkInkIsBetter(b.ball.colorArgb)) GlassInk else Color.White,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .wrapContentWidth(unbounded = true)
                        .graphicsLayer {
                            alpha = pill.textAlpha
                            scaleX = pill.textScale
                            scaleY = pill.textScale
                        }
                )
            }
        }
    }
}

@Composable
private fun rememberBallState(
    index: Int,
    ball: BallSpec,
    activeIndex: Int,
    look: LoadingModel.Look,
    labels: List<String>,
    density: Density,
    measurer: TextMeasurer,
    labelStyle: TextStyle
): BallState {
    val morph = animateFloatAsState(
        targetValue = if (index == activeIndex) 1f else 0f,
        animationSpec = tween(durationMillis = 450, easing = SmootherStepEasing),
        label = "morph$index"
    )
    val color = animateColorAsState(
        targetValue = Color(if (index <= activeIndex) ball.colorArgb else look.neutralArgb),
        animationSpec = tween(durationMillis = 350),
        label = "color$index"
    )
    // A tail shows for steps that are done (awakened and not the current label); it fades in and out quickly.
    val tailAlpha = animateFloatAsState(
        targetValue = if (index < activeIndex) 1f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "tail$index"
    )
    val label = labels.getOrElse(index) { "" }
    // The label never gets cut: the pill is at least as wide as the text (the spec width is the minimum).
    val textWidth = with(density) { measurer.measure(label, labelStyle).size.width.toDp().value }
    return BallState(index, ball, label, max(ball.pillWidth, textWidth + 28f), morph, color, tailAlpha)
}

/** A box the size of the ball's pill that follows the ball on its orbit (and into the core when done). */
@Composable
private fun BallFrame(
    state: BallState,
    pill: PillShape,
    elapsed: () -> Float,
    converge: State<Float>,
    out: (Int) -> Float,
    density: Float,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .size(pill.width.dp, pill.height.dp)
            .graphicsLayer {
                val (x, y) = LoadingModel.position(state.ball, elapsed())
                val inward = (1f - LoadingModel.smootherStep(converge.value)) * out(state.index)
                translationX = x * inward * density
                translationY = y * inward * density
                alpha = 1f - converge.value
            },
        contentAlignment = Alignment.Center,
        content = content
    )
}

/** Blur, then snap the soft edge back to a sharp one: blobs that touch merge like drops of liquid. API 31 and newer. */
@RequiresApi(Build.VERSION_CODES.S)
private fun gooeyRenderEffect(density: Float): RenderEffect {
    val blur = LoadingModel.GOOEY_BLUR_DP * density
    val blurred = android.graphics.RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.DECAL)
    val filter = ColorMatrixColorFilter(ColorMatrix(LoadingModel.gooeyColorMatrix()))
    return android.graphics.RenderEffect.createColorFilterEffect(filter, blurred).asComposeRenderEffect()
}

/**
 * A glow or shadow behind a shape: a few stacked, slightly larger rounded rectangles that fade out
 * ([LoadingModel.HALO_LAYERS]). It needs no blur, so it works on every Android version.
 */
private fun Modifier.halo(color: Color, radius: Dp, offsetY: Dp): Modifier = drawBehind {
    LoadingModel.HALO_LAYERS.forEach { (extra, opacity) ->
        val grow = extra.dp.toPx()
        drawRoundRect(
            color = color.copy(alpha = (color.alpha * opacity * 2.5f).coerceIn(0f, 1f)),
            topLeft = Offset(-grow, -grow + offsetY.toPx()),
            size = Size(size.width + 2 * grow, size.height + 2 * grow),
            cornerRadius = CornerRadius(radius.toPx() + grow)
        )
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
