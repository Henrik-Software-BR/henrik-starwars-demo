package software.henrik.starwarsdemo.data.remote

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import software.henrik.starwarsdemo.core.result.AppError
import software.henrik.starwarsdemo.core.result.AppResult
import java.io.IOException

suspend fun <T> safeApiCall(call: suspend () -> T): AppResult<T> = try {
    AppResult.Success(call())
} catch (cancellation: CancellationException) {
    throw cancellation
} catch (http: HttpException) {
    AppResult.Failure(AppError.HttpError(http.code()))
} catch (serialization: SerializationException) {
    AppResult.Failure(AppError.SerializationError(serialization))
} catch (network: IOException) {
    AppResult.Failure(AppError.NetworkError(network))
} catch (unexpected: Exception) {
    AppResult.Failure(AppError.Unknown(unexpected))
}