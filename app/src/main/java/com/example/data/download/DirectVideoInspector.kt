package com.example.data.download

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale
import javax.net.ssl.SSLException

data class RemoteVideoInfo(
    val resolvedUrl: String,
    val fileName: String,
    val mimeType: String,
    val fileTypeLabel: String,
    val contentLengthBytes: Long,
    val supportsRangeResume: Boolean,
    val destinationLabel: String,
    val previewThumbnailPath: String? = null
)

sealed class VideoProbeResult {
    data class Success(val info: RemoteVideoInfo) : VideoProbeResult()
    data class Error(val message: String) : VideoProbeResult()
}

/**
 * Performs lightweight HTTP HEAD (with Range: bytes=0-0 fallback) inspection of a direct video URL
 * to detect real Content-Type, filename, Content-Length, and byte-range resume support before
 * downloading. Pure JVM + OkHttp so it is directly unit-testable.
 */
class DirectVideoInspector(
    private val client: OkHttpClient
) {
    fun inspect(
        validation: UrlValidationResult.Valid,
        destinationLabel: String = "Downloads/DownloadZone"
    ): VideoProbeResult {
        return try {
            val headRequest = Request.Builder()
                .url(validation.resolvedUrl)
                .head()
                .header("User-Agent", USER_AGENT)
                .header("Accept", "video/*,*/*;q=0.8")
                .build()

            client.newCall(headRequest).execute().use { headResp ->
                val code = headResp.code
                if (code == 400 || code == 403 || code == 405 || code == 501) {
                    return inspectWithRangeGet(validation, destinationLabel)
                }
                val error = mapHttpError(code)
                if (error != null) {
                    return VideoProbeResult.Error(error)
                }
                val parsed = parseResponseMetadata(headResp, validation, destinationLabel)
                // Some servers omit Content-Length or Accept-Ranges on HEAD; verify with 1-byte GET
                if (parsed is VideoProbeResult.Success && parsed.info.contentLengthBytes <= 0L) {
                    val rangeCheck = inspectWithRangeGet(validation, destinationLabel)
                    if (rangeCheck is VideoProbeResult.Success) {
                        return rangeCheck
                    }
                }
                parsed
            }
        } catch (e: UnknownHostException) {
            VideoProbeResult.Error("Cannot reach server. Check the URL or your internet connection.")
        } catch (e: SocketTimeoutException) {
            VideoProbeResult.Error("Connection timed out while checking the video link.")
        } catch (e: SSLException) {
            VideoProbeResult.Error("Secure HTTPS verification failed for this server.")
        } catch (e: IOException) {
            VideoProbeResult.Error("Network error while inspecting link: ${e.localizedMessage ?: "Connection failed"}")
        } catch (t: Throwable) {
            VideoProbeResult.Error(t.localizedMessage ?: "Unable to inspect video link.")
        }
    }

    private fun inspectWithRangeGet(
        validation: UrlValidationResult.Valid,
        destinationLabel: String
    ): VideoProbeResult {
        val getRequest = Request.Builder()
            .url(validation.resolvedUrl)
            .get()
            .header("User-Agent", USER_AGENT)
            .header("Accept", "video/*,*/*;q=0.8")
            .header("Range", "bytes=0-0")
            .build()

        client.newCall(getRequest).execute().use { resp ->
            val error = mapHttpError(resp.code)
            if (error != null) {
                return VideoProbeResult.Error(error)
            }
            return parseResponseMetadata(resp, validation, destinationLabel)
        }
    }

    private fun parseResponseMetadata(
        response: Response,
        validation: UrlValidationResult.Valid,
        destinationLabel: String
    ): VideoProbeResult {
        val rawContentType = response.header("Content-Type").orEmpty().lowercase(Locale.US)
        val cleanMime = rawContentType.substringBefore(';').trim()
        val finalUrl = response.request.url.toString()

        if (!isPermittedVideoMime(cleanMime, finalUrl)) {
            val detected = cleanMime.ifBlank { "unknown content" }
            return VideoProbeResult.Error(
                "Unsupported file type ($detected). Paste a direct HTTPS MP4 or video file URL, not a webpage."
            )
        }

        val contentRangeTotal = parseTotalFromContentRange(response.header("Content-Range"))
        val headerLength = response.header("Content-Length")?.toLongOrNull() ?: -1L
        val totalBytes = when {
            contentRangeTotal > 0L -> contentRangeTotal
            response.code != 206 && headerLength > 0L -> headerLength
            else -> -1L
        }

        val acceptRanges = response.header("Accept-Ranges").orEmpty().lowercase(Locale.US)
        val supportsRange = response.code == 206 || acceptRanges.contains("bytes")

        val fileName = extractFileName(
            contentDisposition = response.header("Content-Disposition"),
            fallbackFileName = validation.originalFileName,
            mimeType = cleanMime
        )

        val effectiveMime = if (cleanMime.startsWith("video/")) cleanMime else mimeFromFileName(fileName)

        return VideoProbeResult.Success(
            RemoteVideoInfo(
                resolvedUrl = finalUrl,
                fileName = fileName,
                mimeType = effectiveMime,
                fileTypeLabel = humanReadableFileType(effectiveMime, fileName),
                contentLengthBytes = totalBytes,
                supportsRangeResume = supportsRange,
                destinationLabel = destinationLabel
            )
        )
    }

    companion object {
        const val USER_AGENT = "DownloadZoneAndroid/1.0"

        fun mapHttpError(code: Int): String? {
            if (code in 200..299) return null
            return when (code) {
                401, 403 -> "Access denied (HTTP $code). This video may be private, geo-blocked, or protected by cross-origin/server access rules."
                404 -> "Video file not found (HTTP 404). Verify the direct link is still available."
                410 -> "This video link has expired or been removed (HTTP 410)."
                429 -> "Server rate limit reached (HTTP 429). Please wait and try again."
                in 500..599 -> "Video server error (HTTP $code). Please try again later."
                else -> "Server returned HTTP $code. Unable to access this video."
            }
        }

        fun isPermittedVideoMime(mime: String, url: String): Boolean {
            if (mime.startsWith("video/")) return true
            if (mime.isBlank() || mime == "application/octet-stream" || mime == "binary/octet-stream") {
                val lower = url.lowercase(Locale.US).substringBefore('?').substringBefore('#')
                return lower.endsWith(".mp4") ||
                    lower.endsWith(".webm") ||
                    lower.endsWith(".mov") ||
                    lower.endsWith(".m4v") ||
                    lower.endsWith(".mkv") ||
                    lower.endsWith(".3gp")
            }
            return false
        }

        /**
         * Verifies ISO BMFF MP4/M4V/MOV magic header (`ftyp` at bytes 4..7) or WebM/MKV EBML
         * header (`0x1A 0x45 0xDF 0xA3`) so HTML error pages served as octet-stream are rejected.
         */
        fun hasValidVideoMagicBytes(header: ByteArray, length: Int): Boolean {
            if (length < 8) return false
            // ISO BMFF (MP4 / M4V / MOV / 3GP): bytes 4..7 == "ftyp"
            val isIsoBmff = header[4] == 'f'.code.toByte() &&
                header[5] == 't'.code.toByte() &&
                header[6] == 'y'.code.toByte() &&
                header[7] == 'p'.code.toByte()
            if (isIsoBmff) return true

            // WebM / Matroska (MKV): 0x1A 0x45 0xDF 0xA3
            val isEbml = (header[0].toInt() and 0xFF) == 0x1A &&
                (header[1].toInt() and 0xFF) == 0x45 &&
                (header[2].toInt() and 0xFF) == 0xDF &&
                (header[3].toInt() and 0xFF) == 0xA3
            if (isEbml) return true

            return false
        }

        fun parseTotalFromContentRange(header: String?): Long {
            if (header.isNullOrBlank()) return -1L
            // Example: "bytes 0-0/642843"
            val slashPart = header.substringAfter('/', "").trim()
            return slashPart.toLongOrNull() ?: -1L
        }

        fun extractFileName(
            contentDisposition: String?,
            fallbackFileName: String,
            mimeType: String
        ): String {
            if (!contentDisposition.isNullOrBlank()) {
                val utf8Match = Regex("""filename\*\s*=\s*UTF-8''([^;]+)""", RegexOption.IGNORE_CASE)
                    .find(contentDisposition)
                val quotedMatch = Regex("""filename\s*=\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
                    .find(contentDisposition)
                val plainMatch = Regex("""filename\s*=\s*([^;\s]+)""", RegexOption.IGNORE_CASE)
                    .find(contentDisposition)
                val candidate = utf8Match?.groupValues?.getOrNull(1)
                    ?: quotedMatch?.groupValues?.getOrNull(1)
                    ?: plainMatch?.groupValues?.getOrNull(1)
                if (!candidate.isNullOrBlank()) {
                    return UrlValidator.sanitizeOriginalFileName(candidate, extensionFromMime(mimeType))
                }
            }
            return UrlValidator.sanitizeOriginalFileName(fallbackFileName, extensionFromMime(mimeType))
        }

        fun extensionFromMime(mime: String): String = when (mime.lowercase(Locale.US)) {
            "video/webm" -> "webm"
            "video/quicktime" -> "mov"
            "video/x-matroska" -> "mkv"
            "video/x-m4v" -> "m4v"
            "video/3gpp" -> "3gp"
            else -> "mp4"
        }

        fun mimeFromFileName(fileName: String): String {
            return when (fileName.substringAfterLast('.', "").lowercase(Locale.US)) {
                "webm" -> "video/webm"
                "mov" -> "video/quicktime"
                "mkv" -> "video/x-matroska"
                "m4v" -> "video/x-m4v"
                "3gp" -> "video/3gpp"
                else -> "video/mp4"
            }
        }

        fun humanReadableFileType(mime: String, fileName: String): String {
            val ext = fileName.substringAfterLast('.', "").uppercase(Locale.US)
            return when {
                mime == "video/mp4" || ext == "MP4" -> "MP4 Video (video/mp4)"
                mime == "video/webm" || ext == "WEBM" -> "WebM Video (video/webm)"
                mime == "video/quicktime" || ext == "MOV" -> "MOV Video (video/quicktime)"
                mime == "video/x-matroska" || ext == "MKV" -> "MKV Video (video/x-matroska)"
                mime.startsWith("video/") -> "${ext.ifBlank { "Video" }} ($mime)"
                else -> "MP4 Video (video/mp4)"
            }
        }
    }
}
