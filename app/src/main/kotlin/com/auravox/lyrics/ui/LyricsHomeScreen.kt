package com.auravox.lyrics.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.auravox.lyrics.R
import com.auravox.lyrics.data.SettingsRepository
import com.auravox.lyrics.session.LyricsFrame
import com.auravox.lyrics.session.message
import com.auravox.lyrics.session.track
import com.auravox.lyrics.spotify.AppIdentity
import com.auravox.lyrics.spotify.SpotifyError
import com.auravox.lyrics.spotify.SpotifyTrack
import com.auravox.lyrics.theme.LyricsTheme
import com.auravox.lyrics.ui.components.SectionCard
import kotlin.math.roundToLong

private const val SPOTIFY_PACKAGE = "com.spotify.music"
private const val OFFSET_STEP_MS = 100L

/** Problems a wrong dashboard registration can cause. */
private val REGISTRATION_ERRORS = setOf(SpotifyError.NOT_AUTHORIZED, SpotifyError.NO_RESPONSE, SpotifyError.FAILED)

/** Phone companion: connects Spotify, previews what the car shows and adjusts the timing. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsHomeScreen(
    theme: LyricsTheme,
    frame: LyricsFrame,
    syncOffsetMs: Long,
    onTheme: (LyricsTheme) -> Unit,
    onSyncOffset: (Long) -> Unit,
    onConnect: () -> Unit,
    onAuthorize: () -> Unit
) {
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        modifier = Modifier.background(Color(theme.palette.background)).drawBehind {
            drawIntoCanvas { theme.backdrop.draw(it.nativeCanvas, size.width, size.height) }
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            frame.track?.let { NowPlaying(it) }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (frame is LyricsFrame.Lines) LyricsList(frame, theme) else StatusMessage(frame, onConnect, onAuthorize)
            }
            ThemePicker(theme, onTheme)
            SyncCard(syncOffsetMs, onSyncOffset)
            Text(
                stringResource(R.string.car_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }
    }
}

@Composable
private fun NowPlaying(track: SpotifyTrack) {
    Column {
        Text(track.title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            track.artist,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LyricsList(frame: LyricsFrame.Lines, theme: LyricsTheme) {
    val palette = theme.palette
    val list = rememberLazyListState()
    // Keeps two past lines in view above the current one.
    LaunchedEffect(frame.track.uri, frame.focus) { list.animateScrollToItem((frame.focus - 2).coerceAtLeast(0)) }
    LazyColumn(state = list, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        itemsIndexed(frame.lines) { index, line ->
            val active = !frame.synced || index == frame.focus
            Text(
                line.ifBlank { "♪" },
                style = if (active) activeStyle(theme) else MaterialTheme.typography.titleLarge,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    active -> Color.Unspecified

                    // keeps the gradient of the style
                    index < frame.focus -> Color(palette.past)

                    else -> Color(palette.upcoming)
                }
            )
        }
    }
}

/** Current line with the same gradient and glow as in the car. */
@Composable
private fun activeStyle(theme: LyricsTheme): TextStyle {
    val palette = theme.palette
    val style = MaterialTheme.typography.titleLarge
    val size = with(LocalDensity.current) { style.fontSize.toPx() }
    val shadow = theme.effect?.let { Shadow(Color(it.color), Offset(it.offset * size, it.offset * size), it.blur * size) }
    val brush = Brush.horizontalGradient(listOf(Color(palette.current), Color(palette.currentEnd ?: palette.current)))
    return style.copy(brush = brush, shadow = shadow)
}

@Composable
private fun ThemePicker(selected: LyricsTheme, onSelect: (LyricsTheme) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(LyricsTheme.entries) { theme ->
            FilterChip(
                selected = theme == selected,
                onClick = { onSelect(theme) },
                label = { Text(stringResource(theme.label)) },
                leadingIcon = { Box(Modifier.size(12.dp).background(Color(theme.palette.accent), CircleShape)) },
                colors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    }
}

@Composable
private fun StatusMessage(frame: LyricsFrame, onConnect: () -> Unit, onAuthorize: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        frame.message?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center) }
        when (frame) {
            LyricsFrame.NothingPlaying ->
                OutlinedButton(onClick = { openSpotify(context) }) { Text(stringResource(R.string.spotify_open)) }

            is LyricsFrame.Problem -> {
                ProblemActions(frame.error, onConnect, onAuthorize)
                if (frame.error in REGISTRATION_ERRORS) RegistrationDetails(frame.detail)
            }

            else -> Unit
        }
    }
}

@Composable
private fun ProblemActions(error: SpotifyError, onConnect: () -> Unit, onAuthorize: () -> Unit) {
    val context = LocalContext.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        when (error) {
            SpotifyError.NOT_INSTALLED, SpotifyError.OUTDATED ->
                Button(onClick = { openStore(context) }) { Text(stringResource(R.string.spotify_install)) }

            SpotifyError.NOT_LOGGED_IN, SpotifyError.NO_RESPONSE ->
                OutlinedButton(onClick = { openSpotify(context) }) { Text(stringResource(R.string.spotify_open)) }

            else -> Unit
        }
        when (error) {
            SpotifyError.NOT_INSTALLED -> Unit

            // A missing dashboard registration may surface as a generic failure, so offer consent there too.
            SpotifyError.NOT_AUTHORIZED, SpotifyError.NO_RESPONSE, SpotifyError.FAILED ->
                Button(onClick = onAuthorize) { Text(stringResource(R.string.spotify_authorize)) }

            else -> OutlinedButton(onClick = onConnect) { Text(stringResource(R.string.spotify_connect)) }
        }
    }
}

/** Values that must match the Spotify dashboard, selectable so they can be copied there. */
@Composable
private fun RegistrationDetails(detail: String?) {
    val context = LocalContext.current
    val identity = remember { AppIdentity.of(context) }
    SelectionContainer {
        Text(
            (listOfNotNull(detail, identity.packageName) + identity.fingerprints.map { "SHA-1 $it" }).joinToString("\n"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SyncCard(offsetMs: Long, onChange: (Long) -> Unit) {
    val range = SettingsRepository.SYNC_OFFSET_RANGE
    SectionCard(stringResource(R.string.sync_title)) {
        Text(stringResource(R.string.sync_value, offsetMs / 1000f), style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = offsetMs.toFloat(),
            onValueChange = { onChange((it / OFFSET_STEP_MS).roundToLong() * OFFSET_STEP_MS) },
            valueRange = range.first.toFloat()..range.last.toFloat()
        )
        Text(
            stringResource(R.string.sync_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun openSpotify(context: Context) {
    context.packageManager.getLaunchIntentForPackage(SPOTIFY_PACKAGE)?.let(context::startActivity) ?: openStore(context)
}

private fun openStore(context: Context) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, "market://details?id=$SPOTIFY_PACKAGE".toUri()))
    } catch (_: ActivityNotFoundException) {
        context.startActivity(Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$SPOTIFY_PACKAGE".toUri()))
    }
}
