package com.auravox.lyrics.data

import android.content.Context
import androidx.core.content.edit
import com.auravox.lyrics.theme.LyricsTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** User preferences, persisted in SharedPreferences. */
class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("lyrics_settings", Context.MODE_PRIVATE)
    private val _syncOffsetMs = MutableStateFlow(prefs.getLong(KEY_SYNC_OFFSET, 0L).coerceIn(SYNC_OFFSET_RANGE))

    /** Positive values show each line earlier, negative values later. */
    val syncOffsetMs: StateFlow<Long> = _syncOffsetMs.asStateFlow()

    private val _theme = MutableStateFlow(LyricsTheme.byName(prefs.getString(KEY_THEME, null)))

    /** Look of both the phone and the car screens. */
    val theme: StateFlow<LyricsTheme> = _theme.asStateFlow()

    fun setTheme(value: LyricsTheme) {
        _theme.value = value
        prefs.edit { putString(KEY_THEME, value.name) }
    }

    private val _carOffsetMs = MutableStateFlow(prefs.getLong(KEY_CAR_OFFSET, DEFAULT_CAR_OFFSET_MS).coerceIn(SYNC_OFFSET_RANGE))

    /** Added to [syncOffsetMs] in the car, whose display shows each image a little later than the phone. */
    val carOffsetMs: StateFlow<Long> = _carOffsetMs.asStateFlow()

    fun setCarOffset(valueMs: Long) {
        val value = valueMs.coerceIn(SYNC_OFFSET_RANGE)
        _carOffsetMs.value = value
        prefs.edit { putLong(KEY_CAR_OFFSET, value) }
    }

    fun setSyncOffset(valueMs: Long) {
        val value = valueMs.coerceIn(SYNC_OFFSET_RANGE)
        _syncOffsetMs.value = value
        prefs.edit { putLong(KEY_SYNC_OFFSET, value) }
    }

    companion object {
        val SYNC_OFFSET_RANGE = -3_000L..3_000L
        const val DEFAULT_CAR_OFFSET_MS = 200L
        private const val KEY_CAR_OFFSET = "car_offset_ms"
        private const val KEY_THEME = "theme"
        private const val KEY_SYNC_OFFSET = "sync_offset_ms"
    }
}
