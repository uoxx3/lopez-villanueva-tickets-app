package lopez.villanueva.data.session

import android.content.Context
import android.util.Base64
import androidx.annotation.WorkerThread
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException

@Serializable
data class ZammadCredentials(
    val username: String,
    val password: String,
) {
    init {
        require(username.isNotBlank()) { "The Zammad username cannot be blank." }
        require(':' !in username) { "The Zammad username cannot contain a colon." }
        require(password.isNotBlank()) { "The Zammad password cannot be blank." }
    }

    fun authorizationHeader(): String {
        val credentials = "$username:$password".toByteArray(StandardCharsets.UTF_8)
        return "Basic ${Base64.encodeToString(credentials, Base64.NO_WRAP)}"
    }

    override fun toString(): String = "ZammadCredentials(username=REDACTED, password=REDACTED)"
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

    private companion object {
        const val CREDENTIALS_KEY = "zammad_credentials"
    }
}
