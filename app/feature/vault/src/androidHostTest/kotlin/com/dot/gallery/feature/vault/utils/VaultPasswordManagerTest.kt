package com.dot.gallery.feature.vault.utils

import com.dot.gallery.feature.vault.domain.model.VaultAuthType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class VaultPasswordManagerTest {
    private val salt = ByteArray(16) { it.toByte() }

    @Test
    fun newlyCreatedPasswordMatchesOnlyTheExactSecret() {
        val stored = VaultPasswordManager.createCredentialValue(
            secret = "profile-pass-2026",
            type = VaultAuthType.PASSWORD,
            salt = salt,
        )

        assertTrue(VaultPasswordManager.matchesStoredCredential("profile-pass-2026", stored))
        assertFalse(VaultPasswordManager.matchesStoredCredential("wrong-password", stored))
    }

    @Test
    fun pinAndPasswordCredentialTypesUseTheSameRoundTripVerifier() {
        val stored = VaultPasswordManager.createCredentialValue(
            secret = "1234",
            type = VaultAuthType.PIN,
            salt = salt,
        )

        assertTrue(VaultPasswordManager.matchesStoredCredential("1234", stored))
        assertFalse(VaultPasswordManager.matchesStoredCredential("1235", stored))
    }

    @Test
    fun legacySha256CredentialsRemainVerifiable() {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        val hash = digest.digest("legacy-pass".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val saltHex = salt.joinToString("") { "%02x".format(it) }
        val stored = "PASSWORD:$saltHex:$hash"

        assertTrue(VaultPasswordManager.matchesStoredCredential("legacy-pass", stored))
        assertFalse(VaultPasswordManager.matchesStoredCredential("not-it", stored))
    }

    @Test
    fun malformedCredentialFailsClosed() {
        assertFalse(VaultPasswordManager.matchesStoredCredential("anything", "PASSWORD:broken"))
    }
}
