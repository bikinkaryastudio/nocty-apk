package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.data.model.ConnectedMusicService
import com.example.data.model.ServiceConnectionState
import com.example.data.model.ServicePlaylist
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@Serializable
data class EncryptedServiceSessionPayload(
    val serviceCode: String,
    val accountLabel: String,
    val sessionCookieOrToken: String,
    val connectedAtMs: Long = System.currentTimeMillis(),
    val playlists: List<ServicePlaylist> = emptyList(),
    val refreshToken: String? = null,
    val expiresAtMs: Long = 0L,
    val authMode: String = "web_session",
    val avatarUrl: String? = null,
    val targetUrl: String? = null
)

/**
 * Hardware-backed Android Keystore AES-256-GCM encrypted local credential & session vault
 * for Spotify and YouTube Music 1-Click authentication without storing plaintext cookies.
 */
class NoctyEncryptedSessionStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        appContext.getSharedPreferences("nocty_encrypted_service_vault", Context.MODE_PRIVATE)
    }
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val KEYSTORE_ALIAS = "nocty_service_session_aes_gcm_v1"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }

    fun isHardwareVaultReady(): Boolean = runCatching { getOrCreateSecretKey() != null }.getOrDefault(false)

    fun saveSession(
        service: ConnectedMusicService,
        accountLabel: String,
        cookieOrToken: String,
        playlists: List<ServicePlaylist>,
        refreshToken: String? = null,
        expiresAtMs: Long = 0L,
        authMode: String = "web_session",
        avatarUrl: String? = null,
        targetUrl: String? = null
    ) {
        val payload = EncryptedServiceSessionPayload(
            serviceCode = service.code,
            accountLabel = accountLabel.ifBlank { "${service.title} User" },
            sessionCookieOrToken = cookieOrToken,
            connectedAtMs = System.currentTimeMillis(),
            playlists = playlists,
            refreshToken = refreshToken,
            expiresAtMs = expiresAtMs,
            authMode = authMode,
            avatarUrl = avatarUrl?.takeIf { it.isNotBlank() },
            targetUrl = targetUrl?.takeIf { it.isNotBlank() }
        )
        val encoded = json.encodeToString(payload)
        val encrypted = encryptString(encoded)
        prefs.edit().putString(keyFor(service), encrypted).apply()
    }

    fun updatePlaylists(service: ConnectedMusicService, playlists: List<ServicePlaylist>) {
        val existing = loadRawPayload(service) ?: return
        saveSession(
            service = service,
            accountLabel = existing.accountLabel,
            cookieOrToken = existing.sessionCookieOrToken,
            playlists = playlists,
            refreshToken = existing.refreshToken,
            expiresAtMs = existing.expiresAtMs,
            authMode = existing.authMode,
            avatarUrl = existing.avatarUrl,
            targetUrl = existing.targetUrl
        )
    }

    fun updateToken(
        service: ConnectedMusicService,
        newToken: String,
        refreshToken: String? = null,
        expiresAtMs: Long = 0L
    ) {
        val existing = loadRawPayload(service) ?: return
        saveSession(
            service = service,
            accountLabel = existing.accountLabel,
            cookieOrToken = newToken,
            playlists = existing.playlists,
            refreshToken = refreshToken ?: existing.refreshToken,
            expiresAtMs = expiresAtMs,
            authMode = existing.authMode,
            avatarUrl = existing.avatarUrl,
            targetUrl = existing.targetUrl
        )
    }

    fun loadSessionState(service: ConnectedMusicService): ServiceConnectionState {
        val payload = loadRawPayload(service)
            ?: return ServiceConnectionState(service = service, isConnected = false)
        return ServiceConnectionState(
            service = service,
            isConnected = true,
            accountLabel = payload.accountLabel,
            lastSyncedAtMs = payload.connectedAtMs,
            playlists = payload.playlists,
            avatarUrl = payload.avatarUrl,
            targetUrl = payload.targetUrl
        )
    }

    fun loadSessionToken(service: ConnectedMusicService): String? =
        loadRawPayload(service)?.sessionCookieOrToken

    fun loadRefreshToken(service: ConnectedMusicService): String? =
        loadRawPayload(service)?.refreshToken

    fun loadTokenExpiresAtMs(service: ConnectedMusicService): Long =
        loadRawPayload(service)?.expiresAtMs ?: 0L

    fun loadAuthMode(service: ConnectedMusicService): String =
        loadRawPayload(service)?.authMode ?: "web_session"

    fun loadAvatarUrl(service: ConnectedMusicService): String? =
        loadRawPayload(service)?.avatarUrl

    fun loadTargetUrl(service: ConnectedMusicService): String? =
        loadRawPayload(service)?.targetUrl

    fun clearSession(service: ConnectedMusicService) {
        prefs.edit().remove(keyFor(service)).apply()
    }

    private fun loadRawPayload(service: ConnectedMusicService): EncryptedServiceSessionPayload? {
        val raw = prefs.getString(keyFor(service), null) ?: return null
        val decrypted = decryptString(raw) ?: return null
        return runCatching {
            json.decodeFromString<EncryptedServiceSessionPayload>(decrypted)
        }.getOrNull()
    }

    private fun keyFor(service: ConnectedMusicService): String = "vault_${service.code}"

    private fun getOrCreateSecretKey(): SecretKey? {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encryptString(plainText: String): String {
        val key = getOrCreateSecretKey()
            ?: return "plain:" + Base64.encodeToString(plainText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val buffer = ByteBuffer.allocate(4 + iv.size + cipherBytes.size)
        buffer.putInt(iv.size)
        buffer.put(iv)
        buffer.put(cipherBytes)
        return "aes:" + Base64.encodeToString(buffer.array(), Base64.NO_WRAP)
    }

    private fun decryptString(encoded: String): String? = runCatching {
        if (encoded.startsWith("plain:")) {
            return String(Base64.decode(encoded.removePrefix("plain:"), Base64.NO_WRAP), Charsets.UTF_8)
        }
        val raw = Base64.decode(encoded.removePrefix("aes:"), Base64.NO_WRAP)
        val buffer = ByteBuffer.wrap(raw)
        val ivLen = buffer.int
        if (ivLen <= 0 || ivLen > 32) return null
        val iv = ByteArray(ivLen)
        buffer.get(iv)
        val cipherBytes = ByteArray(buffer.remaining())
        buffer.get(cipherBytes)
        val key = getOrCreateSecretKey() ?: return null
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
    }.getOrNull()
}
