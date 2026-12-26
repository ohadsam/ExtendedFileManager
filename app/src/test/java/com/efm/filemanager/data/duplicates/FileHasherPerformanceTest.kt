package com.efm.filemanager.data.duplicates

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import kotlin.random.Random
import kotlin.system.measureNanoTime

private const val PAYLOAD_BYTES = 50 * 1024 * 1024
private const val MIN_THROUGHPUT_MB_PER_SEC = 20.0
private const val NANOS_PER_SECOND = 1_000_000_000.0
private const val BYTES_PER_MB = 1024.0 * 1024.0

/**
 * [fullHash]/[partialHash] are thin Android I/O wrappers around a pure streaming SHA-256 --
 * mocking just [Context.getContentResolver]/[ContentResolver.openInputStream] (the only two
 * Android seams either function touches) lets this run as a plain JVM test against a large
 * in-memory payload instead of needing a real device or an actual file. A generous throughput
 * floor, not a tight one -- this guards against a real regression (an accidental O(n^2) rewrite,
 * a buffer-size change that stops streaming and loads everything into memory), not CI machine
 * noise.
 */
class FileHasherPerformanceTest {
    @Test
    fun `fullHash streams a large payload well above a generous throughput floor`() {
        val payload = Random(seed = 7).nextBytes(PAYLOAD_BYTES)
        val context = contextReturning(payload)
        val uri = mockk<Uri>()

        val elapsedNanos = measureNanoTime { fullHash(context, uri) }

        val throughputMbPerSec = (PAYLOAD_BYTES / BYTES_PER_MB) / (elapsedNanos / NANOS_PER_SECOND)
        assertTrue(
            "expected at least $MIN_THROUGHPUT_MB_PER_SEC MB/s, measured $throughputMbPerSec MB/s",
            throughputMbPerSec >= MIN_THROUGHPUT_MB_PER_SEC,
        )
    }

    private fun contextReturning(payload: ByteArray): Context {
        val contentResolver = mockk<ContentResolver>()
        every { contentResolver.openInputStream(any()) } answers { ByteArrayInputStream(payload) }
        val context = mockk<Context>()
        every { context.contentResolver } returns contentResolver
        return context
    }
}
