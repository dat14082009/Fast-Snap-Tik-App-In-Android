package com.stone.tiktoksave.ui.effects

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Dark slate used for text on the glass card, for contrast against the translucent white. */
val GlassInk = Color(0xFF0F172A)

/**
 * A frosted-glass card: translucent white fill, a bright specular border and a soft depth shadow (values from
 * the design spec; the fill is 40% instead of 32% for readable text). The background behind it is already soft, so no real backdrop blur is needed.
 */
@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(36.dp)
    Column(
        modifier = modifier
            .shadow(elevation = 24.dp, shape = shape, ambientColor = Color.Black.copy(alpha = 0.2f), spotColor = Color.Black.copy(alpha = 0.2f))
            .clip(shape)
            .background(Color.White.copy(alpha = GlassSpec.FILL_ALPHA))
            .border(width = 1.5.dp, color = Color.White.copy(alpha = GlassSpec.BORDER_ALPHA), shape = shape)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
