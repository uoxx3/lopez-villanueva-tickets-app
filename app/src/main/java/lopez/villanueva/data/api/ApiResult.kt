package lopez.villanueva.data.api

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Failure(val error: ApiError) : ApiResult<Nothing>
}

data class ApiError(
    val message: String,
    val statusCode: Int? = null,
    val type: Type,
) {
    enum class Type {
        Http,
        Network,
        Serialization,
    }
}
