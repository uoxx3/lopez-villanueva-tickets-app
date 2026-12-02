package lopez.villanueva.data.session

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import android.util.Log
import androidx.annotation.WorkerThread
import androidx.collection.emptyObjectList
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationException
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import lopez.villanueva.data.serialization.AppJson
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Encrypted storage for arbitrary kotlinx-serialization models and JSON values. */
class EncryptedJsonCache(context: Context) {
    private val cacheDirectory = File(context.applicationContext.filesDir, CACHE_DIRECTORY)

    init {
        if (!cacheDirectory.isDirectory && !cacheDirectory.mkdirs()) {
            throw IOException("Unable to create the encrypted data directory.")
        }
    }

    /** Stores any model supported by the supplied kotlinx.serialization serializer. */
    @WorkerThread
    @Throws(IOException::class, GeneralSecurityException::class, SerializationException::class)
    fun <T> put(
        key: String,
        value: T,
        serializer: SerializationStrategy<T>,
        expiresAtEpochMillis: Long? = null,
    ) {
        val jsonValue = AppJson.format.encodeToJsonElement(serializer, value)
        putJson(key, jsonValue, expiresAtEpochMillis)
    }

    /** Stores a dynamic JSON object, array, string, number, boolean, or null. */
    @WorkerThread
    @Throws(IOException::class, GeneralSecurityException::class, SerializationException::class)
    fun putJson(
        key: String,
        value: JsonElement,
        expiresAtEpochMillis: Long? = null,
    ) {
        synchronized(storageLock) {
            val entry = CacheEntry(key, value, expiresAtEpochMillis)
            val plaintext = AppJson.format.encodeToString(CacheEntry.serializer(), entry)
                .toByteArray(Charsets.UTF_8)
            writeEncrypted(key, encrypt(plaintext))
        }
    }

    /** Returns null for a cache miss or expired value; invalid or unreadable data throws. */
    @WorkerThread
    @Throws(IOException::class, GeneralSecurityException::class, SerializationException::class)
    fun <T> get(key: String, deserializer: DeserializationStrategy<T>): T? {
        val value = getJson(key) ?: return null
        return AppJson.format.decodeFromJsonElement(deserializer, value)
    }

    @WorkerThread
    @Throws(IOException::class, GeneralSecurityException::class, SerializationException::class)
    fun getJson(key: String): JsonElement? = synchronized(storageLock) {
        val file = fileFor(key)
        val encrypted = try {
            AtomicFile(file).openRead().use { it.readBytes() }
        } catch (_: FileNotFoundException) {
            return@synchronized null
        }

        val plaintext = decrypt(encrypted)
        val entry = AppJson.format.decodeFromString(CacheEntry.serializer(), plaintext.toString(Charsets.UTF_8))
        check(entry.key == key) { "Encrypted cache key verification failed." }
        if (entry.expiresAtEpochMillis?.let { it <= System.currentTimeMillis() } == true) {
            AtomicFile(file).delete()
            return@synchronized null
        }
        entry.value
    }

    @WorkerThread
    @Throws(IOException::class)
    fun remove(key: String) {
        synchronized(storageLock) {
            AtomicFile(fileFor(key)).delete()
        }
    }

    /** Removes every cached item and the encryption key, rendering leftover ciphertext unusable. */
    @WorkerThread
    @Throws(IOException::class, GeneralSecurityException::class)
    fun clearAll() {
        synchronized(storageLock) {
            val files = cacheDirectory.listFiles()
                ?: throw IOException("Unable to list encrypted cache files.")
            files.forEach { file ->
                if (!file.isFile || !file.delete()) {
                    throw IOException("Unable to remove an encrypted cache file.")
                }
            }
            val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
            if (keyStore.containsAlias(KEY_ALIAS)) keyStore.deleteEntry(KEY_ALIAS)
        }
    }

    private fun writeEncrypted(key: String, encrypted: ByteArray) {
        val atomicFile = AtomicFile(fileFor(key))
        var output: java.io.FileOutputStream? = null
        try {
            output = atomicFile.startWrite()
            output.write(encrypted)
            atomicFile.finishWrite(output)
        } catch (error: IOException) {
            output?.let(atomicFile::failWrite)
            throw error
        }
    }

    private fun encrypt(plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        check(iv.size == GCM_IV_LENGTH) { "Unexpected AES-GCM initialization vector size." }
        return byteArrayOf(FORMAT_VERSION) + iv + cipher.doFinal(plaintext)
    }

    private fun decrypt(envelope: ByteArray): ByteArray {
        require(envelope.size > HEADER_SIZE + GCM_TAG_SIZE_BYTES) {
            "Encrypted cache entry is truncated."
        }
        require(envelope[0] == FORMAT_VERSION) {
            "Unsupported encrypted cache format version."
        }
        val iv = envelope.copyOfRange(1, HEADER_SIZE)
        val ciphertext = envelope.copyOfRange(HEADER_SIZE, envelope.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_SIZE_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        val existingKey = keyStore.getKey(KEY_ALIAS, null)
        if (existingKey != null) {
            return existingKey as? SecretKey
                ?: throw GeneralSecurityException("The encrypted cache key is not an AES key.")
        }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(AES_KEY_SIZE_BITS)
                .build(),
        )
        return generator.generateKey()
    }

    private fun fileFor(key: String): File {
        require(key.isNotBlank()) { "Encrypted cache keys cannot be blank." }
        val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray(Charsets.UTF_8))
        val fileName = buildString(digest.size) {
            digest.forEach { byte ->
                val value = byte.toInt() and 0xff
                append(HEX_DIGITS[value ushr 4])
                append(HEX_DIGITS[value and 0x0f])
            }
        }
        return File(cacheDirectory, "$fileName.enc")
    }

    @kotlinx.serialization.Serializable
    private data class CacheEntry(
        val key: String,
        val value: JsonElement,
        val expiresAtEpochMillis: Long?,
    )

    private companion object {
        val storageLock = Any()
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val KEY_ALIAS = "lopez.villanueva.encrypted-cache.aes"
        const val CACHE_DIRECTORY = "encrypted_data"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val AES_KEY_SIZE_BITS = 256
        const val GCM_IV_LENGTH = 12
        const val GCM_TAG_SIZE_BITS = 128
        const val GCM_TAG_SIZE_BYTES = GCM_TAG_SIZE_BITS / 8
        const val HEADER_SIZE = 1 + GCM_IV_LENGTH
        const val FORMAT_VERSION: Byte = 1
        const val HEX_DIGITS = "0123456789abcdef"
    }
}
