package com.lumee.browser

import com.lumee.browser.browser.BrowserDownloadManager
import com.lumee.browser.browser.DownloadSpeedCalculator
import com.sun.net.httpserver.HttpServer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.net.InetSocketAddress

class DownloadUtilsTest {

    @Test
    fun `extractFileName parses Content-Disposition filename and UTF-8 filename`() {
        assertEquals(
            "lumee-report.pdf",
            BrowserDownloadManager.extractFileName(
                url = "https://example.com/download?id=99",
                contentDisposition = "attachment; filename=\"lumee-report.pdf\"",
                mimeType = "application/pdf"
            )
        )
        assertEquals(
            "my file.zip",
            BrowserDownloadManager.extractFileName(
                url = "https://example.com/dl",
                contentDisposition = "attachment; filename*=UTF-8''my%20file.zip",
                mimeType = "application/zip"
            )
        )
    }

    @Test
    fun `sanitizeFileName strips dangerous path characters`() {
        assertEquals(
            "bad_name_file.txt",
            BrowserDownloadManager.sanitizeFileName("bad/name:file.txt")
        )
    }

    @Test
    fun `transferHttpRange supports pause and HTTP 206 partial resume`() {
        val payload = ByteArray(16 * 1024) { idx -> (idx % 251).toByte() }
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/file.bin") { exchange ->
            val rangeHeader = exchange.requestHeaders.getFirst("Range")
            exchange.responseHeaders.add("Accept-Ranges", "bytes")
            if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
                val start = rangeHeader.removePrefix("bytes=").substringBefore('-').toInt()
                val slice = payload.copyOfRange(start, payload.size)
                exchange.responseHeaders.add("Content-Range", "bytes $start-${payload.size - 1}/${payload.size}")
                exchange.sendResponseHeaders(206, slice.size.toLong())
                exchange.responseBody.use { it.write(slice) }
            } else {
                exchange.sendResponseHeaders(200, payload.size.toLong())
                exchange.responseBody.use { it.write(payload) }
            }
        }
        server.start()

        val tempFile = File.createTempFile("lumee_dl_test", ".bin")
        try {
            val url = "http://127.0.0.1:${server.address.port}/file.bin"
            val (firstBytes, supportsRange) = BrowserDownloadManager.transferHttpRange(
                urlString = url,
                outputFile = tempFile,
                resumeFrom = 0L,
                maxBytesToRead = 5000L
            )
            assertTrue(supportsRange)
            assertEquals(5000L, firstBytes)
            assertEquals(5000L, tempFile.length())

            val (totalBytes, _) = BrowserDownloadManager.transferHttpRange(
                urlString = url,
                outputFile = tempFile,
                resumeFrom = firstBytes
            )
            assertEquals(payload.size.toLong(), totalBytes)
            assertArrayEquals(payload, tempFile.readBytes())
        } finally {
            tempFile.delete()
            server.stop(0)
        }
    }

    @Test
    fun `transferHttpRange surfaces HTTP failure cleanly`() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/missing") { exchange ->
            exchange.sendResponseHeaders(404, -1)
            exchange.close()
        }
        server.start()
        val tempFile = File.createTempFile("lumee_dl_fail", ".bin")
        try {
            var threw = false
            try {
                BrowserDownloadManager.transferHttpRange(
                    urlString = "http://127.0.0.1:${server.address.port}/missing",
                    outputFile = tempFile
                )
            } catch (_: IllegalStateException) {
                threw = true
            }
            assertTrue(threw)
        } finally {
            tempFile.delete()
            server.stop(0)
        }
    }

    @Test
    fun `speed calculator measures real smoothed bytes per second, ETA, and handles unknown total size`() {
        val calc = DownloadSpeedCalculator(minSampleIntervalMs = 500L, smoothingAlpha = 0.5)
        calc.reset(initialBytes = 0L, nowMs = 1_000L)

        // Sub-interval update returns progress without noisy spike
        val early = calc.update(downloadedBytes = 250_000L, totalBytes = 10_000_000L, nowMs = 1_200L)
        assertEquals(2, early.progressPercent)

        // At +1000ms with 2,000,000 bytes -> 2,000,000 B/s smoothed
        val sample1 = calc.update(downloadedBytes = 2_000_000L, totalBytes = 10_000_000L, nowMs = 2_000L)
        assertEquals(2_000_000L, sample1.speedBytesPerSec)
        assertEquals(20, sample1.progressPercent)
        assertEquals(4L, sample1.etaSeconds)

        // Next second with 4,000,000 more bytes -> instant 4MB/s, EMA 3.0MB/s
        val sample2 = calc.update(downloadedBytes = 6_000_000L, totalBytes = 10_000_000L, nowMs = 3_000L)
        assertEquals(3_000_000L, sample2.speedBytesPerSec)
        assertEquals(60, sample2.progressPercent)

        // Unknown file size (totalBytes = -1) must NOT invent percentage or ETA
        val unknownSize = calc.update(downloadedBytes = 8_000_000L, totalBytes = -1L, nowMs = 4_000L)
        assertNull(unknownSize.progressPercent)
        assertNull(unknownSize.etaSeconds)
        assertTrue(unknownSize.speedBytesPerSec > 0L)

        // Formatting checks
        assertEquals("Waiting...", DownloadSpeedCalculator.formatSpeed(0L))
        assertEquals("800 B/s", DownloadSpeedCalculator.formatSpeed(800L))
        assertTrue(DownloadSpeedCalculator.formatSpeed(2_048L).endsWith("KB/s"))
        assertTrue(DownloadSpeedCalculator.formatSpeed(2_500_000L).endsWith("MB/s"))
        assertEquals("00:32", DownloadSpeedCalculator.formatRemainingTime(32L))
        assertEquals("1:01:05", DownloadSpeedCalculator.formatRemainingTime(3665L))
    }
}
