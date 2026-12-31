package com.auravox.lyrics.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.auravox.lyrics.R
import com.auravox.lyrics.theme.LyricsTheme
import com.auravox.lyrics.ui.theme.titleFamily

/** Grid of cards, each a miniature of the real screen. */
@Composable
fun ThemeDrawer(selected: LyricsTheme, onSelect: (LyricsTheme) -> Unit) {
    Column(Modifier.drawerContent(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DrawerTitle(stringResource(R.string.theme_title))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(LyricsTheme.entries) { theme -> ThemeCard(theme, theme == selected) { onSelect(theme) } }
        }
    }
}

@Composable
private fun ThemeCard(theme: LyricsTheme, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val accent = Color(theme.palette.accent)
    val outline by animateColorAsState(if (selected) accent else Color.White.copy(alpha = 0.12f), label = "outline")
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1.6f)
            .clip(shape)
            .background(Color(theme.palette.background))
            .drawBehind { drawIntoCanvas { theme.backdrop.draw(it.nativeCanvas, size.width, size.height) } }
            .border(if (selected) 2.dp else 1.dp, outline, shape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp)
    ) {
        Text(
            stringResource(theme.label),
            style = lyricStyle(theme, MaterialTheme.typography.titleLarge.copy(fontFamily = theme.titleFamily)),
            modifier = Modifier.align(Alignment.CenterStart)
        )
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.background,
                modifier = Modifier.align(Alignment.TopEnd).background(accent, CircleShape).padding(3.dp).size(16.dp)
            )
        }
    }
}
