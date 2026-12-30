package software.henrik.starwarsdemo.domain.repository

import kotlinx.coroutines.flow.Flow
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.domain.model.PageSnapshot
import software.henrik.starwarsdemo.domain.model.ResourceType

interface PageRepository {
    fun observePage(
        resourceType: ResourceType,
        page: Int = FIRST_PAGE,
        refresh: Boolean = false,
    ): Flow<AppResult<PageSnapshot>>

    companion object {
        const val FIRST_PAGE = 1
        const val PAGE_SIZE = 10
        const val CACHE_TTL_MILLIS = 24 * 60 * 60 * 1000L
    }
}