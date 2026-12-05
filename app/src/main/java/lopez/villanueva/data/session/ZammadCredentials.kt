package lopez.villanueva.data.session

import android.content.Context
import android.util.Base64
import androidx.annotation.WorkerThread
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.util.UUID

data class ZammadLoginCredentials(
    val username: String,
    val password: String,
) {
    init {
        require(username.isNotBlank()) { "The Zammad username cannot be blank." }
        require(':' !in username) { "The Zammad username cannot contain a colon." }
        require(password.isNotBlank()) { "The Zammad password cannot be blank." }
    }

    fun basicAuthorizationHeader(): String {
        val credentials = "$username:$password".toByteArray(StandardCharsets.UTF_8)
        return "Basic ${Base64.encodeToString(credentials, Base64.NO_WRAP)}"
    }

    override fun toString(): String = "ZammadLoginCredentials(username=REDACTED, password=REDACTED)"
}

@Serializable
data class ZammadCredentials(
    val username: String,
    val accessToken: String? = null,
    val accessTokenName: String? = null,
    val apiBaseUrl: String? = null,
    @SerialName("password") val legacyPassword: String? = null,
) {
    init {
        require(username.isNotBlank()) { "The Zammad username cannot be blank." }
        require(':' !in username) { "The Zammad username cannot contain a colon." }
        require(!accessToken.isNullOrBlank() || !legacyPassword.isNullOrBlank()) {
            "A Zammad access token is required."
        }
    }

    fun bearerAuthorizationHeader(): String = "Bearer ${
        requireNotNull(accessToken) {
            "A Zammad access token is required."
        }
    }"

    fun withAccessToken(
        token: String,
        tokenName: String,
        apiBaseUrl: String,
    ): ZammadCredentials = ZammadCredentials(
        username = username,
        accessToken = token,
        accessTokenName = tokenName,
        apiBaseUrl = apiBaseUrl,
    )

    override fun toString(): String = "ZammadCredentials(username=REDACTED, accessToken=REDACTED)"
}

@Serializable
data class PendingZammadTokenRevocation(
    val apiBaseUrl: String,
    val accessToken: String,
    val tokenName: String,
) {
    override fun toString(): String =
        "PendingZammadTokenRevocation(apiBaseUrl=REDACTED, accessToken=REDACTED, tokenName=REDACTED)"
}

object ZammadAccessTokenName {
    const val LEGACY_APP_TOKEN_NAME = "Tickets Android"

    fun create(): String {
        val randomId = UUID.randomUUID().toString().toByteArray(StandardCharsets.UTF_8)
        val digest = MessageDigest.getInstance("SHA-256").digest(randomId)
        val hex = buildString(digest.size * 2) {
            digest.forEach { byte ->
                val value = byte.toInt() and 0xff
                append(HEX_DIGITS[value ushr 4])
                append(HEX_DIGITS[value and 0x0f])
            }
        }
        return "app-android-$hex"
    }

    private const val HEX_DIGITS = "0123456789abcdef"
}

class EncryptedZammadCredentialsStore(context: Context) {
    private val cache = EncryptedJsonCache(context)

    @WorkerThread
    @Throws(IOException::class, GeneralSecurityException::class, SerializationException::class)
    fun save(credentials: ZammadCredentials) {
        cache.put(CREDENTIALS_KEY, credentials, ZammadCredentials.serializer())
    }

    @WorkerThread
    @Throws(IOException::class, GeneralSecurityException::class, SerializationException::class)
    fun load(): ZammadCredentials? = cache.get(CREDENTIALS_KEY, ZammadCredentials.serializer())

    @WorkerThread
    @Throws(IOException::class)
    fun clear() {
        cache.remove(CREDENTIALS_KEY)
    }

    @WorkerThread
    @Throws(IOException::class, GeneralSecurityException::class, SerializationException::class)
    fun enqueueTokenRevocation(revocation: PendingZammadTokenRevocation) {
        synchronized(PENDING_REVOCATION_LOCK) {
            val pending = cache.get(
                PENDING_REVOCATIONS_KEY,
                ListSerializer(PendingZammadTokenRevocation.serializer())
            )
                .orEmpty()
            cache.put(
                PENDING_REVOCATIONS_KEY,
                (pending.filterNot { it.apiBaseUrl == revocation.apiBaseUrl && it.tokenName == revocation.tokenName } + revocation),
                ListSerializer(PendingZammadTokenRevocation.serializer()),
            )
        }
    }

    @WorkerThread
    @Throws(IOException::class, GeneralSecurityException::class, SerializationException::class)
    fun pendingTokenRevocations(): List<PendingZammadTokenRevocation> =
        synchronized(PENDING_REVOCATION_LOCK) {
            cache.get(
                PENDING_REVOCATIONS_KEY,
                ListSerializer(PendingZammadTokenRevocation.serializer())
            ).orEmpty()
        }

    @WorkerThread
    @Throws(IOException::class, GeneralSecurityException::class, SerializationException::class)
    fun completeTokenRevocation(revocation: PendingZammadTokenRevocation) {
        synchronized(PENDING_REVOCATION_LOCK) {
            val remaining = cache.get(
                PENDING_REVOCATIONS_KEY,
                ListSerializer(PendingZammadTokenRevocation.serializer())
            )
                .orEmpty()
                .filterNot { it == revocation }
            if (remaining.isEmpty()) cache.remove(PENDING_REVOCATIONS_KEY)
            else cache.put(
                PENDING_REVOCATIONS_KEY,
                remaining,
                ListSerializer(PendingZammadTokenRevocation.serializer())
            )
        }
    }

    private companion object {
        val PENDING_REVOCATION_LOCK = Any()
        const val CREDENTIALS_KEY = "zammad_credentials"
        const val PENDING_REVOCATIONS_KEY = "zammad_pending_token_revocations"
    }
}
