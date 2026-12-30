package software.henrik.starwarsdemo.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityMonitor
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityState
import software.henrik.starwarsdemo.domain.model.PageSnapshot
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.repository.FavoriteRepository
import software.henrik.starwarsdemo.domain.repository.PageRepository

@HiltViewModel
class PageListViewModel @Inject constructor(
    private val pageRepository: PageRepository,
    private val favoriteRepository: FavoriteRepository,
    connectivityMonitor: ConnectivityMonitor,
) : ViewModel() {
    private val _state = MutableStateFlow<ResourceListUiState>(ResourceListUiState.Loading)
    val state: StateFlow<ResourceListUiState> = _state.asStateFlow()

    private val pageSnapshots = sortedMapOf<Int, PageSnapshot>()
    private val pageJobs = mutableMapOf<Int, Job>()
    private val loadingPages = mutableSetOf<Int>()
    private val failedPages = mutableSetOf<Int>()
    private val refreshingPages = mutableSetOf<Int>()
    private val refreshIndicatorJobs = mutableMapOf<Int, Job>()

    private var resourceType: ResourceType? = null
    private var favoriteIds = emptySet<ResourceId>()
    private var connectivityState: ConnectivityState = ConnectivityState.Unknown

    init {
        viewModelScope.launch {
            connectivityMonitor.states
                .catch { connectivityState = ConnectivityState.Unknown }
                .collect { state ->
                    connectivityState = state
                    publishState()
                }
        }
    }

    fun load(type: ResourceType) {
        if (resourceType == type) return

        pageJobs.values.forEach(Job::cancel)
        pageJobs.clear()
        refreshIndicatorJobs.values.forEach(Job::cancel)
        refreshIndicatorJobs.clear()
        pageSnapshots.clear()
        loadingPages.clear()
        failedPages.clear()
        refreshingPages.clear()
        favoriteIds = emptySet()
        resourceType = type

        viewModelScope.launch {
            favoriteRepository.observeByType(type)
                .catch { favoriteIds = emptySet() }
                .collect { favorites ->
                    favoriteIds = favorites.mapTo(mutableSetOf()) { it.id }
                    publishState()
                }
        }
        observePage(PageRepository.FIRST_PAGE)
    }

    fun refresh() {
        if (resourceType == null) return
        refreshingPages += PageRepository.FIRST_PAGE
        publishState()
        refreshIndicatorJobs.remove(PageRepository.FIRST_PAGE)?.cancel()
        refreshIndicatorJobs[PageRepository.FIRST_PAGE] = viewModelScope.launch {
            delay(REFRESH_INDICATOR_MILLIS)
            refreshingPages -= PageRepository.FIRST_PAGE
            refreshIndicatorJobs.remove(PageRepository.FIRST_PAGE)
            publishState()
        }
        observePage(PageRepository.FIRST_PAGE, refresh = true)
    }

    fun loadNextPage() {
        val lastPage = pageSnapshots.lastKeyOrNull() ?: return
        if (pageSnapshots[lastPage]?.hasNext != true) return

        val nextPage = lastPage + 1
        if (nextPage in loadingPages || nextPage in pageSnapshots) return
        observePage(nextPage)
    }

    fun retry() {
        val page = failedPages.minOrNull() ?: PageRepository.FIRST_PAGE
        observePage(page)
    }

    private fun observePage(page: Int, refresh: Boolean = false) {
        val type = resourceType ?: return
        pageJobs.remove(page)?.cancel()
        loadingPages += page
        failedPages -= page
        publishState()

        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                pageRepository.observePage(type, page, refresh).collect { result ->
                    when (result) {
                        is AppResult.Success -> acceptSnapshot(page, result.value)
                        is AppResult.Failure -> {
                            loadingPages -= page
                            failedPages += page
                            publishState()
                        }
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                loadingPages -= page
                failedPages += page
                publishState()
            } finally {
                if (pageJobs[page] === coroutineContext[Job]) {
                    pageJobs.remove(page)
                    loadingPages -= page
                    publishState()
                }
            }
        }
        pageJobs[page] = job
        job.start()
    }

    private fun acceptSnapshot(page: Int, snapshot: PageSnapshot) {
        val type = resourceType ?: return
        if (snapshot.resourceType != type || snapshot.page != page) return

        val previous = pageSnapshots.put(page, snapshot)
        loadingPages -= page
        failedPages -= page
        if (page in refreshingPages && previous != null && previous != snapshot) {
            refreshingPages -= page
            refreshIndicatorJobs.remove(page)?.cancel()
        }
        publishState()
    }

    private fun publishState() {
        val snapshots = pageSnapshots.values.toList()
        if (snapshots.isEmpty()) {
            _state.value = if (failedPages.isEmpty()) {
                ResourceListUiState.Loading
            } else {
                ResourceListUiState.Error(isOffline = connectivityState == ConnectivityState.Offline)
            }
            return
        }

        val items = snapshots.flatMap { it.items }.distinctBy { it.id }
        val isOffline = connectivityState == ConnectivityState.Offline
        val isStale = isOffline || snapshots.any(PageSnapshot::isStale)
        val lastSyncedAt = snapshots.mapNotNull(PageSnapshot::lastSyncedAt).maxOrNull()?.formatTimestamp()
        val latestPage = pageSnapshots.lastKeyOrNull() ?: PageRepository.FIRST_PAGE
        val latestSnapshot = pageSnapshots[latestPage]

        _state.value = if (items.isEmpty() && loadingPages.none { it > latestPage }) {
            ResourceListUiState.Empty(
                isOffline = isOffline,
                isStale = isStale,
                lastSyncedAt = lastSyncedAt,
            )
        } else {
            ResourceListUiState.Content(
                items = items,
                favoriteIds = favoriteIds,
                isOffline = isOffline,
                isStale = isStale,
                lastSyncedAt = lastSyncedAt,
                hasNextPage = latestSnapshot?.hasNext == true,
                isLoadingNextPage = loadingPages.any { it > latestPage },
                isRefreshing = refreshingPages.isNotEmpty(),
                hasPaginationError = failedPages.any { it > PageRepository.FIRST_PAGE },
            )
        }
    }

    private fun Long.formatTimestamp(): String =
        SimpleDateFormat(TIMESTAMP_PATTERN, Locale.forLanguageTag("pt-BR")).format(Date(this))

    private fun <K, V> Map<K, V>.lastKeyOrNull(): K? = keys.lastOrNull()

    companion object {
        private const val REFRESH_INDICATOR_MILLIS = 700L
        private const val TIMESTAMP_PATTERN = "dd/MM/yyyy HH:mm"
    }
}