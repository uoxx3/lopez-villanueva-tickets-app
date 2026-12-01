package lopez.villanueva.data.api

import android.content.Context
import android.net.Uri
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.VolleyError
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import lopez.villanueva.data.serialization.AppJson
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationException
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.charset.StandardCharsets
import androidx.core.net.toUri

class ApiClient(
    context: Context,
    baseUrl: String,
    private val accessTokenProvider: () -> String? = { null },
    private val json: Json = AppJson.format,
) {
    private val requestQueue: RequestQueue = Volley.newRequestQueue(context.applicationContext)
    private val normalizedBaseUrl = baseUrl.trimEnd('/')

    init {
        val parsedBaseUrl = normalizedBaseUrl.toUri()
        require(
            parsedBaseUrl.scheme.equals("https", ignoreCase = true) &&
                !parsedBaseUrl.host.isNullOrBlank() &&
                parsedBaseUrl.query == null &&
                parsedBaseUrl.fragment == null,
        ) {
            "The API base URL must be an HTTPS URL with a host and no query or fragment."
        }
    }

    fun <T> get(
        endpoint: String,
        responseSerializer: DeserializationStrategy<T>,
        tag: Any? = null,
        callback: (ApiResult<T>) -> Unit,
    ): Request<*> = execute(
        method = Request.Method.GET,
        endpoint = endpoint,
        body = null,
        responseSerializer = responseSerializer,
        tag = tag,
        callback = callback,
    )

    fun <Body, Response> post(
        endpoint: String,
        body: Body,
        bodySerializer: SerializationStrategy<Body>,
        responseSerializer: DeserializationStrategy<Response>,
        tag: Any? = null,
        callback: (ApiResult<Response>) -> Unit,
    ): Request<*> = execute(
        method = Request.Method.POST,
        endpoint = endpoint,
        body = json.encodeToString(bodySerializer, body),
        responseSerializer = responseSerializer,
        tag = tag,
        callback = callback,
    )

    fun <Body, Response> put(
        endpoint: String,
        body: Body,
        bodySerializer: SerializationStrategy<Body>,
        responseSerializer: DeserializationStrategy<Response>,
        tag: Any? = null,
        callback: (ApiResult<Response>) -> Unit,
    ): Request<*> = execute(
        method = Request.Method.PUT,
        endpoint = endpoint,
        body = json.encodeToString(bodySerializer, body),
        responseSerializer = responseSerializer,
        tag = tag,
        callback = callback,
    )

    fun <T> delete(
        endpoint: String,
        responseSerializer: DeserializationStrategy<T>,
        tag: Any? = null,
        callback: (ApiResult<T>) -> Unit,
    ): Request<*> = execute(
        method = Request.Method.DELETE,
        endpoint = endpoint,
        body = null,
        responseSerializer = responseSerializer,
        tag = tag,
        callback = callback,
    )

    fun cancelAll(tag: Any) {
        requestQueue.cancelAll(tag)
    }

    private fun <T> execute(
        method: Int,
        endpoint: String,
        body: String?,
        responseSerializer: DeserializationStrategy<T>,
        tag: Any?,
        callback: (ApiResult<T>) -> Unit,
    ): Request<*> {
        val request = object : StringRequest(
            method,
            resolveUrl(endpoint),
            { response ->
                val result: ApiResult<T> = try {
                    ApiResult.Success(json.decodeFromString(responseSerializer, response))
                } catch (error: SerializationException) {
                    ApiResult.Failure(
                        ApiError(
                            message = error.message ?: "The server response could not be decoded.",
                            type = ApiError.Type.Serialization,
                        ),
                    )
                }
                callback(result)
            },
            { error -> callback(ApiResult.Failure(error.toApiError())) },
        ) {
            override fun getHeaders(): MutableMap<String, String> {
                val headers = mutableMapOf("Accept" to "application/json")
                accessTokenProvider()
                    ?.takeIf(String::isNotBlank)
                    ?.let { token -> headers["Authorization"] = "Bearer $token" }
                return headers
            }

            override fun getBodyContentType(): String = "application/json; charset=utf-8"

            override fun getBody(): ByteArray? = body?.toByteArray(StandardCharsets.UTF_8)
        }

        request.setShouldCache(false)
        if (tag != null) request.tag = tag
        requestQueue.add(request)
        return request
    }

    private fun resolveUrl(endpoint: String): String {
        require(endpoint.isNotBlank()) { "The API endpoint cannot be blank." }
        require(!endpoint.contains("://")) { "Only relative API endpoints are accepted." }
        return "$normalizedBaseUrl/${endpoint.trimStart('/')}"
    }

    private fun VolleyError.toApiError(): ApiError {
        val response = networkResponse
        val responseMessage = response?.data
            ?.takeIf { it.isNotEmpty() }
            ?.let { bytes -> String(bytes, StandardCharsets.UTF_8) }
            ?.takeIf(String::isNotBlank)
        return ApiError(
            message = responseMessage ?: localizedMessage ?: "The network request failed.",
            statusCode = response?.statusCode,
            type = if (response == null) ApiError.Type.Network else ApiError.Type.Http,
        )
    }
}
