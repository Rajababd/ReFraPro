/*
 * SPDX-FileCopyrightText: 2023-2026 IacobIacob01
 * SPDX-License-Identifier: Apache-2.0
 */

package com.dot.gallery.core.encryption

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.datastore.core.Serializer
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.emptyPreferences
import java.io.ByteArrayOutputStream
import com.dot.gallery.core.metrics.StartupTracer
import com.dot.gallery.core.logging.printDebug
import com.dot.gallery.core.logging.printWarning
import okio.buffer
import okio.sink
import okio.source
import java.io.InputStream
import java.io.OutputStream
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.yield
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock


/**
 * A [Serializer] for [Preferences] that encrypts/decrypts using AES-GCM
 * backed by Android Keystore via [MasterKey].
 *
 * File format: `[12-byte IV][ciphertext+tag]`
 *
 * Falls back to [emptyPreferences] if decryption fails (e.g. key rotation or corruption).
 */
class EncryptedPreferencesSerializer(context: Context) : Serializer<Preferences> {

    override val defaultValue: Preferences = emptyPreferences()

    // Cache the Keystore key — Keystore lookups are expensive (50-200ms each)
    // and this was being called on every single DataStore read/write.
    private val secretKey: SecretKey by lazy { StartupTracer.trace("EncryptedPrefsSerializer.keystoreInit") {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
        keyStore.load(null)
        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.getKey(KEY_ALIAS, null) as SecretKey
        } else {
            val keyGen = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE
            )
            keyGen.init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
            keyGen.generateKey()
        }
    } }

    override suspend fun readFrom(input: InputStream): Preferences {
        val span = StartupTracer.begin("EncryptedPrefsSerializer.readFrom")
        return try {
            // Android Keystore can prune an in-flight operation under heavy concurrent
            // crypto load. Serialize operations across every serializer instance in this
            // process, and retry only that transient failure with a fresh Cipher.
            cryptoMutex.withLock {
                val allBytes = input.readBytes()
                if (allBytes.isEmpty()) return@withLock defaultValue
                if (allBytes.size < GCM_IV_SIZE + GCM_TAG_SIZE_BYTES) {
                    printWarning("EncryptedPreferencesSerializer: encrypted preferences file is truncated; returning empty")
                    return@withLock defaultValue
                }

                val iv = allBytes.copyOfRange(0, GCM_IV_SIZE)
                val ciphertext = allBytes.copyOfRange(GCM_IV_SIZE, allBytes.size)

                val plainBytes = withKeystoreRetry("decrypt") {
                    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
                    cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
                    cipher.doFinal(ciphertext)
                }

                val protoSerializer = androidx.datastore.preferences.core.PreferencesSerializer
                plainBytes.inputStream().source().buffer().use { protoSerializer.readFrom(it) }
            }
        } catch (e: GeneralSecurityException) {
            printWarning("EncryptedPreferencesSerializer: decryption failed, returning empty: ${e.message}")
            defaultValue
        } catch (e: Exception) {
            printWarning("EncryptedPreferencesSerializer: read failed: ${e.message}")
            defaultValue
        } finally {
            StartupTracer.end(span)
        }
    }

    override suspend fun writeTo(t: Preferences, output: OutputStream) {
        try {
            cryptoMutex.withLock {
                val plainStream = ByteArrayOutputStream()
                plainStream.sink().buffer().use { sink -> PreferencesSerializer.writeTo(t, sink) }
                val plainBytes = plainStream.toByteArray()

                val encrypted = withKeystoreRetry("encrypt") {
                    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
                    cipher.init(Cipher.ENCRYPT_MODE, secretKey)
                    cipher.iv to cipher.doFinal(plainBytes)
                }

                output.write(encrypted.first)
                output.write(encrypted.second)
                output.flush()
                printDebug("EncryptedPreferencesSerializer: wrote ${plainBytes.size}b -> ${encrypted.first.size + encrypted.second.size}b encrypted")
            }
        } catch (e: Exception) {
            printWarning("EncryptedPreferencesSerializer: write failed: ${e.message}")
            throw e
        }
    }

    private suspend fun <T> withKeystoreRetry(operation: String, block: () -> T): T {
        repeat(KEYSTORE_RETRY_COUNT) { attempt ->
            try {
                return block()
            } catch (e: GeneralSecurityException) {
                if (!e.isPrunedKeystoreOperation() || attempt == KEYSTORE_RETRY_COUNT - 1) throw e
                printWarning("EncryptedPreferencesSerializer: transient Keystore operation pruned during $operation; retrying (${attempt + 1}/$KEYSTORE_RETRY_COUNT)")
                yield()
            }
        }
        error("Unreachable Keystore retry state")
    }

    private fun Throwable.isPrunedKeystoreOperation(): Boolean {
        var current: Throwable? = this
        while (current != null) {
            val message = current.message.orEmpty()
            if (message.contains("Invalid operation handle", ignoreCase = true) ||
                message.contains("outcome: Pruned", ignoreCase = true) ||
                message.contains("INVALID_OPERATION_HANDLE", ignoreCase = true)
            ) return true
            current = current.cause
        }
        return false
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "gallery_encrypted_prefs_key"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_SIZE = 12
        private const val GCM_TAG_BITS = 128
        private const val GCM_TAG_SIZE_BYTES = 16
        private const val KEYSTORE_RETRY_COUNT = 3

        // Companion scope also coordinates multiple serializer instances created
        // by separate DataStore owners inside the same Android process.
        private val cryptoMutex = Mutex()
    }
}
