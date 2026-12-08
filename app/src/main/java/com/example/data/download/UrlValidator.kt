package com.example.data.download

import java.io.File
import java.net.URI
import java.net.URLDecoder
import java.util.Locale

sealed class UrlValidationResult {
    data class Valid(
        val originalUrl: String,
        val resolvedUrl: String,
        val platformName: String,
        val suggestedTitle: String,
        val suggestedExtension: String,
        val originalFileName: String
    ) : UrlValidationResult()

    data class Invalid(val reason: String) : UrlValidationResult()
}

object UrlValidator {

    private val videoExtensions = setOf("mp4", "webm", "mov", "m4v", "mkv", "3gp")
    private val blockedDrmExtensions = setOf("mpd", "m3u8", "ism", "wv")
    private val nonVideoExtensions = setOf(
        "html", "htm", "php", "asp", "aspx", "jsp",
        "jpg", "jpeg", "png", "gif", "webp", "svg", "bmp", "ico",
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
        "zip", "rar", "7z", "tar", "gz", "apk", "exe", "dmg",
        "txt", "json", "xml", "csv", "js", "css"
    )
    private val restrictedWebpageHosts = mapOf(
        "youtube.com" to "YouTube",
        "youtu.be" to "YouTube",
        "instagram.com" to "Instagram",
        "instagr.am" to "Instagram",
        "tiktok.com" to "TikTok",
        "facebook.com" to "Facebook",
        "fb.watch" to "Facebook",
        "netflix.com" to "Netflix",
        "primevideo.com" to "Prime Video"
    )

    /**
     * Extracts the first HTTPS or HTTP URL from arbitrary shared text (e.g. Android Share Intent).
     */
    fun extractUrlFromSharedText(sharedText: String?): String? {
        if (sharedText.isNullOrBlank()) return null
        val regex = Regex("""https?://[^\s<>"'()]+""", RegexOption.IGNORE_CASE)
        return regex.find(sharedText)?.value?.trimEnd('.', ',', ';', ')', ']')
    }

