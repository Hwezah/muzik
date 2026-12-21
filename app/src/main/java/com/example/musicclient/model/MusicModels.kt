package com.example.musicclient.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "Single",
    val duration: String = "0:00",
    val durationSec: Long = 0L,
    val artworkUrl: String? = null,
    val coverColors: List<Color> = listOf(Color(0xFF3A3D5C), Color(0xFF1D1E2B)),
    val mood: String = "All"
)

data class LyricLine(
    val timeMs: Long,
    val text: String
)

data class StreamInfo(
    val url: String,
    val mimeType: String,
    val bitrateKbps: Int,
    val userAgent: String = "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"
)

data class AppearanceState(
    val followPhoneTheme: Boolean = false,
    val darkTheme: Boolean = true,
    val plainSurfaces: Boolean = false,
    val accentName: String = "Olive",
    val accentHex: Long = 0xFF6B7740,
    val bwPills: Boolean = true,
    val floatingTabBar: Boolean = false,
    val showNavLabels: Boolean = true
)

data class AccentSwatch(val name: String, val hex: Long) {
    val color: Color get() = Color(hex)
}

val accentSwatches = listOf(
    AccentSwatch("Crimson", 0xFF8E1C1C),
    AccentSwatch("Vermilion", 0xFFD94518),
    AccentSwatch("Amber", 0xFFC98206),
    AccentSwatch("Teal", 0xFF068D7A),
    AccentSwatch("Rust", 0xFF8F452D),
    AccentSwatch("Mauve", 0xFF946572),
    AccentSwatch("Olive", 0xFF6B7740),
    AccentSwatch("Sage", 0xFF6D8C73),
    AccentSwatch("Slate", 0xFF4D6175),
    AccentSwatch("Graphite", 0xFF676B70),
    AccentSwatch("Sand", 0xFFB8AE96),
    AccentSwatch("Cloud", 0xFFE8E8EC)
)

enum class NavTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Outlined.Home),
    EXPLORE("Explore", Icons.Outlined.Explore),
    LIBRARY("Library", Icons.Outlined.LibraryMusic)
}

val fallbackTracks = listOf(
    Track("sample_1", "Midnight Echoes", "Sora Takahashi", "Neon Rain", "3:42", 222, null, listOf(Color(0xFF3A3D5C), Color(0xFF1D1E2B)), "Late Night"),
    Track("sample_2", "Glass Horizon", "Amara K.", "Soft Concrete", "4:15", 255, null, listOf(Color(0xFF4B3D35), Color(0xFF221C19)), "Chill"),
    Track("sample_3", "Pulse Drive", "Kaito & Co.", "Velocity", "2:58", 178, null, listOf(Color(0xFF2A4747), Color(0xFF152323)), "Workout"),
    Track("sample_4", "Quiet Static", "Lina M.", "Monochrome", "3:29", 209, null, listOf(Color(0xFF45454F), Color(0xFF202026)), "Focus"),
    Track("sample_5", "Velvet Dusk", "Nairobi Sessions", "After Hours", "5:04", 304, null, listOf(Color(0xFF52343D), Color(0xFF25171B)), "Late Night"),
    Track("sample_6", "Clear Skies", "Devon Brooks", "Morning Loop", "3:18", 198, null, listOf(Color(0xFF334252), Color(0xFF182028)), "Focus"),
    Track("sample_7", "Weightless", "Sienna Vale", "Drift", "3:51", 231, null, listOf(Color(0xFF3F3B4D), Color(0xFF1E1C25)), "Chill")
)
