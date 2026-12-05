package lopez.villanueva.data.session

import android.content.Context
import androidx.annotation.WorkerThread
import kotlinx.serialization.SerializationException
import java.io.IOException
import java.security.GeneralSecurityException

/** Typed convenience wrapper for the current authenticated session. */
@Suppress("unused")
class EncryptedSessionStore(context: Context) {
    private val cache = EncryptedJsonCache(context)

    @WorkerThread
    @Throws(IOException::class, GeneralSecurityException::class, SerializationException::class)
    fun save(session: SessionTokens) {
        cache.put(SESSION_KEY, session, SessionTokens.serializer())
    }

    @WorkerThread
    @Throws(IOException::class, GeneralSecurityException::class, SerializationException::class)
    fun load(): SessionTokens? = cache.get(SESSION_KEY, SessionTokens.serializer())

    @WorkerThread
    @Throws(IOException::class)
    fun clear() {
        cache.remove(SESSION_KEY)
    }

    private companion object {
        const val SESSION_KEY = "current_session"
    }
}
