package software.henrik.starwarsdemo.domain.repository

import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.model.SearchResults
import software.henrik.starwarsdemo.domain.model.SwapiResource

interface SearchRepository {
    suspend fun searchLocal(query: String, forceStale: Boolean = false): AppResult<SearchResults>

    suspend fun searchRemote(resourceType: ResourceType, query: String): AppResult<List<SwapiResource>>

    companion object {
        const val CACHE_TTL_MILLIS = 24 * 60 * 60 * 1000L
    }
}