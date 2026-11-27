package com.example.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class AndroidKeystoreVault(context: Context) {
  private val prefs =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun storeSecret(secretId: String, rawSecret: String): Boolean {
    val cleanId = sanitizeId(secretId)
    val trimmed = rawSecret.trim()
    if (cleanId.isEmpty() || trimmed.isEmpty()) return false
    return try {
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
      val iv = cipher.iv
      val encrypted = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
      val payload =
        Base64.encodeToString(iv, Base64.NO_WRAP) +
          ":" +
          Base64.encodeToString(encrypted, Base64.NO_WRAP)
      prefs.edit().putString(cleanId, payload).apply()
      true
    } catch (e: Exception) {
      Log.w(TAG, "Failed encrypting secret for $cleanId: ${e.message}")
      false
    }
  }

  fun readSecret(secretId: String): String? {
    val cleanId = sanitizeId(secretId)
    if (cleanId.isEmpty()) return null
    val stored = prefs.getString(cleanId, null) ?: return null
    val parts = stored.split(":", limit = 2)
    if (parts.size != 2) return null
    return try {
      val iv = Base64.decode(parts[0], Base64.NO_WRAP)
      val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
      String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    } catch (e: Exception) {
      Log.w(TAG, "Failed decrypting secret for $cleanId: ${e.message}")
      null
    }
  }

  fun deleteSecret(secretId: String) {
    val cleanId = sanitizeId(secretId)
    if (cleanId.isNotEmpty()) {
      prefs.edit().remove(cleanId).apply()
    }
  }

  fun clearAllSecrets() {
    prefs.edit().clear().apply()
  }

  private fun getOrCreateSecretKey(): SecretKey {
    val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
    val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    if (existing != null) return existing

    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
    val spec =
      KeyGenParameterSpec.Builder(
          KEY_ALIAS,
          KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
    generator.init(spec)
    return generator.generateKey()
  }

  private fun sanitizeId(id: String): String =
    id.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")

  companion object {
    private const val TAG = "KeystoreVault"
    private const val PREFS_NAME = "lwflow_encrypted_vault"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "lwflow_vault_aes_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    fun maskSecret(rawSecret: String): String {
      val trimmed = rawSecret.trim()
      if (trimmed.isEmpty()) return ""
      return if (trimmed.length <= 4) "••••" else "••••${trimmed.takeLast(4)}"
    }

    fun redactSecrets(text: String, knownSecrets: Collection<String> = emptyList()): String {
      var sanitized = text
      for (secret in knownSecrets) {
        val trimmed = secret.trim()
        if (trimmed.length >= 4) {
          sanitized = sanitized.replace(trimmed, "[REDACTED]")
        }
      }
      sanitized =
        sanitized.replace(
          Regex("(?i)(bearer\\s+|authorization:\\s*bearer\\s+|api[_-]?key[=:\\s]+)([a-zA-Z0-9_\\-\\.]{6,})"),
          "$1[REDACTED]",
        )
      return sanitized
    }
  }
}
