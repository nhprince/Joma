package com.drdisagree.teledrive.data.remote.telegram

import kotlin.io.encoding.Base64
import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.crypto.StreamCrypto
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

class CaptionTooLongException(
    val actualLength: Int,
    val maxLength: Int
) : IllegalArgumentException("Manifest caption length $actualLength exceeds limit $maxLength")

/**
 * Captions are "td1:" plus JSON, or "tde1:" plus base64 AES-GCM of it, so a leak reveals nothing
 * about encrypted files. "tdk1:" is the same, sealed with a drive's own key.
 *
 * "tde2:" / "tdk2:" additionally bind prefix, chatId, and messageId as AES-GCM AAD so captions
 * cannot be transplanted across channels or prefixes. v1 prefixes remain readable.
 */
class ManifestCodec(
    private val streamCrypto: StreamCrypto,
    private val driveKeys: DriveKeys
) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    fun encode(manifest: RemoteFileManifest, encrypt: Boolean, chatId: Long?): String {
        val fields = json.encodeToJsonElement(RemoteFileManifest.serializer(), manifest).jsonObject
        val payload = json.encodeToString(
            JsonObject.serializer(),
            ExtraFields.appendTo(fields, manifest.extra)
        )
        return if (encrypt) {
            val key = driveKeys.forEncryption(chatId)
            val prefix = if (driveKeys.usesOwnKey(chatId)) PREFIX_DRIVE_KEY else PREFIX_ENCRYPTED
            prefix + Base64.encode(
                streamCrypto.encryptBytes(key, payload.toByteArray(Charsets.UTF_8))
            )
        } else {
            PREFIX_PLAIN + payload
        }
    }

    fun encodeV2(
        manifest: RemoteFileManifest,
        encrypt: Boolean,
        chatId: Long?,
        messageId: Long? = null
    ): String {
        val fields = json.encodeToJsonElement(RemoteFileManifest.serializer(), manifest).jsonObject
        val payload = json.encodeToString(
            JsonObject.serializer(),
            ExtraFields.appendTo(fields, manifest.extra)
        )
        return if (encrypt) {
            val key = driveKeys.forEncryption(chatId)
            val prefix = if (driveKeys.usesOwnKey(chatId)) PREFIX_DRIVE_KEY_V2 else PREFIX_ENCRYPTED_V2
            val aad = manifestAad(prefix, chatId, messageId)
            prefix + Base64.encode(
                streamCrypto.encryptBytes(key, payload.toByteArray(Charsets.UTF_8), aad = aad)
            )
        } else {
            PREFIX_PLAIN + payload
        }
    }

    fun decode(caption: String, chatId: Long?, messageId: Long? = null): RemoteFileManifest? = runCatching {
        when {
            caption.startsWith(PREFIX_PLAIN) -> parse(caption.removePrefix(PREFIX_PLAIN))

            caption.startsWith(PREFIX_ENCRYPTED_V2) || caption.startsWith(PREFIX_DRIVE_KEY_V2) -> {
                val prefix = if (caption.startsWith(PREFIX_DRIVE_KEY_V2)) {
                    PREFIX_DRIVE_KEY_V2
                } else {
                    PREFIX_ENCRYPTED_V2
                }
                val key = keyFor(caption, chatId) ?: return null
                val aad = manifestAad(prefix, chatId, messageId)
                val plaintext = streamCrypto.decryptBytes(
                    key,
                    Base64.decode(caption.substringAfter(':')),
                    aad = aad
                )
                parse(String(plaintext, Charsets.UTF_8))
            }

            caption.startsWith(PREFIX_ENCRYPTED) || caption.startsWith(PREFIX_DRIVE_KEY) -> {
                val key = keyFor(caption, chatId) ?: return null
                val plaintext = streamCrypto.decryptBytes(
                    key,
                    Base64.decode(caption.substringAfter(':'))
                )
                parse(String(plaintext, Charsets.UTF_8))
            }

            else -> null
        }
    }.getOrNull()

    private fun keyFor(caption: String, chatId: Long?): ByteArray? =
        if (usesDriveKey(caption)) {
            chatId?.let(driveKeys::ownKey)
        } else {
            driveKeys.sharedKey()
        }

    private fun manifestAad(prefix: String, chatId: Long?, messageId: Long?): ByteArray =
        "$prefix${chatId ?: 0L}:${messageId ?: 0L}".toByteArray(Charsets.UTF_8)

    private fun parse(payload: String): RemoteFileManifest {
        val fields = json.parseToJsonElement(payload).jsonObject
        return json.decodeFromJsonElement(RemoteFileManifest.serializer(), fields).copy(
            extra = ExtraFields.unknownIn(fields, RemoteFileManifest.serializer().descriptor)
        )
    }

    fun encodeChecked(
        manifest: RemoteFileManifest,
        encrypt: Boolean,
        chatId: Long?,
        maxLength: Int
    ): String {
        val encoded = encode(manifest, encrypt, chatId)
        if (encoded.length > maxLength) {
            throw CaptionTooLongException(encoded.length, maxLength)
        }
        return encoded
    }

    fun isEncryptedManifest(caption: String): Boolean =
        usesSharedKey(caption) || usesDriveKey(caption)

    fun usesDriveKey(caption: String): Boolean =
        caption.startsWith(PREFIX_DRIVE_KEY) || caption.startsWith(PREFIX_DRIVE_KEY_V2)

    fun usesSharedKey(caption: String): Boolean =
        caption.startsWith(PREFIX_ENCRYPTED) || caption.startsWith(PREFIX_ENCRYPTED_V2)

    /** True when the caption is encrypted and the key backup has not been restored yet. */
    fun isLocked(caption: String, chatId: Long?): Boolean = when {
        usesDriveKey(caption) -> chatId == null || !driveKeys.hasOwnKey(chatId)
        usesSharedKey(caption) -> !driveKeys.hasSharedKey()
        else -> false
    }

    companion object {
        private const val PREFIX_PLAIN = "td1:"
        private const val PREFIX_ENCRYPTED = "tde1:"
        private const val PREFIX_DRIVE_KEY = "tdk1:"
        private const val PREFIX_ENCRYPTED_V2 = "tde2:"
        private const val PREFIX_DRIVE_KEY_V2 = "tdk2:"
    }
}
