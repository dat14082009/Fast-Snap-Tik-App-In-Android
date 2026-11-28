package com.stone.tiktoksave.ui.effects

/**
 * One of the four colour blobs of the liquid background. Sizes and offsets are fractions of the oversized
 * container (see [BlobGeometry]); translations are fractions of the blob's own size, like CSS translate(%).
 */
data class BlobSpec(
    val colorArgb: Long,
    val size: Float,
    val top: Float? = null,
    val bottom: Float? = null,
    val left: Float? = null,
    val right: Float? = null,
    val periodMillis: Int,
    val startScale: Float,
    val endTranslateX: Float,
    val endTranslateY: Float,
    val endScale: Float
)

/** Where a blob is drawn: its centre and its size, in pixels of the screen. */
data class BlobBox(val centerX: Float, val centerY: Float, val width: Float, val height: Float)

/**
 * The geometry of the liquid mesh background, taken from the design spec (Setting_Theme.md). Pure Kotlin
 * with no Android or Compose classes, so the numbers are unit-tested.
 */
object BlobGeometry {
    const val BASE_COLOR_ARGB = 0xFF1A1625L

    /** Every blob is drawn at this opacity and blended with the Screen mode. */
    const val BLOB_OPACITY = 0.88f

    /**
     * How a blob fades from its centre (0) to its own edge (1), as pairs of position and opacity. It is a soft,
     * bell-like curve that reaches 0 exactly at the edge. The CSS design hides the edge with an 84px blur; Compose
     * would have to blur the whole screen every frame, so the fade-out is built into the gradient instead.
     */
    val FALLOFF: List<Pair<Float, Float>> = listOf(0f to 1f, 0.25f to 0.82f, 0.5f to 0.48f, 0.75f to 0.17f, 1f to 0f)

    /** The container is 130% of the screen and starts at -15%, so a moving blob never shows its edge. */
    const val CONTAINER_SCALE = 1.3f
    const val CONTAINER_OFFSET = -0.15f

    /** Different periods (20s x 1.0, 1.15, 0.9, 1.25) keep the four blobs from lining up again and again. */
    val SPECS: List<BlobSpec> = listOf(
        BlobSpec(0xFFBB00FFL, 0.78f, top = -0.10f, left = -0.12f, periodMillis = 20_000, startScale = 1.00f, endTranslateX = 0.32f, endTranslateY = 0.25f, endScale = 1.15f),
        BlobSpec(0xFF0084FFL, 0.82f, top = -0.08f, right = -0.18f, periodMillis = 23_000, startScale = 1.05f, endTranslateX = -0.34f, endTranslateY = 0.28f, endScale = 0.95f),
        BlobSpec(0xFF0011FFL, 0.85f, bottom = -0.16f, left = -0.14f, periodMillis = 18_000, startScale = 1.00f, endTranslateX = 0.30f, endTranslateY = -0.26f, endScale = 1.18f),
        BlobSpec(0xFF00E1FFL, 0.76f, bottom = -0.12f, right = -0.12f, periodMillis = 25_000, startScale = 1.10f, endTranslateX = -0.28f, endTranslateY = -0.30f, endScale = 0.95f)
    )

    /** The blob at [progress] (0 = start of its cycle, 1 = end of it) for a screen of the given size. */
    fun box(spec: BlobSpec, viewportWidth: Float, viewportHeight: Float, progress: Float): BlobBox {
        val p = progress.coerceIn(0f, 1f)
        val containerWidth = viewportWidth * CONTAINER_SCALE
        val containerHeight = viewportHeight * CONTAINER_SCALE
        val originX = viewportWidth * CONTAINER_OFFSET
        val originY = viewportHeight * CONTAINER_OFFSET
        val width = spec.size * containerWidth
        val height = spec.size * containerHeight
        val left = originX + (spec.left?.let { it * containerWidth } ?: (containerWidth - width - (spec.right ?: 0f) * containerWidth))
        val top = originY + (spec.top?.let { it * containerHeight } ?: (containerHeight - height - (spec.bottom ?: 0f) * containerHeight))
        val scale = spec.startScale + (spec.endScale - spec.startScale) * p
        return BlobBox(
            centerX = left + width / 2 + spec.endTranslateX * p * width,
            centerY = top + height / 2 + spec.endTranslateY * p * height,
            width = width * scale,
            height = height * scale
        )
    }
}

/** The frosted-glass card. The fill is a little stronger than the design's 32% so dark text stays readable (4.5:1). */
object GlassSpec {
    const val FILL_ALPHA = 0.40f
    const val BORDER_ALPHA = 0.60f
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
