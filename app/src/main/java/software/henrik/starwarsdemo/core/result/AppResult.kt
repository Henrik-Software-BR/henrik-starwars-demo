package software.henrik.starwarsdemo.core.result

sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

sealed interface AppError {
    data class Validation(val field: String, val reason: String) : AppError
    data class NotFound(val id: String) : AppError
    data class Network(val retryable: Boolean) : AppError
    data class HttpError(val code: Int) : AppError
    data class NetworkError(val cause: Throwable) : AppError
    data class SerializationError(val cause: Throwable) : AppError
    data class Storage(val cause: Throwable) : AppError
    data object RemoteDisabled : AppError
    data class Unknown(val cause: Throwable) : AppError
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(value))
    is AppResult.Failure -> this
}

inline fun <T> AppResult<T>.onSuccess(action: (T) -> Unit): AppResult<T> {
    if (this is AppResult.Success) action(value)
    return this
}

inline fun <T> AppResult<T>.onFailure(action: (AppError) -> Unit): AppResult<T> {
    if (this is AppResult.Failure) action(error)
    return this
}
