package com.example.musicclient.data

import androidx.compose.ui.graphics.Color
import com.example.musicclient.model.LyricLine
import com.example.musicclient.model.StreamInfo
import com.example.musicclient.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class InnerTubeClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private val fallbackPalettes = listOf(
        listOf(Color(0xFF3A3D5C), Color(0xFF1D1E2B)),
        listOf(Color(0xFF4B3D35), Color(0xFF221C19)),
        listOf(Color(0xFF2A4747), Color(0xFF152323)),
        listOf(Color(0xFF45454F), Color(0xFF202026)),
        listOf(Color(0xFF52343D), Color(0xFF25171B)),
        listOf(Color(0xFF334252), Color(0xFF182028))
    )

    private fun webRemixContext(): JSONObject = JSONObject().apply {
        put("client", JSONObject().apply {
            put("clientName", "WEB_REMIX")
            put("clientVersion", "1.20250101.01.00")
            put("hl", "en")
            put("gl", "US")
        })
    }

    private data class PlayerClientProfile(
        val name: String,
        val id: String,
        val version: String,
        val userAgent: String,
        val host: String,
        val extraFields: JSONObject.() -> Unit = {}
    )

    private val playerProfiles = listOf(
        PlayerClientProfile(
            name = "ANDROID_VR",
            id = "28",
            version = "1.60.19",
            userAgent = "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
            host = "https://www.youtube.com"
        ) {
            put("deviceMake", "Oculus")
            put("deviceModel", "Quest 3")
            put("androidSdkVersion", 32)
            put("osName", "Android")
            put("osVersion", "12L")
        },
        PlayerClientProfile(
            name = "IOS",
            id = "5",
            version = "20.10.4",
            userAgent = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
            host = "https://www.youtube.com"
        ) {
            put("deviceMake", "Apple")
            put("deviceModel", "iPhone16,2")
            put("osName", "iPhone")
            put("osVersion", "18.3.2.22D82")
        },
        PlayerClientProfile(
            name = "ANDROID",
            id = "3",
            version = "20.10.38",
            userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip",
            host = "https://www.youtube.com"
        ) {
            put("androidSdkVersion", 34)
            put("osName", "Android")
            put("osVersion", "14")
        },
        PlayerClientProfile(
            name = "ANDROID_MUSIC",
            id = "21",
            version = "8.05.51",
            userAgent = "com.google.android.apps.youtube.music/8.05.51 (Linux; U; Android 14) gzip",
            host = "https://music.youtube.com"
        ) {
            put("androidSdkVersion", 34)
            put("osName", "Android")
            put("osVersion", "14")
        }
    )

    suspend fun searchSongs(query: String): Result<List<Track>> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("context", webRemixContext())
                put("query", query)
                // Song filter params for YouTube Music
                put("params", "EgWKAQIIAWoKEAMQBBAJEAoQBQ%3D%3D")
            }

            val req = Request.Builder()
                .url("https://music.youtube.com/youtubei/v1/search?prettyPrint=false")
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
                .header("Origin", "https://music.youtube.com")
                .header("Referer", "https://music.youtube.com/")
                .post(payload.toString().toRequestBody(jsonType))
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Search HTTP ${resp.code}")
                val body = resp.body?.string().orEmpty()
                parseSearchResults(body, query)
            }
        }
    }

    suspend fun resolveAudioStream(videoId: String): Result<StreamInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val reasons = mutableListOf<String>()

            for (profile in playerProfiles) {
                val clientObj = JSONObject().apply {
                    put("clientName", profile.name)
                    put("clientVersion", profile.version)
                    put("hl", "en")
                    put("gl", "US")
                    profile.extraFields(this)
                }
                val payload = JSONObject().apply {
                    put("context", JSONObject().apply { put("client", clientObj) })
                    put("videoId", videoId)
                    put("contentCheckOk", true)
                    put("racyCheckOk", true)
                }

                val req = Request.Builder()
                    .url("${profile.host}/youtubei/v1/player?prettyPrint=false")
                    .header("User-Agent", profile.userAgent)
                    .header("X-YouTube-Client-Name", profile.id)
                    .header("X-YouTube-Client-Version", profile.version)
                    .header("Origin", profile.host)
                    .post(payload.toString().toRequestBody(jsonType))
                    .build()

                val stream = runCatching {
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            reasons.add("${profile.name}: HTTP ${resp.code}")
                            return@use null
                        }
                        val root = JSONObject(resp.body?.string().orEmpty())
                        val streamingData = root.optJSONObject("streamingData")
                        if (streamingData == null) {
                            val ps = root.optJSONObject("playabilityStatus")
                            val status = ps?.optString("status").orEmpty().ifBlank { "NO_STREAM" }
                            val reason = ps?.optString("reason").orEmpty()
                            reasons.add("${profile.name}: $status" + if (reason.isNotBlank()) " ($reason)" else "")
                            return@use null
                        }

                        var bestUrl: String? = null
                        var bestMime = "audio/mp4"
                        var bestBitrate = 0

                        // 1. Prefer direct audio-only adaptive formats
                        val adaptive = streamingData.optJSONArray("adaptiveFormats") ?: JSONArray()
                        for (i in 0 until adaptive.length()) {
                            val fmt = adaptive.optJSONObject(i) ?: continue
                            val mime = fmt.optString("mimeType")
                            val url = fmt.optString("url")
                            if (mime.startsWith("audio/") && url.isNotBlank()) {
                                val bitrate = fmt.optInt("bitrate", 0)
                                if (bitrate > bestBitrate) {
                                    bestBitrate = bitrate
                                    bestUrl = url
                                    bestMime = mime.substringBefore(";")
                                }
                            }
                        }

                        // 2. Fallback to progressive formats (e.g. MP4 format 18) if no direct audio URL
                        if (bestUrl == null) {
                            val formats = streamingData.optJSONArray("formats") ?: JSONArray()
                            for (i in 0 until formats.length()) {
                                val fmt = formats.optJSONObject(i) ?: continue
                                val url = fmt.optString("url")
                                val mime = fmt.optString("mimeType").substringBefore(";").ifBlank { "video/mp4" }
                                if (url.isNotBlank()) {
                                    bestUrl = url
                                    bestMime = mime
                                    bestBitrate = fmt.optInt("bitrate", 0)
                                    break
                                }
                            }
                        }

                        // 3. Fallback to HLS manifest URL if present
                        if (bestUrl == null) {
                            val hls = streamingData.optString("hlsManifestUrl")
                            if (hls.isNotBlank()) {
                                bestUrl = hls
                                bestMime = "application/x-mpegURL"
                            }
                        }

                        if (bestUrl != null) {
                            StreamInfo(
                                url = bestUrl,
                                mimeType = bestMime,
                                bitrateKbps = bestBitrate / 1000,
                                userAgent = profile.userAgent
                            )
                        } else {
                            reasons.add("${profile.name}: cipher-protected")
                            null
                        }
                    }
                }.getOrElse { e ->
                    reasons.add("${profile.name}: ${e.message ?: "error"}")
                    null
                }

                if (stream != null) return@runCatching stream
            }

            error(reasons.joinToString(" | ").ifBlank { "No playable stream returned" })
        }
    }

    suspend fun fetchSyncedLyrics(title: String, artist: String): Result<List<LyricLine>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val qTitle = URLEncoder.encode(title, "UTF-8")
                val qArtist = URLEncoder.encode(artist, "UTF-8")
                val req = Request.Builder()
                    .url("https://lrclib.net/api/get?track_name=$qTitle&artist_name=$qArtist")
                    .header("User-Agent", "MusicClient/1.0 (Android)")
                    .get()
                    .build()

                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Lyrics not found")
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val synced = json.optString("syncedLyrics")
                    val plain = json.optString("plainLyrics")
                    when {
                        synced.isNotBlank() -> parseLrc(synced)
                        plain.isNotBlank() -> plain.lines()
                            .filter { it.isNotBlank() }
                            .mapIndexed { idx, line -> LyricLine(idx * 4000L, line.trim()) }
                        else -> emptyList()
                    }
                }
            }
        }

    private fun parseSearchResults(raw: String, moodHint: String): List<Track> {
        val root = JSONObject(raw)
        val out = mutableListOf<Track>()

        fun collectRenderers(node: Any?) {
            when (node) {
                is JSONObject -> {
                    val item = node.optJSONObject("musicResponsiveListItemRenderer")
                    if (item != null) {
                        parseItem(item, moodHint, out.size)?.let { out.add(it) }
                    }
                    val keys = node.keys()
                    while (keys.hasNext()) {
                        collectRenderers(node.opt(keys.next()))
                    }
                }
                is JSONArray -> {
                    for (i in 0 until node.length()) {
                        collectRenderers(node.opt(i))
                    }
                }
            }
        }

        collectRenderers(root)
        return out.distinctBy { it.id }
    }

    private fun parseItem(item: JSONObject, moodHint: String, index: Int): Track? {
        val videoId = item.optJSONObject("playlistItemData")?.optString("videoId")
            ?.takeIf { it.isNotBlank() }
            ?: item.optJSONObject("overlay")
                ?.optJSONObject("musicItemThumbnailOverlayRenderer")
                ?.optJSONObject("content")
                ?.optJSONObject("musicPlayButtonRenderer")
                ?.optJSONObject("playNavigationEndpoint")
                ?.optJSONObject("watchEndpoint")
                ?.optString("videoId")
                ?.takeIf { it.isNotBlank() }
            ?: return null

        val flexCols = item.optJSONArray("flexColumns") ?: return null
        val title = flexCols.optJSONObject(0)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
            ?.optJSONArray("runs")
            ?.optJSONObject(0)
            ?.optString("text")
            ?.takeIf { it.isNotBlank() }
            ?: return null

        val subtitleRuns = flexCols.optJSONObject(1)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
            ?.optJSONArray("runs")

        var artist = "Unknown artist"
        var duration = "3:30"
        if (subtitleRuns != null) {
            val parts = mutableListOf<String>()
            for (i in 0 until subtitleRuns.length()) {
                val txt = subtitleRuns.optJSONObject(i)?.optString("text")?.trim().orEmpty()
                if (txt.isNotBlank() && txt != "•" && txt != "Song" && txt != "Video") {
                    parts.add(txt)
                }
            }
            if (parts.isNotEmpty()) artist = parts.first()
            val maybeDur = parts.lastOrNull { it.contains(":") && it.length <= 7 }
            if (maybeDur != null) duration = maybeDur
        }

        val thumbs = item.optJSONObject("thumbnail")
            ?.optJSONObject("musicThumbnailRenderer")
            ?.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails")
        val artUrl = if (thumbs != null && thumbs.length() > 0) {
            thumbs.optJSONObject(thumbs.length() - 1)?.optString("url")
        } else null

        return Track(
            id = videoId,
            title = title,
            artist = artist,
            album = moodHint,
            duration = duration,
            durationSec = parseDurationSec(duration),
            artworkUrl = artUrl,
            coverColors = fallbackPalettes[index % fallbackPalettes.size],
            mood = moodHint
        )
    }

    private fun parseDurationSec(dur: String): Long {
        val parts = dur.split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> 210L
        }
    }

    private fun parseLrc(lrc: String): List<LyricLine> {
        val regex = Regex("""\[(\d+):(\d+(?:\.\d+)?)\](.*)""")
        return lrc.lines().mapNotNull { line ->
            val m = regex.matchEntire(line.trim()) ?: return@mapNotNull null
            val min = m.groupValues[1].toLongOrNull() ?: return@mapNotNull null
            val sec = m.groupValues[2].toDoubleOrNull() ?: return@mapNotNull null
            val text = m.groupValues[3].trim()
            if (text.isBlank()) null
            else LyricLine((min * 60_000L) + (sec * 1000.0).toLong(), text)
        }
    }
}
