package lopez.villanueva.data.session

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SessionTokens(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("expires_at_epoch_seconds") val expiresAtEpochSeconds: Long? = null,
) {
    init {
        require(accessToken.isNotBlank()) { "An access token cannot be blank." }
    }

    override fun toString(): String =
        "SessionTokens(accessToken=REDACTED, refreshToken=${if (refreshToken == null) "null" else "REDACTED"}, expiresAtEpochSeconds=$expiresAtEpochSeconds)"
}
