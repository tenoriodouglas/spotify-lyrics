package com.auravox.lyrics.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.auravox.lyrics.R
import com.auravox.lyrics.data.SettingsRepository
import kotlin.math.roundToLong

private const val STEP_MS = 100L

/** Manual timing: coarse with the slider, fine with the buttons. */
@Composable
fun SyncDrawer(offsetMs: Long, onChange: (Long) -> Unit) {
    val range = SettingsRepository.SYNC_OFFSET_RANGE
    Column(
        Modifier.drawerContent().fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            DrawerTitle(stringResource(R.string.sync_title))
            TextButton(onClick = { onChange(0L) }, enabled = offsetMs != 0L) { Text(stringResource(R.string.sync_reset)) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            StepButton(Icons.Rounded.Remove, stringResource(R.string.sync_later), offsetMs > range.first) { onChange(offsetMs - STEP_MS) }
            Text(stringResource(R.string.sync_value, offsetMs / 1000f), style = MaterialTheme.typography.displaySmall)
            StepButton(Icons.Rounded.Add, stringResource(R.string.sync_earlier), offsetMs < range.last) { onChange(offsetMs + STEP_MS) }
        }
        Slider(
            value = offsetMs.toFloat(),
            onValueChange = { onChange((it / STEP_MS).roundToLong() * STEP_MS) },
            valueRange = range.first.toFloat()..range.last.toFloat()
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (label in listOf(R.string.sync_later, R.string.sync_earlier)) {
                Text(
                    stringResource(label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            stringResource(R.string.sync_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StepButton(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    FilledTonalIconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(56.dp)) {
        Icon(icon, contentDescription = label)
    }
}
