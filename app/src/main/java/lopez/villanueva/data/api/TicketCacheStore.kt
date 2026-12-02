package lopez.villanueva.data.api

import android.content.Context
import androidx.annotation.WorkerThread
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import lopez.villanueva.data.session.EncryptedJsonCache
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.MessageDigest

@Serializable
data class CachedTicketLookups(
    val groups: List<ZammadGroup> = emptyList(),
    val states: List<ZammadTicketState> = emptyList(),
    val priorities: List<ZammadTicketPriority> = emptyList(),
)

class TicketCacheStore(context: Context) {
    private val cache = EncryptedJsonCache(context)

    @WorkerThread
    @Throws(IOException::class, GeneralSecurityException::class, SerializationException::class)
    fun loadTickets(apiBaseUrl: String, userId: Long): List<ZammadTicket>? =
        cache.get(ticketKey(apiBaseUrl, userId), ListSerializer(ZammadTicket.serializer()))

    @WorkerThread
    @Throws(IOException::class, GeneralSecurityException::class, SerializationException::class)
    fun saveTickets(apiBaseUrl: String, userId: Long, tickets: List<ZammadTicket>) {
        cache.put(ticketKey(apiBaseUrl, userId), tickets, ListSerializer(ZammadTicket.serializer()))
    }

    @WorkerThread
    @Throws(IOException::class, GeneralSecurityException::class, SerializationException::class)
    fun loadUser(apiBaseUrl: String, username: String): ZammadUser? =
        cache.get(userKey(apiBaseUrl, username), ZammadUser.serializer())

    @WorkerThread
    @Throws(IOException::class, GeneralSecurityException::class, SerializationException::class)
    fun saveUser(apiBaseUrl: String, username: String, user: ZammadUser) {
        cache.put(userKey(apiBaseUrl, username), user, ZammadUser.serializer())
    }

    @WorkerThread
    @Throws(IOException::class, GeneralSecurityException::class, SerializationException::class)
    fun loadLookups(apiBaseUrl: String, userId: Long): CachedTicketLookups? =
        cache.get(lookupKey(apiBaseUrl, userId), CachedTicketLookups.serializer())

    @WorkerThread
    @Throws(IOException::class, GeneralSecurityException::class, SerializationException::class)
    fun saveLookups(apiBaseUrl: String, userId: Long, lookups: CachedTicketLookups) {
        cache.put(lookupKey(apiBaseUrl, userId), lookups, CachedTicketLookups.serializer())
    }

    private fun ticketKey(apiBaseUrl: String, userId: Long): String = "${identityKey(apiBaseUrl, userId)}_tickets"

    private fun lookupKey(apiBaseUrl: String, userId: Long): String = "${identityKey(apiBaseUrl, userId)}_lookups"

    private fun userKey(apiBaseUrl: String, username: String): String {
        require(username.isNotBlank()) { "A Zammad username is required for the user cache." }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$apiBaseUrl|${username.trim().lowercase()}".toByteArray(Charsets.UTF_8))
        return "zammad_user_${digest.joinToString("") { "%02x".format(it) }}"
    }

    private fun identityKey(apiBaseUrl: String, userId: Long): String {
        require(userId > 0) { "A positive Zammad user ID is required for the ticket cache." }
        val identity = "$apiBaseUrl|$userId".toByteArray(Charsets.UTF_8)
        val digest = MessageDigest.getInstance("SHA-256").digest(identity)
        return "zammad_${digest.joinToString("") { "%02x".format(it) }}"
    }
}
