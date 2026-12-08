package com.example.data.download

import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale
import javax.net.ssl.SSLException

data class TransferStartMetadata(
    val finalFile: File,
    val fileName: String,
    val mimeType: String,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val supportsRangeResume: Boolean
)

sealed class StreamTransferResult {
    data class Completed(
        val finalFile: File,
        val fileName: String,
        val mimeType: String,
        val totalBytes: Long,
        val supportsRangeResume: Boolean
    ) : StreamTransferResult()

    data class Paused(
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : StreamTransferResult()

    data object Cancelled : StreamTransferResult()

    data class Failed(
        val message: String,
        val downloadedBytes: Long = 0L
    ) : StreamTransferResult()
}

/**
 * Pure JVM + OkHttp streaming video file downloader with:
 * - Zero full-file memory buffering (16 KB streaming chunk loop)
 * - Real byte-range resume (`Range: bytes=offset-`) when server returns 206 / Accept-Ranges: bytes
 * - Strict MIME + MP4/WebM magic-byte validation so HTML error pages never save as MP4
 * - Pre-flight storage space validation and strict post-transfer byte-length verification
 * - Atomic `.part` -> final file rename only after full verified completion
 */
class DirectStreamTransfer(
    private val client: OkHttpClient
) {
    suspend fun execute(
        sourceUrl: String,
        downloadsDir: File,
        existingTargetFile: File?,
        preferredFileName: String,
        availableSpaceBytes: () -> Long,
        isPaused: () -> Boolean,
        isCancelled: () -> Boolean,
        isJobActive: () -> Boolean,
        onMetadataReady: suspend (TransferStartMetadata) -> Unit,
        onProgress: suspend (downloadedBytes: Long, totalBytes: Long, speedBytesPerSec: Long) -> Unit
    ): StreamTransferResult {
        return try {
            val initialResult = runAttempt(
                sourceUrl = sourceUrl,
                downloadsDir = downloadsDir,
                existingTargetFile = existingTargetFile,
                preferredFileName = preferredFileName,
                allowRangeOffset = true,
                availableSpaceBytes = availableSpaceBytes,
                isPaused = isPaused,
                isCancelled = isCancelled,
                isJobActive = isJobActive,
                onMetadataReady = onMetadataReady,
                onProgress = onProgress
            )
            // If server returned HTTP 416 Range Not Satisfiable, clear partial file and retry from byte 0
            if (initialResult is RangeResetRequired) {
                initialResult.partFile.delete()
                when (
                    val retryResult = runAttempt(
                        sourceUrl = sourceUrl,
                        downloadsDir = downloadsDir,
                        existingTargetFile = existingTargetFile,
                        preferredFileName = preferredFileName,
                        allowRangeOffset = false,
                        availableSpaceBytes = availableSpaceBytes,
                        isPaused = isPaused,
                        isCancelled = isCancelled,
                        isJobActive = isJobActive,
                        onMetadataReady = onMetadataReady,
                        onProgress = onProgress
                    )
                ) {
                    is AttemptOutcome.Finished -> retryResult.result
                    is RangeResetRequired -> StreamTransferResult.Failed("Server rejected range request (HTTP 416).")
                }
            } else {
                (initialResult as AttemptOutcome.Finished).result
            }
        } catch (e: SecurityException) {
            StreamTransferResult.Failed("Storage permission error: ${e.localizedMessage ?: "Unable to write file."}")
        } catch (e: UnknownHostException) {
            StreamTransferResult.Failed("Cannot reach server. Check your internet connection and URL.")
        } catch (e: SocketTimeoutException) {
            StreamTransferResult.Failed("Download timed out while waiting for the video server.")
        } catch (e: SSLException) {
            StreamTransferResult.Failed("Secure HTTPS handshake failed with the video server.")
        } catch (e: IOException) {
            val msg = e.localizedMessage.orEmpty()
            if (msg.contains("ENOSPC", ignoreCase = true) || msg.contains("No space left", ignoreCase = true)) {
                StreamTransferResult.Failed("Insufficient storage space on device. Free up space and retry.")
            } else {
                StreamTransferResult.Failed("Network interrupted: ${msg.ifBlank { "Unable to reach video server." }}")
            }
        } catch (t: Throwable) {
            StreamTransferResult.Failed(t.localizedMessage ?: "Unexpected error while downloading video.")
        }
    }

    private sealed interface AttemptOutcome {
        data class Finished(val result: StreamTransferResult) : AttemptOutcome
    }

    private data class RangeResetRequired(val partFile: File) : AttemptOutcome

    private suspend fun runAttempt(
        sourceUrl: String,
        downloadsDir: File,
        existingTargetFile: File?,
        preferredFileName: String,
        allowRangeOffset: Boolean,
        availableSpaceBytes: () -> Long,
        isPaused: () -> Boolean,
        isCancelled: () -> Boolean,
        isJobActive: () -> Boolean,
        onMetadataReady: suspend (TransferStartMetadata) -> Unit,
        onProgress: suspend (downloadedBytes: Long, totalBytes: Long, speedBytesPerSec: Long) -> Unit
    ): AttemptOutcome {
        if (!downloadsDir.exists()) downloadsDir.mkdirs()

        val initialPartLookup = existingTargetFile?.let { File(it.parentFile, "${it.name}.part") }
        val existingOffset = if (allowRangeOffset && initialPartLookup != null && initialPartLookup.exists()) {
            initialPartLookup.length()
        } else {
            0L
        }

        val requestBuilder = Request.Builder()
            .url(sourceUrl)
            .header("User-Agent", DirectVideoInspector.USER_AGENT)
            .header("Accept", "video/*,*/*;q=0.8")
        if (existingOffset > 0L) {
            requestBuilder.header("Range", "bytes=$existingOffset-")
        }

        client.newCall(requestBuilder.build()).execute().use { response ->
            val code = response.code
            if (code == 416 && initialPartLookup != null && existingOffset > 0L) {
                return RangeResetRequired(initialPartLookup)
            }

            val httpError = DirectVideoInspector.mapHttpError(code)
            if (httpError != null) {
                return AttemptOutcome.Finished(StreamTransferResult.Failed(httpError, existingOffset))
            }

            val rawContentType = response.header("Content-Type").orEmpty().lowercase(Locale.US)
            val cleanMime = rawContentType.substringBefore(';').trim()
            val effectiveUrl = response.request.url.toString()

            // Block any redirect downgrade from secure HTTPS to cleartext HTTP
            if (sourceUrl.startsWith("https://", ignoreCase = true) &&
                !effectiveUrl.startsWith("https://", ignoreCase = true)
            ) {
                return AttemptOutcome.Finished(
                    StreamTransferResult.Failed("Blocked insecure redirect to non-HTTPS destination.")
                )
            }

            if (!DirectVideoInspector.isPermittedVideoMime(cleanMime, effectiveUrl)) {
                return AttemptOutcome.Finished(
                    StreamTransferResult.Failed(
                        "Unsupported file type (${cleanMime.ifBlank { "unknown" }}). Only direct authorized video files can be saved."
                    )
                )
            }

            val body = response.body ?: return AttemptOutcome.Finished(
                StreamTransferResult.Failed("Server returned an empty response body.")
            )

            val isResumed = code == 206 && existingOffset > 0L
            val contentLength = body.contentLength()
            val rangeTotal = DirectVideoInspector.parseTotalFromContentRange(response.header("Content-Range"))
            val totalBytes = when {
                rangeTotal > 0L -> rangeTotal
                isResumed && contentLength > 0L -> existingOffset + contentLength
                contentLength > 0L -> contentLength
                else -> -1L
            }

            val acceptRanges = response.header("Accept-Ranges").orEmpty().lowercase(Locale.US)
            val supportsRangeResume = code == 206 || acceptRanges.contains("bytes")

            val remainingNeeded = when {
                totalBytes > 0L && isResumed -> (totalBytes - existingOffset).coerceAtLeast(0L)
                totalBytes > 0L -> totalBytes
                else -> 0L
            }
            val freeSpace = availableSpaceBytes()
            if (remainingNeeded > 0L && freeSpace > 0L && freeSpace < remainingNeeded + MIN_FREE_SPACE_BUFFER_BYTES) {
                return AttemptOutcome.Finished(
                    StreamTransferResult.Failed(
                        "Insufficient storage space. Video requires ${ShareUtils.formatBytes(remainingNeeded)}, only ${ShareUtils.formatBytes(freeSpace)} available."
                    )
                )
            }

            val resolvedFileName = DirectVideoInspector.extractFileName(
                contentDisposition = response.header("Content-Disposition"),
                fallbackFileName = preferredFileName,
                mimeType = cleanMime
            )
            val finalFile = existingTargetFile
                ?.takeIf { UrlValidator.isConfinedInside(downloadsDir, it) }
                ?: UrlValidator.resolveUniqueFile(downloadsDir, resolvedFileName)
            val partFile = File(finalFile.parentFile, "${finalFile.name}.part")
            if (!UrlValidator.isConfinedInside(downloadsDir, finalFile) ||
                !UrlValidator.isConfinedInside(downloadsDir, partFile)
            ) {
                return AttemptOutcome.Finished(
                    StreamTransferResult.Failed("Blocked unsafe storage destination path.")
                )
            }
            val effectiveMime = if (cleanMime.startsWith("video/")) {
                cleanMime
            } else {
                DirectVideoInspector.mimeFromFileName(finalFile.name)
            }

            var downloadedBytes = if (isResumed) existingOffset else 0L
            onMetadataReady(
                TransferStartMetadata(
                    finalFile = finalFile,
                    fileName = finalFile.name,
                    mimeType = effectiveMime,
                    totalBytes = totalBytes,
                    downloadedBytes = downloadedBytes,
                    supportsRangeResume = supportsRangeResume
                )
            )

            val requiresMagicCheck = !isResumed && !cleanMime.startsWith("video/")
            var checkedMagic = !requiresMagicCheck
            val headerProbe = ByteArray(16)
            var headerFilled = 0

            body.byteStream().use { input ->
                FileOutputStream(partFile, isResumed).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var bytesInWindow = 0L
                    var lastUpdateNs = System.nanoTime()
                    val transferStartNs = lastUpdateNs

                    while (isJobActive()) {
                        if (isPaused() || isCancelled()) break
                        val read = input.read(buffer)
                        if (read == -1) break

                        if (!checkedMagic) {
                            val toCopy = minOf(read, headerProbe.size - headerFilled)
                            System.arraycopy(buffer, 0, headerProbe, headerFilled, toCopy)
                            headerFilled += toCopy
                            if (headerFilled >= 8) {
                                checkedMagic = true
                                if (!DirectVideoInspector.hasValidVideoMagicBytes(headerProbe, headerFilled)) {
                                    output.close()
                                    partFile.delete()
                                    return AttemptOutcome.Finished(
                                        StreamTransferResult.Failed(
                                            "Downloaded stream is not a valid MP4/video container (possibly a webpage or error response)."
                                        )
                                    )
                                }
                            }
                        }

                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        bytesInWindow += read

                        if (downloadedBytes > MAX_DOWNLOAD_SIZE_BYTES) {
                            output.close()
                            partFile.delete()
                            return AttemptOutcome.Finished(
                                StreamTransferResult.Failed(
                                    "Download exceeded maximum safe file size limit (${ShareUtils.formatBytes(MAX_DOWNLOAD_SIZE_BYTES)})."
                                )
                            )
                        }

                        val nowNs = System.nanoTime()
                        val elapsedMs = (nowNs - lastUpdateNs) / 1_000_000L
                        if (elapsedMs >= 200L) {
                            val speed = (bytesInWindow * 1000L) / elapsedMs.coerceAtLeast(1L)
                            onProgress(downloadedBytes, totalBytes, speed)
                            bytesInWindow = 0L
                            lastUpdateNs = nowNs
                        }
                    }
                    output.flush()

                    // Report final real speed/byte snapshot before completion check
                    if (!isPaused() && !isCancelled() && downloadedBytes > 0L) {
                        val totalElapsedMs = ((System.nanoTime() - transferStartNs) / 1_000_000L).coerceAtLeast(1L)
                        val avgSpeed = (downloadedBytes * 1000L) / totalElapsedMs
                        onProgress(downloadedBytes, totalBytes, avgSpeed)
                    }
                }
            }

            if (isCancelled()) {
                partFile.delete()
                return AttemptOutcome.Finished(StreamTransferResult.Cancelled)
            }
            if (isPaused()) {
                return AttemptOutcome.Finished(StreamTransferResult.Paused(downloadedBytes, totalBytes))
            }

            // Strict integrity verification — never claim success unless file is genuinely saved!
            if (!partFile.exists() || partFile.length() <= 0L) {
                partFile.delete()
                return AttemptOutcome.Finished(
                    StreamTransferResult.Failed("Download produced an empty file and was discarded.")
                )
            }
            if (totalBytes > 0L && partFile.length() < totalBytes) {
                return AttemptOutcome.Finished(
                    StreamTransferResult.Failed(
                        message = "Incomplete download (${ShareUtils.formatBytes(partFile.length())} of ${ShareUtils.formatBytes(totalBytes)} received). ${if (supportsRangeResume) "Tap Resume to continue." else "Tap Retry to restart."}",
                        downloadedBytes = partFile.length()
                    )
                )
            }

            if (finalFile.exists()) finalFile.delete()
            val finalized = partFile.renameTo(finalFile) || runCatching {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
                true
            }.getOrDefault(false)

            if (!finalized || !finalFile.exists() || finalFile.length() <= 0L) {
                return AttemptOutcome.Finished(
                    StreamTransferResult.Failed("Could not finalize downloaded video file on device storage.")
                )
            }

            return AttemptOutcome.Finished(
                StreamTransferResult.Completed(
                    finalFile = finalFile,
                    fileName = finalFile.name,
                    mimeType = effectiveMime,
                    totalBytes = finalFile.length(),
                    supportsRangeResume = supportsRangeResume
                )
            )
        }
    }

    companion object {
        private const val MIN_FREE_SPACE_BUFFER_BYTES = 5L * 1024L * 1024L
        private const val MAX_DOWNLOAD_SIZE_BYTES = 2L * 1024L * 1024L * 1024L // 2 GB safety cap
    }
}
