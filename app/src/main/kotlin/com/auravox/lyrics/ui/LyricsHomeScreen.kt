package com.auravox.lyrics.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.auravox.lyrics.R
import com.auravox.lyrics.session.LyricsFrame
import com.auravox.lyrics.session.message
import com.auravox.lyrics.session.track
import com.auravox.lyrics.spotify.AppIdentity
import com.auravox.lyrics.spotify.SpotifyError
import com.auravox.lyrics.spotify.SpotifyTrack
import com.auravox.lyrics.theme.LyricsTheme
import com.auravox.lyrics.ui.theme.lyricFamily

private const val SPOTIFY_PACKAGE = "com.spotify.music"

/** Lets the last lines scroll clear of the floating buttons. */
private val DOCK_SPACE = 96.dp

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
        Box(Modifier.padding(padding).fillMaxSize()) {
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                frame.track?.let { NowPlaying(it) }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (frame is LyricsFrame.Lines) LyricsList(frame, theme) else StatusMessage(frame, onConnect, onAuthorize)
                }
            }
            SettingsDock(
                theme,
                syncOffsetMs,
                onTheme,
                onSyncOffset,
                Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)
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
    val style = MaterialTheme.typography.titleLarge.copy(fontFamily = theme.lyricFamily, lineHeight = 30.sp)
    // Keeps two past lines in view above the current one.
    LaunchedEffect(frame.track.uri, frame.focus) { list.animateScrollToItem((frame.focus - 2).coerceAtLeast(0)) }
    LazyColumn(
        state = list,
        contentPadding = PaddingValues(bottom = DOCK_SPACE),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().fadeBottom()
    ) {
        itemsIndexed(frame.lines) { index, line ->
            val active = !frame.synced || index == frame.focus
            Text(
                line.ifBlank { "♪" },
                style = if (active) lyricStyle(theme, style) else style,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    // Keeps the gradient of the style.
                    active -> Color.Unspecified

                    index < frame.focus -> Color(palette.past)

                    else -> Color(palette.upcoming)
                }
            )
        }
    }
}

/** Lines dissolve before reaching the floating buttons. */
private fun Modifier.fadeBottom(): Modifier = graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
    drawContent()
    val space = DOCK_SPACE.toPx()
    val mask = Brush.verticalGradient(0f to Color.Black, 0.6f to Color.Transparent, startY = size.height - space * 1.4f, endY = size.height)
    drawRect(mask, blendMode = BlendMode.DstIn)
}

/** Current line with the same gradient and glow as in the car. */
@Composable
internal fun lyricStyle(theme: LyricsTheme, style: TextStyle): TextStyle {
    val palette = theme.palette
    val size = with(LocalDensity.current) { style.fontSize.toPx() }
    val shadow = theme.effect?.let { Shadow(Color(it.color), Offset(it.offset * size, it.offset * size), it.blur * size) }
    val brush = Brush.horizontalGradient(listOf(Color(palette.current), Color(palette.currentEnd ?: palette.current)))
    return style.copy(brush = brush, shadow = shadow)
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
            LyricsFrame.NothingPlaying -> {
                OutlinedButton(onClick = { openSpotify(context) }) { Text(stringResource(R.string.spotify_open)) }
                Text(
                    stringResource(R.string.car_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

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
