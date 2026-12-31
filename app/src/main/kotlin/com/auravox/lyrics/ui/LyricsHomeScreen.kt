package com.auravox.lyrics.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import com.auravox.lyrics.spotify.SpotifyError
import com.auravox.lyrics.spotify.SpotifyTrack
import com.auravox.lyrics.ui.components.SectionCard
import com.auravox.lyrics.ui.theme.LyricsColors
import kotlin.math.roundToLong

private const val SPOTIFY_PACKAGE = "com.spotify.music"
private const val OFFSET_STEP_MS = 100L

/** Phone companion: connects Spotify, previews what the car shows and adjusts the timing. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsHomeScreen(frame: LyricsFrame, syncOffsetMs: Long, onSyncOffset: (Long) -> Unit, onConnect: () -> Unit, onAuthorize: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            frame.track?.let { NowPlaying(it) }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (frame is LyricsFrame.Lines) LyricsList(frame) else StatusMessage(frame, onConnect, onAuthorize)
            }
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
private fun LyricsList(frame: LyricsFrame.Lines) {
    val list = rememberLazyListState()
    // Keeps two past lines in view above the current one.
    LaunchedEffect(frame.track.uri, frame.focus) { list.animateScrollToItem((frame.focus - 2).coerceAtLeast(0)) }
    LazyColumn(state = list, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        itemsIndexed(frame.lines) { index, line ->
            val active = !frame.synced || index == frame.focus
            Text(
                line.ifBlank { "♪" },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    active -> LyricsColors.OnSurface
                    index < frame.focus -> LyricsColors.Faded
                    else -> LyricsColors.Muted
                }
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

            is LyricsFrame.Problem -> ProblemActions(frame.error, onConnect, onAuthorize)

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
