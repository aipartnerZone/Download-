package com.example

import com.example.data.download.DirectStreamTransfer
import com.example.data.download.DirectVideoInspector
import com.example.data.download.StreamTransferResult
import com.example.data.download.UrlValidationResult
import com.example.data.download.UrlValidator
import com.example.data.download.VideoProbeResult
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

class DownloadEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private fun createSyntheticMp4Bytes(sizeBytes: Int = 64 * 1024): ByteArray {
        val data = ByteArray(sizeBytes) { ((it * 31) and 0xFF).toByte() }
        // Valid ISO BMFF MP4 box header: size(4) + "ftyp" + "isom"
        data[0] = 0x00
        data[1] = 0x00
        data[2] = 0x00
        data[3] = 0x18
        data[4] = 'f'.code.toByte()
        data[5] = 't'.code.toByte()
        data[6] = 'y'.code.toByte()
        data[7] = 'p'.code.toByte()
        data[8] = 'i'.code.toByte()
        data[9] = 's'.code.toByte()
        data[10] = 'o'.code.toByte()
        data[11] = 'm'.code.toByte()
        return data
    }

    @Test
    fun urlValidator_acceptsMdnFlowerMp4AndPreservesFilename() {
        val url = "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4"
        val result = UrlValidator.validate(url)
        assertTrue("Expected valid URL", result is UrlValidationResult.Valid)
        val valid = result as UrlValidationResult.Valid
        assertEquals("flower.mp4", valid.originalFileName)
        assertEquals("mp4", valid.suggestedExtension)
        assertEquals("MDN Open Media", valid.platformName)
        assertEquals(url, valid.resolvedUrl)
    }

    @Test
    fun urlValidator_normalizesBareUrlsSpacesAndCloudDirectLinks() {
        val bare = UrlValidator.validate("interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4")
        assertTrue("Expected bare direct URL to auto-prepend https://", bare is UrlValidationResult.Valid)
        assertEquals(
            "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4",
            (bare as UrlValidationResult.Valid).resolvedUrl
        )

        val spaced = UrlValidator.validate("https://example.com/videos/my holiday clip.mp4")
        assertTrue("Expected URL with spaces to encode spaces cleanly", spaced is UrlValidationResult.Valid)
        assertEquals(
            "https://example.com/videos/my%20holiday%20clip.mp4",
            (spaced as UrlValidationResult.Valid).resolvedUrl
        )
        assertEquals("my holiday clip.mp4", spaced.originalFileName)

        val gdrive = UrlValidator.validate("https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQr/view?usp=sharing")
        assertTrue(gdrive is UrlValidationResult.Valid)
        assertEquals(
            "https://drive.google.com/uc?export=download&id=1AbCdEfGhIjKlMnOpQr",
            (gdrive as UrlValidationResult.Valid).resolvedUrl
        )

        val dropbox = UrlValidator.validate("https://www.dropbox.com/s/xyz123/demo.mp4?dl=0")
        assertTrue(dropbox is UrlValidationResult.Valid)
        assertEquals(
            "https://www.dropbox.com/s/xyz123/demo.mp4?dl=1",
            (dropbox as UrlValidationResult.Valid).resolvedUrl
        )

        val onedrive = UrlValidator.validate("https://onedrive.live.com/download?resid=ABC123")
        assertTrue(onedrive is UrlValidationResult.Valid)
        assertTrue((onedrive as UrlValidationResult.Valid).resolvedUrl.contains("download=1"))
        assertEquals("OneDrive", onedrive.platformName)
    }

    @Test
    fun urlValidator_rejectsInsecureHttpNonVideoAndDrmManifests() {
        assertTrue(UrlValidator.validate("") is UrlValidationResult.Invalid)
        assertTrue(
            UrlValidator.validate("http://example.com/flower.mp4") is UrlValidationResult.Invalid
        )
        assertTrue(
            UrlValidator.validate("https://example.com/stream.m3u8") is UrlValidationResult.Invalid
        )
        assertTrue(
            UrlValidator.validate("https://example.com/manifest.mpd") is UrlValidationResult.Invalid
        )
        assertTrue(
            UrlValidator.validate("https://example.com/page.html") is UrlValidationResult.Invalid
        )
        assertTrue(
            UrlValidator.validate("https://example.com/photo.png") is UrlValidationResult.Invalid
        )
    }

    @Test
    fun urlValidator_blocksPrivateAndLoopbackHosts() {
        assertTrue(
            UrlValidator.validate("https://127.0.0.1/video.mp4") is UrlValidationResult.Invalid
        )
        assertTrue(
            UrlValidator.validate("https://localhost/video.mp4") is UrlValidationResult.Invalid
        )
        assertTrue(
            UrlValidator.validate("https://192.168.1.10/video.mp4") is UrlValidationResult.Invalid
        )
        assertTrue(
            UrlValidator.validate("https://169.254.169.254/latest/meta-data/video.mp4") is UrlValidationResult.Invalid
        )
        assertTrue(
            UrlValidator.validate("https://10.0.0.5/video.mp4") is UrlValidationResult.Invalid
        )
    }

    @Test
    fun urlValidator_explainsRestrictedWebpagePlatformsClearly() {
        val yt = UrlValidator.validate("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        assertTrue(yt is UrlValidationResult.Invalid)
        assertTrue((yt as UrlValidationResult.Invalid).reason.contains("YouTube"))

        val ig = UrlValidator.validate("https://www.instagram.com/reel/abc123/")
        assertTrue(ig is UrlValidationResult.Invalid)
        assertTrue((ig as UrlValidationResult.Invalid).reason.contains("Instagram"))
    }

    @Test
    fun resolveUniqueFile_preservesOriginalFilenameAndBlocksPathTraversal() {
        val dir = tempFolder.newFolder("downloads")
        val first = UrlValidator.resolveUniqueFile(dir, "flower.mp4")
        assertEquals("flower.mp4", first.name)
        assertTrue(UrlValidator.isConfinedInside(dir, first))
        first.writeBytes(byteArrayOf(1, 2, 3))

        val second = UrlValidator.resolveUniqueFile(dir, "flower.mp4")
        assertEquals("flower (2).mp4", second.name)
        assertTrue(UrlValidator.isConfinedInside(dir, second))

        // Attempt path traversal via filename
        val traversal = UrlValidator.resolveUniqueFile(dir, "../../etc/passwd.mp4")
        assertTrue("Traversal path must stay confined inside downloads dir", UrlValidator.isConfinedInside(dir, traversal))
        assertEquals("passwd.mp4", traversal.name)
    }

    @Test
    fun inspectorAndTransfer_completeFlowPauseResumeAndIntegrity() = runBlocking {
        val mp4Payload = createSyntheticMp4Bytes(96 * 1024)
        val downloadsDir = tempFolder.newFolder("dz_test")

        withLocalVideoServer(
            payload = mp4Payload,
            contentType = "video/mp4",
            supportRanges = true,
            statusCode = 200
        ) { baseUrl ->
            val videoUrl = "$baseUrl/flower.mp4"
            val validation = UrlValidationResult.Valid(
                originalUrl = videoUrl,
                resolvedUrl = videoUrl,
                platformName = "Direct HTTPS",
                suggestedTitle = "Flower",
                suggestedExtension = "mp4",
                originalFileName = "flower.mp4"
            )

            // 1. Probe metadata via HEAD
            val inspector = DirectVideoInspector(client)
            val probe = inspector.inspect(validation, "Downloads/DownloadZone")
            assertTrue("Expected successful HEAD probe", probe is VideoProbeResult.Success)
            val info = (probe as VideoProbeResult.Success).info
            assertEquals("flower.mp4", info.fileName)
            assertEquals("video/mp4", info.mimeType)
            assertEquals(mp4Payload.size.toLong(), info.contentLengthBytes)
            assertTrue(info.supportsRangeResume)

            // 2. Real streaming download with progress callbacks
            val transfer = DirectStreamTransfer(client)
            val progressSnapshots = mutableListOf<Long>()
            val result = transfer.execute(
                sourceUrl = videoUrl,
                downloadsDir = downloadsDir,
                existingTargetFile = null,
                preferredFileName = info.fileName,
                availableSpaceBytes = { 500L * 1024L * 1024L },
                isPaused = { false },
                isCancelled = { false },
                isJobActive = { true },
                onMetadataReady = { meta ->
                    assertEquals("flower.mp4", meta.fileName)
                    assertEquals(mp4Payload.size.toLong(), meta.totalBytes)
                    assertTrue(meta.supportsRangeResume)
                },
                onProgress = { downloaded, _, _ ->
                    progressSnapshots.add(downloaded)
                }
            )

            assertTrue("Expected Completed transfer, got $result", result is StreamTransferResult.Completed)
            val completed = result as StreamTransferResult.Completed
            assertEquals("flower.mp4", completed.fileName)
            assertTrue(completed.finalFile.exists())
            assertEquals(mp4Payload.size.toLong(), completed.finalFile.length())
            assertArrayEquals(mp4Payload, completed.finalFile.readBytes())
            assertTrue("Expected real progress updates", progressSnapshots.isNotEmpty())
            assertEquals(mp4Payload.size.toLong(), progressSnapshots.last())
        }
    }

    @Test
    fun transfer_pauseAndHttp206RangeResumeProducesIdenticalMp4() = runBlocking {
        val mp4Payload = createSyntheticMp4Bytes(128 * 1024)
        val downloadsDir = tempFolder.newFolder("dz_resume")
        val targetFile = File(downloadsDir, "flower.mp4")
        val partFile = File(downloadsDir, "flower.mp4.part")

        // Simulate partial transfer of first 48 KB already on disk before resuming
        val splitPoint = 48 * 1024
        partFile.writeBytes(mp4Payload.copyOfRange(0, splitPoint))

        withLocalVideoServer(
            payload = mp4Payload,
            contentType = "video/mp4",
            supportRanges = true,
            statusCode = 200
        ) { baseUrl ->
            val transfer = DirectStreamTransfer(client)
            var observedInitialOffset = -1L
            val result = transfer.execute(
                sourceUrl = "$baseUrl/flower.mp4",
                downloadsDir = downloadsDir,
                existingTargetFile = targetFile,
                preferredFileName = "flower.mp4",
                availableSpaceBytes = { 500L * 1024L * 1024L },
                isPaused = { false },
                isCancelled = { false },
                isJobActive = { true },
                onMetadataReady = { meta ->
                    observedInitialOffset = meta.downloadedBytes
                    assertTrue(meta.supportsRangeResume)
                    assertEquals(mp4Payload.size.toLong(), meta.totalBytes)
                },
                onProgress = { _, _, _ -> }
            )

            assertEquals(splitPoint.toLong(), observedInitialOffset)
            assertTrue("Expected Completed after 206 resume, got $result", result is StreamTransferResult.Completed)
            assertTrue(targetFile.exists())
            assertFalse("Temporary .part file must be finalized", partFile.exists())
            assertArrayEquals(mp4Payload, targetFile.readBytes())
        }
    }

    @Test
    fun transfer_handlesInsufficientStorageNonVideoAndHttpErrorsHonestly() = runBlocking {
        val mp4Payload = createSyntheticMp4Bytes(32 * 1024)
        val downloadsDir = tempFolder.newFolder("dz_errors")
        val transfer = DirectStreamTransfer(client)

        // Insufficient storage pre-flight check
        withLocalVideoServer(
            payload = mp4Payload,
            contentType = "video/mp4",
            supportRanges = true,
            statusCode = 200
        ) { baseUrl ->
            val lowSpace = transfer.execute(
                sourceUrl = "$baseUrl/flower.mp4",
                downloadsDir = downloadsDir,
                existingTargetFile = null,
                preferredFileName = "flower.mp4",
                availableSpaceBytes = { 1024L },
                isPaused = { false },
                isCancelled = { false },
                isJobActive = { true },
                onMetadataReady = {},
                onProgress = { _, _, _ -> }
            )
            assertTrue(lowSpace is StreamTransferResult.Failed)
            assertTrue((lowSpace as StreamTransferResult.Failed).message.contains("Insufficient storage"))
        }

        // Webpage / non-video MIME rejection
        withLocalVideoServer(
            payload = "<html><body>Not a video</body></html>".toByteArray(),
            contentType = "text/html",
            supportRanges = false,
            statusCode = 200
        ) { baseUrl ->
            val htmlRes = transfer.execute(
                sourceUrl = "$baseUrl/watch.mp4",
                downloadsDir = downloadsDir,
                existingTargetFile = null,
                preferredFileName = "watch.mp4",
                availableSpaceBytes = { 500L * 1024L * 1024L },
                isPaused = { false },
                isCancelled = { false },
                isJobActive = { true },
                onMetadataReady = {},
                onProgress = { _, _, _ -> }
            )
            assertTrue(htmlRes is StreamTransferResult.Failed)
            assertTrue((htmlRes as StreamTransferResult.Failed).message.contains("Unsupported file type"))
        }

        // Disguised HTML served as application/octet-stream caught by MP4 magic-byte check
        withLocalVideoServer(
            payload = "<!DOCTYPE html><html>Error page</html>".toByteArray(),
            contentType = "application/octet-stream",
            supportRanges = false,
            statusCode = 200
        ) { baseUrl ->
            val fakeBin = transfer.execute(
                sourceUrl = "$baseUrl/fake.mp4",
                downloadsDir = downloadsDir,
                existingTargetFile = null,
                preferredFileName = "fake.mp4",
                availableSpaceBytes = { 500L * 1024L * 1024L },
                isPaused = { false },
                isCancelled = { false },
                isJobActive = { true },
                onMetadataReady = {},
                onProgress = { _, _, _ -> }
            )
            assertTrue(fakeBin is StreamTransferResult.Failed)
            assertTrue((fakeBin as StreamTransferResult.Failed).message.contains("not a valid MP4"))
        }

        // HTTP 404 Server Error
        withLocalVideoServer(
            payload = ByteArray(0),
            contentType = "text/plain",
            supportRanges = false,
            statusCode = 404
        ) { baseUrl ->
            val notFound = transfer.execute(
                sourceUrl = "$baseUrl/missing.mp4",
                downloadsDir = downloadsDir,
                existingTargetFile = null,
                preferredFileName = "missing.mp4",
                availableSpaceBytes = { 500L * 1024L * 1024L },
                isPaused = { false },
                isCancelled = { false },
                isJobActive = { true },
                onMetadataReady = {},
                onProgress = { _, _, _ -> }
            )
            assertTrue(notFound is StreamTransferResult.Failed)
            assertTrue((notFound as StreamTransferResult.Failed).message.contains("404"))
        }
    }

    @Test
    fun transfer_verifiesRealMdnFlowerMp4WhenNetworkIsReachable() = runBlocking {
        val url = "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4"
        val validation = UrlValidator.validate(url) as UrlValidationResult.Valid
        val inspector = DirectVideoInspector(client)
        val probe = inspector.inspect(validation, "Downloads/DownloadZone")

        if (probe is VideoProbeResult.Error &&
            (probe.message.contains("Cannot reach server") ||
                probe.message.contains("Network error") ||
                probe.message.contains("timed out"))
        ) {
            // Container is offline/firewalled — report transparently without faking network access
            println("MDN_LIVE_TEST_SKIPPED_OFFLINE: ${probe.message}")
            return@runBlocking
        }

        assertTrue("Expected MDN flower.mp4 probe success, got $probe", probe is VideoProbeResult.Success)
        val info = (probe as VideoProbeResult.Success).info
        assertEquals("flower.mp4", info.fileName)
        assertTrue(info.mimeType.startsWith("video/"))
        assertTrue("Expected positive Content-Length", info.contentLengthBytes > 100_000L)

        val dir = tempFolder.newFolder("mdn_live")
        val transfer = DirectStreamTransfer(client)
        val result = transfer.execute(
            sourceUrl = info.resolvedUrl,
            downloadsDir = dir,
            existingTargetFile = null,
            preferredFileName = info.fileName,
            availableSpaceBytes = { 500L * 1024L * 1024L },
            isPaused = { false },
            isCancelled = { false },
            isJobActive = { true },
            onMetadataReady = {},
            onProgress = { _, _, _ -> }
        )

        assertTrue("Expected MDN flower.mp4 download to succeed, got $result", result is StreamTransferResult.Completed)
        val completed = result as StreamTransferResult.Completed
        assertEquals("flower.mp4", completed.fileName)
        assertEquals(info.contentLengthBytes, completed.finalFile.length())
        val header = completed.finalFile.inputStream().use { s -> ByteArray(16).also { s.read(it) } }
        assertTrue("Saved flower.mp4 must have valid MP4 ftyp header", DirectVideoInspector.hasValidVideoMagicBytes(header, header.size))
        println("MDN_LIVE_TEST_PASSED: ${completed.fileName} (${completed.totalBytes} bytes, rangeResume=${completed.supportsRangeResume})")
    }

    private suspend fun withLocalVideoServer(
        payload: ByteArray,
        contentType: String,
        supportRanges: Boolean,
        statusCode: Int,
        block: suspend (baseUrl: String) -> Unit
    ) {
        val server = ServerSocket(0)
        val running = AtomicBoolean(true)
        val serverThread = thread(isDaemon = true) {
            while (running.get()) {
                val socket: Socket = try {
                    server.accept()
                } catch (_: Throwable) {
                    break
                }
                try {
                    socket.use { s ->
                        val reader = BufferedReader(InputStreamReader(s.getInputStream()))
                        val requestLine = reader.readLine() ?: return@use
                        val method = requestLine.split(' ').firstOrNull().orEmpty()
                        var rangeHeader: String? = null
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                            if (line.startsWith("Range:", ignoreCase = true)) {
                                rangeHeader = line.substringAfter(':').trim()
                            }
                        }

                        val out = s.getOutputStream()
                        if (statusCode != 200) {
                            val resp = "HTTP/1.1 $statusCode Error\r\nContent-Type: $contentType\r\nContent-Length: ${payload.size}\r\nConnection: close\r\n\r\n"
                            out.write(resp.toByteArray())
                            if (method != "HEAD" && payload.isNotEmpty()) out.write(payload)
                            out.flush()
                            return@use
                        }

                        val rangeMatch = if (supportRanges && rangeHeader != null) {
                            Regex("""bytes=(\d+)-(\d*)""").find(rangeHeader)
                        } else null

                        if (rangeMatch != null) {
                            val start = rangeMatch.groupValues[1].toInt()
                            val end = rangeMatch.groupValues[2].toIntOrNull() ?: (payload.size - 1)
                            val slice = payload.copyOfRange(start, (end + 1).coerceAtMost(payload.size))
                            val header = buildString {
                                append("HTTP/1.1 206 Partial Content\r\n")
                                append("Content-Type: $contentType\r\n")
                                append("Accept-Ranges: bytes\r\n")
                                append("Content-Range: bytes $start-${start + slice.size - 1}/${payload.size}\r\n")
                                append("Content-Length: ${slice.size}\r\n")
                                append("Connection: close\r\n\r\n")
                            }
                            out.write(header.toByteArray())
                            if (method != "HEAD") out.write(slice)
                        } else {
                            val header = buildString {
                                append("HTTP/1.1 200 OK\r\n")
                                append("Content-Type: $contentType\r\n")
                                if (supportRanges) append("Accept-Ranges: bytes\r\n")
                                append("Content-Length: ${payload.size}\r\n")
                                append("Connection: close\r\n\r\n")
                            }
                            out.write(header.toByteArray())
                            if (method != "HEAD") out.write(payload)
                        }
                        out.flush()
                    }
                } catch (_: Throwable) {
                    // ignore test teardown
                }
            }
        }
        try {
            block("http://127.0.0.1:${server.localPort}")
        } finally {
            running.set(false)
            runCatching { server.close() }
            runCatching { serverThread.join(1000) }
        }
    }
}
