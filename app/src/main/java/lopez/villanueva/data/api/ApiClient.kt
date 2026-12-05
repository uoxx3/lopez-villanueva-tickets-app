package lopez.villanueva.data.api

import android.content.Context
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.VolleyError
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationException
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.json.Json
import lopez.villanueva.data.serialization.AppJson
import java.nio.charset.StandardCharsets

@Suppress("unused")
class ApiClient(
    context: Context,
    baseUrl: String = ApiConfigStore(context).getApiBaseUrl()
        ?: error("Configure the API base URL before creating the API client."),
    private val accessTokenProvider: () -> String? = { null },
    private val authorizationHeaderProvider: () -> String? = { null },
    private val json: Json = AppJson.format,
) {
    private val requestQueue: RequestQueue = Volley.newRequestQueue(context.applicationContext)
    private val normalizedBaseUrl = ApiConfigStore.validateApiBaseUrl(baseUrl)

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

    suspend fun <T> getAwait(
        endpoint: String,
        responseSerializer: DeserializationStrategy<T>,
        tag: Any? = null,
    ): ApiResult<T> = awaitRequest { callback ->
        get(endpoint, responseSerializer, tag, callback)
    }

    suspend fun <Body, Response> postAwait(
        endpoint: String,
        body: Body,
        bodySerializer: SerializationStrategy<Body>,
        responseSerializer: DeserializationStrategy<Response>,
        tag: Any? = null,
    ): ApiResult<Response> = awaitRequest { callback ->
        post(endpoint, body, bodySerializer, responseSerializer, tag, callback)
    }

    suspend fun <Body, Response> putAwait(
        endpoint: String,
        body: Body,
        bodySerializer: SerializationStrategy<Body>,
        responseSerializer: DeserializationStrategy<Response>,
        tag: Any? = null,
    ): ApiResult<Response> = awaitRequest { callback ->
        put(endpoint, body, bodySerializer, responseSerializer, tag, callback)
    }

    suspend fun <T> deleteAwait(
        endpoint: String,
        responseSerializer: DeserializationStrategy<T>,
        tag: Any? = null,
    ): ApiResult<T> = awaitRequest { callback ->
        delete(endpoint, responseSerializer, tag, callback)
    }

    fun cancelAll(tag: Any) {
        requestQueue.cancelAll(tag)
    }

    private suspend fun <T> awaitRequest(
        register: ((ApiResult<T>) -> Unit) -> Request<*>,
    ): ApiResult<T> {
        val response = CompletableDeferred<ApiResult<T>>()
        val request = register { result -> response.complete(result) }
        response.invokeOnCompletion { cause ->
            if (cause is CancellationException) request.cancel()
        }
        return response.await()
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
                authorizationHeaderProvider()
                    ?.takeIf(String::isNotBlank)
                    ?.let { authorization -> headers["Authorization"] = authorization }
                    ?: accessTokenProvider()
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
