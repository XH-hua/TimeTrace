package com.timetrace.core.data.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PassphraseExpiryTest {
    @Test fun recentPassphraseUseDoesNotExpire() {
        assertFalse(VaultRepository.isPassphraseExpired(1_000L, 1_000L + VaultRepository.PASSPHRASE_VALIDITY_MILLIS - 1L))
    }

    @Test fun expiresAt72Hours() {
        assertTrue(VaultRepository.isPassphraseExpired(1_000L, 1_000L + VaultRepository.PASSPHRASE_VALIDITY_MILLIS))
    }

    @Test fun missingPassphraseTimestampRequiresVerification() {
        assertTrue(VaultRepository.isPassphraseExpired(0L, 10_000L))
    }

    @Test fun clockMovingBackRequiresVerification() {
        assertTrue(VaultRepository.isPassphraseExpired(2_000L, 1_000L))
    }
}
