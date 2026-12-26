package com.efm.filemanager.data.vault

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import kotlin.random.Random

/**
 * [VaultFileCrypto] needs a real Android Keystore-backed [androidx.security.crypto.MasterKey], so
 * (unlike [com.efm.filemanager.data.security.PasswordHashingTest]'s pure-JDK logic) this can only
 * run instrumented, on a real device/emulator -- see `scripts/ui-tests.sh`/`.github/workflows/ui-tests.yml`.
 * Talks to [VaultFileCrypto] directly rather than through Hilt: its constructor only needs a
 * plain [android.content.Context], so there's nothing a DI graph would add here.
 */
class VaultFileCryptoTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val crypto = VaultFileCrypto(context)

    @Test
    fun decryptedBytesMatchTheOriginalPlaintext() {
        val original = "a vaulted secret".toByteArray()
        withTempDestination { destination ->
            crypto.encrypt(ByteArrayInputStream(original), destination)
            val decrypted = crypto.decrypt(destination).use { it.readBytes() }
            assertArrayEquals(original, decrypted)
        }
    }

    @Test
    fun decryptedBytesMatchTheOriginalPlaintextAcrossMultipleEncryptionChunks() {
        // AES256_GCM_HKDF_4KB encrypts in 4KB segments -- large enough content exercises more
        // than the single-segment path the test above covers.
        val original = Random(seed = 42).nextBytes(10_000)
        withTempDestination { destination ->
            crypto.encrypt(ByteArrayInputStream(original), destination)
            val decrypted = crypto.decrypt(destination).use { it.readBytes() }
            assertArrayEquals(original, decrypted)
        }
    }

    @Test
    fun theFileOnDiskIsActuallyEncryptedNotJustCopied() {
        val original = "a vaulted secret".toByteArray()
        withTempDestination { destination ->
            crypto.encrypt(ByteArrayInputStream(original), destination)
            val rawBytesOnDisk = destination.readBytes()
            assertFalse(rawBytesOnDisk.containsSubsequence(original))
        }
    }

    /** [VaultFileCrypto.encrypt] requires [destination] not to already exist yet. */
    private fun withTempDestination(block: (File) -> Unit) {
        val destination = File.createTempFile("vault_crypto_test_", ".bin", context.cacheDir)
        destination.delete()
        try {
            block(destination)
        } finally {
            destination.delete()
        }
    }
}

private fun ByteArray.containsSubsequence(needle: ByteArray): Boolean {
    if (needle.isEmpty() || needle.size > size) return false
    return (0..size - needle.size).any { start -> needle.indices.all { i -> this[start + i] == needle[i] } }
}