    fun validate(rawInput: String): UrlValidationResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return UrlValidationResult.Invalid("Paste a direct HTTPS MP4 video link first.")
        }

        val isDirectUrlWithSpaces = !trimmed.contains('\n') &&
            !trimmed.contains('\r') &&
            videoExtensions.any { ext ->
                trimmed.substringBefore('?').substringBefore('#')
                    .lowercase(Locale.US).endsWith(".$ext")
            }
        val extractedRaw = if (isDirectUrlWithSpaces) {
            trimmed
        } else {
            extractUrlFromSharedText(trimmed) ?: trimmed
        }
        val withScheme = if (!extractedRaw.contains("://") &&
            extractedRaw.contains(".") &&
            !extractedRaw.startsWith("/")
        ) {
            "https://$extractedRaw"
        } else {
            extractedRaw
        }
        val normalizedInput = withScheme.replace(" ", "%20")

        val uri = runCatching { URI(normalizedInput) }.getOrNull()
            ?: return UrlValidationResult.Invalid("Invalid URL format. Check for broken characters.")

        val scheme = uri.scheme?.lowercase(Locale.US)
        if (scheme == "http") {
            return UrlValidationResult.Invalid(
                "Insecure HTTP links are blocked. Please use a secure HTTPS direct video URL."
            )
        }
        if (scheme != "https") {
            return UrlValidationResult.Invalid(
                "Invalid link. Paste a direct HTTPS video URL (starting with https://)."
            )
        }

        val host = uri.host?.lowercase(Locale.US)
            ?.takeIf { it.isNotBlank() && it.contains(".") }
            ?: return UrlValidationResult.Invalid("Missing or invalid domain name in the video URL.")

        if (isPrivateOrLocalHost(host)) {
            return UrlValidationResult.Invalid(
                "Local or private network addresses are blocked for security. Use a public HTTPS video URL."
            )
        }

        val restrictedPlatform = restrictedWebpageHosts.entries
            .firstOrNull { (domain, _) -> host == domain || host.endsWith(".$domain") }
            ?.value
        if (restrictedPlatform != null) {
            return UrlValidationResult.Invalid(
                "$restrictedPlatform webpage links cannot be downloaded due to platform restrictions and Google Play policy. Paste a direct HTTPS video file link (.mp4, .webm, .mov) or an authorized Dropbox, Google Drive, Wikimedia, or Archive.org link."
            )
        }

        val rawPath = uri.rawPath.orEmpty()
        val lastSegment = rawPath.substringAfterLast('/', "")
        val decodedSegment = decodeSegment(lastSegment)
        val ext = decodedSegment.substringAfterLast('.', "").lowercase(Locale.US)

        if (ext in blockedDrmExtensions) {
            return UrlValidationResult.Invalid(
                "Adaptive/DRM streaming manifests (.$ext) are not supported. Download Zone only saves authorized direct video files."
            )
        }

        if (ext in nonVideoExtensions) {
            return UrlValidationResult.Invalid(
                "Unsupported file type (.$ext). Please paste a direct MP4 or video file URL."
            )
        }

        val resolvedUrl = normalizeAuthorizedDirectUrl(normalizedInput, host, uri)
        val platform = detectPlatform(host)
        val finalExt = if (ext in videoExtensions) ext else "mp4"
        val originalFileName = if (decodedSegment.isNotBlank() && !decodedSegment.equals("uc", ignoreCase = true)) {
            sanitizeOriginalFileName(decodedSegment, finalExt)
        } else {
            sanitizeOriginalFileName("${platform}_video.$finalExt", finalExt)
        }
        val title = buildReadableTitle(originalFileName, host, platform)

        return UrlValidationResult.Valid(
            originalUrl = normalizedInput,
            resolvedUrl = resolvedUrl,
            platformName = platform,
            suggestedTitle = title,
            suggestedExtension = finalExt,
            originalFileName = originalFileName
        )
    }

    private fun normalizeAuthorizedDirectUrl(url: String, host: String, uri: URI): String {
        // Dropbox authorized share link -> direct download query parameter
        if (host.endsWith("dropbox.com")) {
            val base = url.substringBefore('?')
            val existingQuery = uri.rawQuery.orEmpty()
                .split('&')
                .filter { it.isNotBlank() && !it.startsWith("dl=") }
            val newQuery = (existingQuery + "dl=1").joinToString("&")
            return "$base?$newQuery"
        }

        // Google Drive user-shared file link -> official export=download endpoint
        if (host == "drive.google.com") {
            val fileIdRegex = Regex("""/file/d/([a-zA-Z0-9_-]+)""")
            val match = fileIdRegex.find(uri.rawPath.orEmpty())
            val id = match?.groupValues?.getOrNull(1) ?: extractQueryParam(uri.rawQuery, "id")
            if (!id.isNullOrBlank()) {
                return "https://drive.google.com/uc?export=download&id=$id"
            }
        }

        // OneDrive shared file link -> direct download query parameter
        if (host.endsWith("onedrive.live.com") && !url.contains("download=1")) {
            val separator = if (url.contains("?")) "&" else "?"
            return "${url}${separator}download=1"
        }
        return url
    }

    private fun extractQueryParam(rawQuery: String?, key: String): String? {
        if (rawQuery.isNullOrBlank()) return null
        return rawQuery.split('&')
            .map { it.split('=', limit = 2) }
            .firstOrNull { it.firstOrNull() == key }
            ?.getOrNull(1)
    }

    fun detectPlatform(host: String): String {
        val h = host.lowercase(Locale.US)
        return when {
            h.contains("mdn.mozilla.net") || h.contains("mozilla.net") -> "MDN Open Media"
            h.contains("drive.google.com") -> "Google Drive"
            h.contains("dropbox.com") || h.contains("dropboxusercontent.com") -> "Dropbox"
            h.contains("onedrive.live.com") -> "OneDrive"
            h.contains("vimeo.com") || h.contains("vimeocdn.com") -> "Vimeo Creator"
            h.contains("archive.org") -> "Internet Archive"
            h.contains("wikimedia.org") -> "Wikimedia Commons"
            h.contains("commondatastorage.googleapis.com") -> "Open Media"
            else -> "Direct HTTPS"
        }
    }

    private fun decodeSegment(segment: String): String {
        return runCatching { URLDecoder.decode(segment, "UTF-8") }.getOrDefault(segment)
    }

    private fun buildReadableTitle(fileName: String, host: String, platform: String): String {
        val withoutExt = fileName.substringBeforeLast('.')
            .replace(Regex("""[_\-]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return if (withoutExt.length >= 2 && !withoutExt.equals("uc", ignoreCase = true)) {
            withoutExt.replaceFirstChar { it.uppercaseChar() }.take(72)
        } else {
            "$platform Video (${host.removePrefix("www.")})"
        }
    }

    /**
     * Preserves the original filename (e.g. `flower.mp4`) while stripping path separators and
     * unsafe filesystem characters.
     */
    fun sanitizeOriginalFileName(rawName: String, fallbackExtension: String): String {
        val decoded = decodeSegment(rawName)
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .trim()
        val rawExt = decoded.substringAfterLast('.', "").lowercase(Locale.US)
        val hasValidExt = decoded.contains('.') && rawExt in videoExtensions
        val basePart = if (hasValidExt) decoded.substringBeforeLast('.') else decoded.substringBeforeLast('.', decoded)
        val cleanBase = basePart
            .replace(Regex("""[^a-zA-Z0-9._\- ()]"""), "_")
            .replace(Regex("""\s+"""), " ")
            .trim(' ', '.', '_')
            .take(64)
            .ifBlank { "download_zone_video" }
        val cleanExt = when {
            hasValidExt -> rawExt
            fallbackExtension.lowercase(Locale.US) in videoExtensions -> fallbackExtension.lowercase(Locale.US)
            else -> "mp4"
        }
        return "$cleanBase.$cleanExt"
    }

    /**
     * Blocks loopback, link-local metadata, and private LAN hosts from user-supplied URLs.
     */
    fun isPrivateOrLocalHost(host: String): Boolean {
        val h = host.lowercase(Locale.US).trim('[', ']')
        if (h == "localhost" || h.endsWith(".localhost") || h.endsWith(".local") || h == "::1" || h == "0.0.0.0") {
            return true
        }
        val ipv4Match = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$""").matchEntire(h)
        if (ipv4Match != null) {
            val octets = ipv4Match.groupValues.drop(1).mapNotNull { it.toIntOrNull() }
            if (octets.size == 4 && octets.all { it in 0..255 }) {
                val (a, b, _, _) = octets
                if (a == 0 || a == 10 || a == 127) return true
                if (a == 169 && b == 254) return true
                if (a == 172 && b in 16..31) return true
                if (a == 192 && b == 168) return true
                if (a == 100 && b in 64..127) return true
            }
        }
        if (h.startsWith("fc") || h.startsWith("fd") || h.startsWith("fe80:")) return true
        return false
    }

    /**
     * Verifies [target] stays strictly inside [baseDir] after canonicalization (blocks path traversal).
     */
    fun isConfinedInside(baseDir: File, target: File): Boolean {
        return runCatching {
            val baseCanonical = baseDir.canonicalPath
            val targetCanonical = target.canonicalPath
            targetCanonical.startsWith(baseCanonical + File.separator)
        }.getOrDefault(false)
    }

    /**
     * Keeps the original filename when available (e.g., `flower.mp4`), only adding ` (2)`, ` (3)`
     * if a file with that exact name already exists in [directory], with strict directory confinement.
     */
    fun resolveUniqueFile(directory: File, preferredFileName: String): File {
        val safeName = sanitizeOriginalFileName(preferredFileName, "mp4")
        val initial = File(directory, safeName)
        if (!initial.exists() && isConfinedInside(directory, initial)) return initial

        val base = safeName.substringBeforeLast('.')
        val ext = safeName.substringAfterLast('.', "mp4")
        var counter = 2
        while (counter < 10_000) {
            val candidate = File(directory, "$base ($counter).$ext")
            if (!candidate.exists() && isConfinedInside(directory, candidate)) return candidate
            counter++
        }
        val fallback = File(directory, "download_zone_${System.currentTimeMillis()}.$ext")
        require(isConfinedInside(directory, fallback)) { "Resolved file path escaped target directory." }
        return fallback
    }

    fun sanitizeFileName(title: String, extension: String, uniqueId: Long): String {
        val base = title
            .replace(Regex("""[^a-zA-Z0-9._\- ]"""), "")
            .trim()
            .replace(Regex("""\s+"""), "_")
            .take(48)
            .ifBlank { "download_zone_video" }
        val cleanExt = extension.lowercase(Locale.US).takeIf { it in videoExtensions } ?: "mp4"
        return "${base}_${uniqueId}.$cleanExt"
    }
}
