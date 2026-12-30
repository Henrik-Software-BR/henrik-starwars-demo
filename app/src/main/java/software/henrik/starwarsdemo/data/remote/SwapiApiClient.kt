package software.henrik.starwarsdemo.data.remote

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import software.henrik.starwarsdemo.core.result.AppError
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.data.remote.dto.SwapiEnvelope
import software.henrik.starwarsdemo.data.remote.dto.SwapiFilmDto
import software.henrik.starwarsdemo.data.remote.dto.SwapiPersonDto
import software.henrik.starwarsdemo.data.remote.dto.SwapiPlanetDto

class SwapiApiClient(
    private val primary: SwapiApi,
    private val fallback: SwapiApi,
) {
    private val requestMutex = Mutex()

    suspend fun people(
        page: Int? = null,
        search: String? = null,
    ): AppResult<SwapiEnvelope<SwapiPersonDto>> = call { it.people(page, search) }

    suspend fun person(id: Int): AppResult<SwapiPersonDto> = call { it.person(id) }

    suspend fun films(
        page: Int? = null,
        search: String? = null,
    ): AppResult<SwapiEnvelope<SwapiFilmDto>> = call { it.films(page, search) }

    suspend fun film(id: Int): AppResult<SwapiFilmDto> = call { it.film(id) }

    suspend fun planets(
        page: Int? = null,
        search: String? = null,
    ): AppResult<SwapiEnvelope<SwapiPlanetDto>> = call { it.planets(page, search) }

    suspend fun planet(id: Int): AppResult<SwapiPlanetDto> = call { it.planet(id) }

    private suspend fun <T> call(request: suspend (SwapiApi) -> T): AppResult<T> =
        requestMutex.withLock {
            when (val result = safeApiCall { request(primary) }) {
                is AppResult.Success -> result
                is AppResult.Failure -> if (result.error.shouldUseFallback()) {
                    safeApiCall { request(fallback) }
                } else {
                    result
                }
            }
        }

    private fun AppError.shouldUseFallback(): Boolean = when (this) {
        is AppError.NetworkError -> true
        is AppError.HttpError -> code in 500..599
        else -> false
    }
}