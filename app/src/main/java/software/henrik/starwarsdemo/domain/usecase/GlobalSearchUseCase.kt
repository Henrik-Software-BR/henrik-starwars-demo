package software.henrik.starwarsdemo.domain.usecase

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import software.henrik.starwarsdemo.core.result.AppError
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityMonitor
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityState
import software.henrik.starwarsdemo.domain.model.GlobalSearchResults
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.model.SearchCategoryResult
import software.henrik.starwarsdemo.domain.model.SearchMatch
import software.henrik.starwarsdemo.domain.model.SearchResults
import software.henrik.starwarsdemo.domain.model.SwapiResource
import software.henrik.starwarsdemo.domain.repository.SearchRepository
import software.henrik.starwarsdemo.domain.util.SearchQueryNormalizer

class GlobalSearchUseCase(
    private val repository: SearchRepository,
    private val connectivityMonitor: ConnectivityMonitor,
) {
    suspend operator fun invoke(query: String): AppResult<GlobalSearchResults> {
        val normalizedQuery = SearchQueryNormalizer.normalize(query)
        if (normalizedQuery.length < MIN_QUERY_LENGTH) {
            return AppResult.Failure(AppError.Validation("query", "Search requires at least three characters"))
        }

        val connectivity = currentConnectivity()
        if (connectivity != ConnectivityState.Online) {
            return when (val local = searchLocal(normalizedQuery, forceStale = true)) {
                is AppResult.Failure -> local
                is AppResult.Success -> AppResult.Success(
                    GlobalSearchResults(
                        query = normalizedQuery,
                        categories = categoriesFromLocal(local.value.matches, forceStale = true),
                        connectivity = connectivity,
                    ),
                )
            }
        }

        val remoteResults = linkedMapOf<ResourceType, AppResult<List<SwapiResource>>>()
        ResourceType.entries.forEach { type ->
            remoteResults[type] = searchRemote(type, normalizedQuery)
        }

        val failures = remoteResults.filterValues { it is AppResult.Failure }
        val local = if (failures.isEmpty()) null else searchLocal(normalizedQuery, forceStale = true)
        if (failures.size == ResourceType.entries.size) {
            if (local is AppResult.Failure) return local
            val cachedMatches = (local as? AppResult.Success)?.value?.matches.orEmpty()
            if (cachedMatches.values.none { it.isNotEmpty() }) {
                return AppResult.Failure(failures.values.first().let { (it as AppResult.Failure).error })
            }
        }

        val localMatches = (local as? AppResult.Success)?.value?.matches.orEmpty()
        val categories = ResourceType.entries.associateWith { type ->
            when (val remote = remoteResults.getValue(type)) {
                is AppResult.Success -> SearchCategoryResult(remote.value.map { SearchMatch(it, isStale = false) })
                is AppResult.Failure -> SearchCategoryResult(
                    matches = localMatches[type].orEmpty().map { it.copy(isStale = true) },
                    failure = remote.error,
                )
            }
        }
        return AppResult.Success(
            GlobalSearchResults(
                query = normalizedQuery,
                categories = categories,
                connectivity = ConnectivityState.Online,
            ),
        )
    }

    private suspend fun currentConnectivity(): ConnectivityState = try {
        connectivityMonitor.states
            .catch { emit(ConnectivityState.Unknown) }
            .firstOrNull() ?: ConnectivityState.Unknown
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        ConnectivityState.Unknown
    }

    private suspend fun searchLocal(query: String, forceStale: Boolean): AppResult<SearchResults> =
        try {
            repository.searchLocal(query, forceStale)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: Exception) {
            AppResult.Failure(AppError.Unknown(failure))
        }

    private suspend fun searchRemote(
        type: ResourceType,
        query: String,
    ): AppResult<List<SwapiResource>> = try {
        repository.searchRemote(type, query)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (failure: Exception) {
        AppResult.Failure(AppError.Unknown(failure))
    }

    private fun categoriesFromLocal(
        matches: Map<ResourceType, List<SearchMatch>>,
        forceStale: Boolean,
    ): Map<ResourceType, SearchCategoryResult> = ResourceType.entries.associateWith { type ->
        SearchCategoryResult(
            matches = matches[type].orEmpty().map { match ->
                if (forceStale) match.copy(isStale = true) else match
            },
        )
    }

    companion object {
        const val MIN_QUERY_LENGTH = 3
    }
}