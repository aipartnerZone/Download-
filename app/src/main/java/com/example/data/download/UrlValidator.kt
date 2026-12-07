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

        val extracted = extractUrlFromSharedText(trimmed) ?: trimmed
        val uri = runCatching { URI(extracted) }.getOrNull()
            ?: return UrlValidationResult.Invalid("Invalid URL format. Check for spaces or broken characters.")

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

        val resolvedUrl = normalizeAuthorizedDirectUrl(extracted, host, uri)
        val platform = detectPlatform(host)
        val finalExt = if (ext in videoExtensions) ext else "mp4"
        val originalFileName = if (decodedSegment.isNotBlank() && !decodedSegment.equals("uc", ignoreCase = true)) {
            sanitizeOriginalFileName(decodedSegment, finalExt)
        } else {
            sanitizeOriginalFileName("${platform}_video.$finalExt", finalExt)
        }
        val title = buildReadableTitle(originalFileName, host, platform)

        return UrlValidationResult.Valid(
            originalUrl = extracted,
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
     * Keeps the original filename when available (e.g., `flower.mp4`), only adding ` (2)`, ` (3)`
     * if a file with that exact name already exists in [directory].
     */
    fun resolveUniqueFile(directory: File, preferredFileName: String): File {
        val safeName = sanitizeOriginalFileName(preferredFileName, "mp4")
        val initial = File(directory, safeName)
        if (!initial.exists()) return initial

        val base = safeName.substringBeforeLast('.')
        val ext = safeName.substringAfterLast('.', "mp4")
        var counter = 2
        while (counter < 10_000) {
            val candidate = File(directory, "$base ($counter).$ext")
            if (!candidate.exists()) return candidate
            counter++
        }
        return File(directory, "${base}_${System.currentTimeMillis()}.$ext")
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
