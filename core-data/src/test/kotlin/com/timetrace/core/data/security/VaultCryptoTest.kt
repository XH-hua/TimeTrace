package com.timetrace.core.data.security

import java.util.Base64
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM tests for the vault's crypto core. Nothing here touches Android: [VaultCrypto] is
 * written against `java.util.Base64` and plain JCE precisely so this can run on the JVM.
 *
 * KDF tests use 1000 iterations instead of the production 200_000 — the point is the shape of the
 * derivation, and a real work factor would add seconds to the suite for no extra signal.
 */
class VaultCryptoTest {

    private val key = ByteArray(VaultCrypto.KEY_BYTES) { (it + 1).toByte() }
    private val otherKey = ByteArray(VaultCrypto.KEY_BYTES) { (it + 2).toByte() }
    private val vaultAad = "vault".toByteArray(Charsets.UTF_8)
    private val recoveryAad = "recovery".toByteArray(Charsets.UTF_8)

    @Test
    fun sealThenOpenReturnsTheOriginalPlaintext() {
        val plain = "私密内容 secret".toByteArray(Charsets.UTF_8)
        val sealed = VaultCrypto.seal(key, plain, vaultAad)
        assertArrayEquals(plain, VaultCrypto.open(key, sealed, vaultAad))
    }

    @Test
    fun openWithTheWrongKeyReturnsNull() {
        val sealed = VaultCrypto.seal(key, "hello".toByteArray(), vaultAad)
        assertNull(VaultCrypto.open(otherKey, sealed, vaultAad))
    }

    @Test
    fun openWithADifferentAadReturnsNull() {
        val sealed = VaultCrypto.seal(key, "hello".toByteArray(), vaultAad)
        assertNull(VaultCrypto.open(key, sealed, recoveryAad))
    }

    @Test
    fun openRejectsACiphertextWithOneFlippedByte() {
        val sealed = VaultCrypto.seal(key, "hello".toByteArray(), vaultAad)
        val packed = Base64.getDecoder().decode(sealed.substring(VaultCrypto.PREFIX.length))
        packed[packed.size - 1] = (packed.last().toInt() xor 0x01).toByte()
        val tampered = VaultCrypto.PREFIX + Base64.getEncoder().encodeToString(packed)
        assertNull(VaultCrypto.open(key, tampered, vaultAad))
    }

    @Test
    fun openRejectsMalformedEnvelopesWithoutThrowing() {
        // Wrong version prefix.
        assertNull(VaultCrypto.open(key, "v2:" + Base64.getEncoder().encodeToString(ByteArray(16)), vaultAad))
        // Not Base64.
        assertNull(VaultCrypto.open(key, "v1:not base64!!", vaultAad))
        // Bare IV, no ciphertext/tag.
        assertNull(VaultCrypto.open(key, VaultCrypto.PREFIX + Base64.getEncoder().encodeToString(ByteArray(VaultCrypto.IV_BYTES)), vaultAad))
        // Empty string.
        assertNull(VaultCrypto.open(key, "", vaultAad))
    }

    @Test
    fun everySealUsesAFreshIv() {
        val first = VaultCrypto.seal(key, "same".toByteArray(), vaultAad)
        val second = VaultCrypto.seal(key, "same".toByteArray(), vaultAad)
        assertNotEquals(first, second)
        assertArrayEquals("same".toByteArray(), VaultCrypto.open(key, first, vaultAad))
        assertArrayEquals("same".toByteArray(), VaultCrypto.open(key, second, vaultAad))
    }

    @Test
    fun sealedEnvelopeCarriesTheVersionPrefix() {
        val sealed = VaultCrypto.seal(key, "hello".toByteArray(), vaultAad)
        assertTrue(sealed.startsWith(VaultCrypto.PREFIX))
    }

    @Test
    fun sealTextRoundTripsChineseAndEmoji() {
        val text = "银行密码是 1234，别忘了 🎉 emoji"
        val sealed = VaultCrypto.sealText(key, text, vaultAad)
        assertEquals(text, VaultCrypto.openText(key, sealed, vaultAad))
    }

    @Test
    fun openTextReturnsNullForATamperedEnvelope() {
        val sealed = VaultCrypto.sealText(key, "中文", vaultAad)
        assertNull(VaultCrypto.openText(otherKey, sealed, vaultAad))
    }

