package lopez.villanueva.data.api

import android.content.Context
import android.util.Log
import androidx.core.net.toUri

class ApiConfigStore(context: Context) {
    private val preferences = context
        .applicationContext
        .getSharedPreferences(
            PREFERENCES_NAME,
            Context.MODE_PRIVATE
        )

    fun getApiBaseUrl(): String? = preferences.getString(API_BASE_URL_KEY, null)
        ?.let(::validateApiBaseUrl)

    fun saveApiBaseUrl(baseUrl: String) {
        val validatedBaseUrl = validateApiBaseUrl(baseUrl)
        val saved = preferences.edit().run {
            putString(API_BASE_URL_KEY, validatedBaseUrl)
            commit()
        }

        Log.println(Log.INFO, "ApiURL", validatedBaseUrl)
        Log.println(Log.INFO, "ApiURL", saved.toString())

        check(saved) {
            "The API base URL could not be saved."
        }
    }

    companion object {
        private const val PREFERENCES_NAME = "api_configuration"
        private const val API_BASE_URL_KEY = "api_base_url"

        fun validateApiBaseUrl(baseUrl: String): String {
            val normalizedBaseUrl = baseUrl.trim().trimEnd('/')
            val parsedBaseUrl = normalizedBaseUrl.toUri()
            require(
                (parsedBaseUrl.scheme.equals("https", ignoreCase = true) ||
                    parsedBaseUrl.scheme.equals("http", ignoreCase = true)) &&
                    !parsedBaseUrl.host.isNullOrBlank() &&
                    parsedBaseUrl.query == null &&
                    parsedBaseUrl.fragment == null,
            ) {
                "Ingresa una URL HTTP o HTTPS válida, sin parámetros ni fragmentos."
            }

            val path = parsedBaseUrl.encodedPath.orEmpty().trimEnd('/')
            val apiPath = if (path.endsWith("/api/v1")) path else "$path/api/v1"
            return parsedBaseUrl.buildUpon().encodedPath(apiPath).build().toString()
        }
    }
}
