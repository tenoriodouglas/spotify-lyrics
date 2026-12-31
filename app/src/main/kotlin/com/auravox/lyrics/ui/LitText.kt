package com.auravox.lyrics.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.auravox.lyrics.theme.LyricsTheme
import com.auravox.lyrics.theme.NEON_GLOW
import com.auravox.lyrics.theme.backdrop.drawGlowLine

/** Text lit like in the car: halos behind, sharp letters on top and, with [marker], a glowing bar on the left. */
@Composable
fun LitText(text: String, theme: LyricsTheme, style: TextStyle, modifier: Modifier = Modifier, marker: Boolean = false) {
    val palette = theme.palette
    val size = with(LocalDensity.current) { style.fontSize.toPx() }
    val brush = Brush.horizontalGradient(listOf(Color(palette.current), Color(palette.currentEnd ?: palette.current)))
    Box(if (marker) modifier.marker(palette.glow) else modifier) {
        for (layer in NEON_GLOW) {
            val halo = Shadow(Color(palette.glow).copy(alpha = layer.alpha), blurRadius = layer.radius * size)
            // Decoration only: screen readers get the text once.
            Text(text, style = style.copy(brush = brush, shadow = halo), modifier = Modifier.clearAndSetSemantics {})
        }
        val solid = theme.shadow?.let { Shadow(Color(it.color), Offset(it.offset * size, it.offset * size), blurRadius = 0.01f) }
        Text(text, style = style.copy(brush = brush, shadow = solid))
    }
}

private fun Modifier.marker(color: Int): Modifier = drawBehind {
    val x = -10.dp.toPx()
    val inset = 5.dp.toPx()
    drawIntoCanvas { it.nativeCanvas.drawGlowLine(x, inset, x, size.height - inset, color, 2.5.dp.toPx(), 14.dp.toPx()) }
}