    @Test
    fun deriveKekIsStableForTheSameInput() {
        val salt = ByteArray(VaultCrypto.SALT_BYTES) { (it + 3).toByte() }
        val first = VaultCrypto.deriveKek("correct horse".toCharArray(), salt, 1_000)
        val second = VaultCrypto.deriveKek("correct horse".toCharArray(), salt, 1_000)
        assertArrayEquals(first, second)
        assertEquals(VaultCrypto.KEY_BYTES, first.size)
    }

    @Test
    fun deriveKekChangesWithTheSalt() {
        val saltA = ByteArray(VaultCrypto.SALT_BYTES) { (it + 3).toByte() }
        val saltB = ByteArray(VaultCrypto.SALT_BYTES) { (it + 4).toByte() }
        val a = VaultCrypto.deriveKek("same passphrase".toCharArray(), saltA, 1_000)
        val b = VaultCrypto.deriveKek("same passphrase".toCharArray(), saltB, 1_000)
        assertFalse(a.contentEquals(b))
    }

    @Test
    fun deriveKekChangesWithTheIterationCount() {
        val salt = ByteArray(VaultCrypto.SALT_BYTES) { (it + 3).toByte() }
        val a = VaultCrypto.deriveKek("same passphrase".toCharArray(), salt, 1_000)
        val b = VaultCrypto.deriveKek("same passphrase".toCharArray(), salt, 2_000)
        assertFalse(a.contentEquals(b))
    }

    @Test
    fun productionWorkFactorMatchesTheDesignDoc() {
        assertEquals(200_000, VaultCrypto.ITERATIONS)
        assertEquals(1, VaultCrypto.VERSION)
        assertEquals("v1:", VaultCrypto.PREFIX)
    }

    @Test
    fun recoveryCodeIsEightGroupsOfFourFromTheUnambiguousAlphabet() {
        val code = VaultCrypto.generateRecoveryCode()
        assertEquals(39, code.length)
        val groups = code.split('-')
        assertEquals(8, groups.size)
        assertTrue(groups.all { it.length == 4 })
        assertTrue(groups.all { group -> group.all { it in VaultCrypto.RECOVERY_ALPHABET } })
    }

    @Test
    fun recoveryAlphabetOmitsCharactersPeopleMiscopy() {
        assertFalse(VaultCrypto.RECOVERY_ALPHABET.contains('I'))
        assertFalse(VaultCrypto.RECOVERY_ALPHABET.contains('O'))
        assertFalse(VaultCrypto.RECOVERY_ALPHABET.contains('0'))
        assertFalse(VaultCrypto.RECOVERY_ALPHABET.contains('1'))
        assertEquals(32, VaultCrypto.RECOVERY_ALPHABET.length)
    }

    @Test
    fun normalizeRecoveryCodeDropsSeparatorsAndUppercases() {
        assertEquals("ABCDEFGH", VaultCrypto.normalizeRecoveryCode(" abcd-efgh "))
        assertEquals("ABCDEFGH2345", VaultCrypto.normalizeRecoveryCode("abcd efgh-2345"))
        assertEquals("ABCDEFGH", VaultCrypto.normalizeRecoveryCode("A-B-C-D-E-F-G-H"))
        assertEquals("", VaultCrypto.normalizeRecoveryCode(" --- "))
    }

    @Test
    fun normalizedRecoveryCodeMatchesTheGeneratedCodeWithoutDashes() {
        val code = VaultCrypto.generateRecoveryCode()
        assertEquals(code.replace("-", ""), VaultCrypto.normalizeRecoveryCode(code))
        assertEquals(code.replace("-", ""), VaultCrypto.normalizeRecoveryCode(code.lowercase()))
    }

    @Test
    fun wipeZeroesTheBuffer() {
        val bytes = byteArrayOf(1, 2, 3, 4)
        VaultCrypto.wipe(bytes)
        assertArrayEquals(ByteArray(4), bytes)
    }

    @Test
    fun wipeAcceptsNull() {
        VaultCrypto.wipe(null)
    }

    @Test
    fun randomBytesHasTheRequestedLengthAndCannotBeAllZero() {
        val bytes = VaultCrypto.randomBytes(32)
        assertEquals(32, bytes.size)
        assertNotNull(bytes)
        assertFalse(bytes.all { it == 0.toByte() })
    }
}
