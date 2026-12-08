package com.example.data.model

enum class DownloadStatus(val label: String) {
    ANALYZING("Inspecting"),
    QUEUED("Queued"),
    DOWNLOADING("Downloading"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    CANCELLED("Cancelled")
}

enum class VideoQuality(val label: String, val badge: String) {
    ORIGINAL("Original Source", "RAW"),
    Q_1080P("Full HD 1080p", "1080p"),
    Q_720P("HD 720p", "720p"),
    Q_480P("Data Saver 480p", "480p")
}

enum class LibrarySortOption(val label: String) {
    NEWEST("Newest First"),
    OLDEST("Oldest First"),
    TITLE_ASC("Title (A–Z)"),
    SIZE_DESC("Largest Size")
}

enum class ThemeMode(val label: String) {
    DARK("Futuristic Dark"),
    LIGHT("Daylight Ice"),
    SYSTEM("Follow System")
}

data class SampleVideoSource(
    val id: String,
    val title: String,
    val platform: String,
    val url: String,
    val licenseNote: String,
    val qualityHint: String
)

/**
 * Verified open-license & Creative Commons sample HTTPS MP4 videos hosted by Google Cloud Storage
 * so users can test real, genuine local downloads without risking platform ToS or DRM issues.
 */
object VerifiedOpenSamples {
    val items = listOf(
        SampleVideoSource(
            id = "mdn_flower_cc0",
            title = "flower.mp4 (MDN CC0 Test Video)",
            platform = "MDN Open Media",
            url = "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4",
            licenseNote = "CC0 Public Domain · Direct MP4 (~1.1 MB)",
            qualityHint = "MP4 Direct"
        ),
        SampleVideoSource(
            id = "mdn_flower_webm",
            title = "flower.webm (MDN CC0 WebM)",
            platform = "MDN Open Media",
            url = "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.webm",
            licenseNote = "CC0 Public Domain · Direct WebM (~590 KB)",
            qualityHint = "WebM Direct"
        ),
        SampleVideoSource(
            id = "for_bigger_blazes",
            title = "For Bigger Blazes (Open Sample)",
            platform = "Open Media",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
            licenseNote = "Public sample MP4 · ~2.4 MB",
            qualityHint = "720p MP4"
        ),
        SampleVideoSource(
            id = "for_bigger_escapes",
            title = "For Bigger Escapes (Open Sample)",
            platform = "Open Media",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
            licenseNote = "Public sample MP4 · ~2.2 MB",
            qualityHint = "720p MP4"
        ),
        SampleVideoSource(
            id = "for_bigger_joyrides",
            title = "For Bigger Joyrides (Open Sample)",
            platform = "Open Media",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoyrides.mp4",
            licenseNote = "Public sample MP4 · ~2.1 MB",
            qualityHint = "720p MP4"
        )
    )
}
