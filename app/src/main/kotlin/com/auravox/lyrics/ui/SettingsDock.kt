package com.auravox.lyrics.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.auravox.lyrics.R
import com.auravox.lyrics.theme.LyricsTheme

private enum class Drawer { THEME, SYNC }

/** Floating capsule with the two settings; each one opens in a drawer over the lyrics. */
@Composable
fun SettingsDock(
    theme: LyricsTheme,
    syncOffsetMs: Long,
    onTheme: (LyricsTheme) -> Unit,
    onSyncOffset: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var open by rememberSaveable { mutableStateOf<Drawer?>(null) }
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        shadowElevation = 12.dp,
        modifier = modifier
    ) {
        Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            DockButton(Icons.Rounded.Palette, stringResource(R.string.theme_title)) { open = Drawer.THEME }
            DockButton(Icons.Rounded.Timer, syncLabel(syncOffsetMs)) { open = Drawer.SYNC }
        }
    }
    when (open) {
        Drawer.THEME -> SettingsDrawer(onDismiss = { open = null }) { ThemeDrawer(theme, onTheme) }
        Drawer.SYNC -> SettingsDrawer(onDismiss = { open = null }) { SyncDrawer(syncOffsetMs, onSyncOffset) }
        null -> Unit
    }
}

/** The adjustment is visible on the button only when there is one. */
@Composable
private fun syncLabel(offsetMs: Long): String =
    if (offsetMs == 0L) stringResource(R.string.sync_title) else stringResource(R.string.sync_value, offsetMs / 1000f)

@Composable
private fun DockButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, shape = CircleShape) {
        Icon(icon, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsDrawer(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        // Light enough to watch the lyrics react to the change.
        scrimColor = Color.Black.copy(alpha = 0.35f)
    ) { content() }
}

/** Common title and spacing of the drawers. */
@Composable
internal fun DrawerTitle(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) { Text(text, style = MaterialTheme.typography.titleLarge) }
}

internal fun Modifier.drawerContent(): Modifier = navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
