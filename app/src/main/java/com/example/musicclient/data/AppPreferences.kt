package com.example.musicclient.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.musicclient.model.AppearanceState
import com.example.musicclient.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "music_client_prefs")

class AppPreferences(private val context: Context) {

    private object Keys {
        val FOLLOW_THEME = booleanPreferencesKey("follow_theme")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val PLAIN_SURFACES = booleanPreferencesKey("plain_surfaces")
        val ACCENT_NAME = stringPreferencesKey("accent_name")
        val ACCENT_HEX = longPreferencesKey("accent_hex")
        val BW_PILLS = booleanPreferencesKey("bw_pills")
        val FLOATING_NAV = booleanPreferencesKey("floating_nav")
        val SHOW_NAV_LABELS = booleanPreferencesKey("show_nav_labels")
        val LIKED_TRACKS_JSON = stringPreferencesKey("liked_tracks_json")
    }

    val appearanceFlow: Flow<AppearanceState> = context.dataStore.data.map { p ->
        AppearanceState(
            followPhoneTheme = p[Keys.FOLLOW_THEME] ?: false,
            darkTheme = p[Keys.DARK_THEME] ?: true,
            plainSurfaces = p[Keys.PLAIN_SURFACES] ?: false,
            accentName = p[Keys.ACCENT_NAME] ?: "Olive",
            accentHex = p[Keys.ACCENT_HEX] ?: 0xFF6B7740,
            bwPills = p[Keys.BW_PILLS] ?: true,
            floatingTabBar = p[Keys.FLOATING_NAV] ?: false,
            showNavLabels = p[Keys.SHOW_NAV_LABELS] ?: true
        )
    }

    val likedTracksFlow: Flow<List<Track>> = context.dataStore.data.map { p ->
        val raw = p[Keys.LIKED_TRACKS_JSON] ?: return@map emptyList()
        runCatching { decodeTracks(raw) }.getOrDefault(emptyList())
    }

    suspend fun saveAppearance(state: AppearanceState) {
        context.dataStore.edit { p ->
            p[Keys.FOLLOW_THEME] = state.followPhoneTheme
            p[Keys.DARK_THEME] = state.darkTheme
            p[Keys.PLAIN_SURFACES] = state.plainSurfaces
            p[Keys.ACCENT_NAME] = state.accentName
            p[Keys.ACCENT_HEX] = state.accentHex
            p[Keys.BW_PILLS] = state.bwPills
            p[Keys.FLOATING_NAV] = state.floatingTabBar
            p[Keys.SHOW_NAV_LABELS] = state.showNavLabels
        }
    }

    suspend fun saveLikedTracks(tracks: List<Track>) {
        context.dataStore.edit { p ->
            p[Keys.LIKED_TRACKS_JSON] = encodeTracks(tracks)
        }
    }

    private fun encodeTracks(tracks: List<Track>): String {
        val arr = JSONArray()
        tracks.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("artist", t.artist)
                put("album", t.album)
                put("duration", t.duration)
                put("durationSec", t.durationSec)
                put("artworkUrl", t.artworkUrl ?: "")
                put("mood", t.mood)
            })
        }
        return arr.toString()
    }

    private fun decodeTracks(raw: String): List<Track> {
        val arr = JSONArray(raw)
        val out = mutableListOf<Track>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val art = o.optString("artworkUrl").takeIf { it.isNotBlank() }
            out.add(
                Track(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    artist = o.optString("artist"),
                    album = o.optString("album", "Single"),
                    duration = o.optString("duration", "0:00"),
                    durationSec = o.optLong("durationSec", 0L),
                    artworkUrl = art,
                    coverColors = listOf(Color(0xFF3A3D5C), Color(0xFF1D1E2B)),
                    mood = o.optString("mood", "Liked")
                )
            )
        }
        return out
    }
}
