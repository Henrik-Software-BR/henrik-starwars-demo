package software.henrik.starwarsdemo.presentation.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.util.Locale
import software.henrik.starwarsdemo.R
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityState
import software.henrik.starwarsdemo.domain.model.Film
import software.henrik.starwarsdemo.domain.model.GlobalSearchResults
import software.henrik.starwarsdemo.domain.model.Person
import software.henrik.starwarsdemo.domain.model.Planet
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.model.SearchMatch
import software.henrik.starwarsdemo.domain.model.SwapiResource
import software.henrik.starwarsdemo.presentation.search.SearchViewModelState

@Composable
fun PeopleListScreen(
    state: ResourceListUiState,
    onRefresh: () -> Unit,
    onLoadNextPage: () -> Unit,
    onRetry: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onItemClick: (ResourceId) -> Unit = {},
    onFavoriteClick: (ResourceId) -> Unit = {},
    searchQuery: String = "",
    searchState: SearchViewModelState = SearchViewModelState.Idle,
    onRetrySearch: () -> Unit = {},
) {
    ResourceListScreen(
        resourceType = ResourceType.PEOPLE,
        state = state,
        onRefresh = onRefresh,
        onLoadNextPage = onLoadNextPage,
        onRetry = onRetry,
        onSearchQueryChange = onSearchQueryChange,
        onItemClick = onItemClick,
        onFavoriteClick = onFavoriteClick,
        searchQuery = searchQuery,
        searchState = searchState,
        onRetrySearch = onRetrySearch,
    )
}

@Composable
fun FilmsListScreen(
    state: ResourceListUiState,
    onRefresh: () -> Unit,
    onLoadNextPage: () -> Unit,
    onRetry: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onItemClick: (ResourceId) -> Unit = {},
    onFavoriteClick: (ResourceId) -> Unit = {},
    searchQuery: String = "",
    searchState: SearchViewModelState = SearchViewModelState.Idle,
    onRetrySearch: () -> Unit = {},
) {
    ResourceListScreen(
        resourceType = ResourceType.FILMS,
        state = state,
        onRefresh = onRefresh,
        onLoadNextPage = onLoadNextPage,
        onRetry = onRetry,
        onSearchQueryChange = onSearchQueryChange,
        onItemClick = onItemClick,
        onFavoriteClick = onFavoriteClick,
        searchQuery = searchQuery,
        searchState = searchState,
        onRetrySearch = onRetrySearch,
    )
}

@Composable
fun PlanetsListScreen(
    state: ResourceListUiState,
    onRefresh: () -> Unit,
    onLoadNextPage: () -> Unit,
    onRetry: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onItemClick: (ResourceId) -> Unit = {},
    onFavoriteClick: (ResourceId) -> Unit = {},
    searchQuery: String = "",
    searchState: SearchViewModelState = SearchViewModelState.Idle,
    onRetrySearch: () -> Unit = {},
) {
    ResourceListScreen(
        resourceType = ResourceType.PLANETS,
        state = state,
        onRefresh = onRefresh,
        onLoadNextPage = onLoadNextPage,
        onRetry = onRetry,
        onSearchQueryChange = onSearchQueryChange,
        onItemClick = onItemClick,
        onFavoriteClick = onFavoriteClick,
        searchQuery = searchQuery,
        searchState = searchState,
        onRetrySearch = onRetrySearch,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ResourceListScreen(
    resourceType: ResourceType,
    state: ResourceListUiState,
    onRefresh: () -> Unit,
    onLoadNextPage: () -> Unit,
    onRetry: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onItemClick: (ResourceId) -> Unit,
    onFavoriteClick: (ResourceId) -> Unit,
    searchQuery: String,
    searchState: SearchViewModelState,
    onRetrySearch: () -> Unit,
) {
    val resourceLabel = resourceType.localizedName()
    val searchDescription = stringResource(R.string.list_search_label)
    val clearDescription = stringResource(R.string.global_search_clear)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_${resourceType.path}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .testTag("global_search_input")
                    .semantics { contentDescription = searchDescription },
                label = { Text(stringResource(R.string.list_search_label)) },
                singleLine = true,
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier
                                .testTag("global_search_input_clear")
                                .semantics { contentDescription = clearDescription },
                        ) {
                            Text(stringResource(R.string.global_search_clear_glyph))
                        }
                    }
                },
            )
            Button(
                onClick = onRefresh,
                modifier = Modifier.testTag("${resourceType.path}_refresh"),
            ) {
                Text(stringResource(R.string.list_refresh))
            }
        }

        when (searchState) {
            SearchViewModelState.Idle -> when (state) {
                ResourceListUiState.Loading -> LoadingState(resourceType)
                is ResourceListUiState.Error -> ErrorState(resourceType, state, onRetry)
                is ResourceListUiState.Empty -> EmptyState(resourceType, state)
                is ResourceListUiState.Content -> {
                    if (state.isOffline) StatusBanner(
                        text = stringResource(R.string.list_offline),
                        tag = "offline_banner",
                    )
                    if (state.isStale) {
                        StatusBanner(
                            text = stringResource(R.string.list_stale),
                            tag = "stale_banner",
                        )
                        state.lastSyncedAt?.let { lastSyncedAt ->
                            Text(
                                text = stringResource(R.string.list_last_updated, lastSyncedAt),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .testTag("last_synced_timestamp"),
                            )
                        }
                    }
                    ResourceListContent(
                        resourceType = resourceType,
                        state = state,
                        onRefresh = onRefresh,
                        onLoadNextPage = onLoadNextPage,
                        onRetry = onRetry,
                        onItemClick = onItemClick,
                        onFavoriteClick = onFavoriteClick,
                        resourceLabel = resourceLabel,
                    )
                }
            }
            is SearchViewModelState.Searching -> SearchLoadingState()
            is SearchViewModelState.Results -> SearchResultsContent(
                results = searchState.results,
                onItemClick = onItemClick,
                onClear = { onSearchQueryChange("") },
            )
            is SearchViewModelState.Error -> SearchErrorState(onRetrySearch)
        }
    }
}

@Composable
private fun SearchLoadingState() {
    val loadingDescription = stringResource(R.string.global_search_loading_description)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("global_search_loading"),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier
                .size(48.dp)
                .semantics { contentDescription = loadingDescription },
        )
    }
}

@Composable
private fun SearchResultsContent(
    results: GlobalSearchResults,
    onItemClick: (ResourceId) -> Unit,
    onClear: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (results.connectivity == ConnectivityState.Offline) {
            StatusBanner(
                text = stringResource(R.string.list_offline),
                tag = "global_search_offline",
            )
        }
        if (results.isEmpty) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .testTag("global_search_empty"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(stringResource(R.string.global_search_empty))
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onClear,
                    modifier = Modifier.testTag("global_search_clear"),
                ) {
                    Text(stringResource(R.string.global_search_clear))
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("global_search_results"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ResourceType.entries.forEach { resourceType ->
                    val category = results.categories[resourceType]
                        ?: return@forEach
                    if (category.matches.isEmpty() && category.failure == null) {
                        return@forEach
                    }
                    item(key = "${resourceType.path}_search_header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("global_search_category_${resourceType.path}"),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(resourceType.localizedName())
                            if (category.matches.any(SearchMatch::isStale)) {
                                Text(
                                    text = stringResource(R.string.list_stale),
                                    modifier = Modifier.testTag(
                                        "global_search_stale_${resourceType.path}",
                                    ),
                                )
                            }
                            if (category.failure != null) {
                                Text(
                                    text = stringResource(R.string.global_search_category_failed),
                                    modifier = Modifier.testTag(
                                        "global_search_failure_${resourceType.path}",
                                    ),
                                )
                            }
                        }
                    }
                    items(
                        items = category.matches,
                        key = { match -> "${resourceType.path}_${match.resource.id.localId}" },
                    ) { match ->
                        SearchResultRow(
                            resourceType = resourceType,
                            match = match,
                            onClick = { onItemClick(match.resource.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchErrorState(onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("global_search_error"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.global_search_error))
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier.testTag("global_search_retry"),
        ) {
            Text(stringResource(R.string.list_retry))
        }
    }
}

@Composable
private fun SearchResultRow(
    resourceType: ResourceType,
    match: SearchMatch,
    onClick: () -> Unit,
) {
    val title = match.resource.displayName
        ?.takeIf(String::isNotBlank)
        ?: stringResource(R.string.list_not_informed)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("global_search_result_${resourceType.path}_${match.resource.id.remoteId}")
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ResourceAvatar(name = match.resource.displayName, resourceId = match.resource.id)
        Spacer(Modifier.size(12.dp))
        Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun LoadingState(resourceType: ResourceType) {
    val resourceLabel = resourceType.localizedName()
    val loadingDescription = stringResource(R.string.list_loading_description, resourceLabel)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("${resourceType.path}_loading"),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier
                .size(48.dp)
                .semantics { contentDescription = loadingDescription },
        )
    }
}

@Composable
private fun ErrorState(
    resourceType: ResourceType,
    state: ResourceListUiState.Error,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (state.isOffline) StatusBanner(
            text = stringResource(R.string.list_offline),
            tag = "offline_banner",
        )
        Text(stringResource(R.string.list_error))
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier.testTag("${resourceType.path}_retry"),
        ) {
            Text(stringResource(R.string.list_retry))
        }
    }
}

@Composable
private fun EmptyState(resourceType: ResourceType, state: ResourceListUiState.Empty) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (state.isOffline) StatusBanner(
            text = stringResource(R.string.list_offline),
            tag = "offline_banner",
        )
        if (state.isStale) {
            StatusBanner(
                text = stringResource(R.string.list_stale),
                tag = "stale_banner",
            )
            state.lastSyncedAt?.let { lastSyncedAt ->
                Text(
                    text = stringResource(R.string.list_last_updated, lastSyncedAt),
                    modifier = Modifier.testTag("last_synced_timestamp"),
                )
            }
        }
        Text(stringResource(R.string.list_empty, resourceType.localizedName()))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ResourceListContent(
    resourceType: ResourceType,
    state: ResourceListUiState.Content,
    onRefresh: () -> Unit,
    onLoadNextPage: () -> Unit,
    onRetry: () -> Unit,
    onItemClick: (ResourceId) -> Unit,
    onFavoriteClick: (ResourceId) -> Unit,
    resourceLabel: String,
) {
    val listState = rememberLazyListState()
    val shouldLoadNextPage by remember(state.hasNextPage, state.isLoadingNextPage, state.items.size) {
        derivedStateOf {
            val lastVisibleIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            state.hasNextPage &&
                !state.isLoadingNextPage &&
                state.items.isNotEmpty() &&
                lastVisibleIndex >= state.items.lastIndex
        }
    }
    LaunchedEffect(shouldLoadNextPage) {
        if (shouldLoadNextPage) onLoadNextPage()
    }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("${resourceType.path}_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(state.items.filter { it.id.type == resourceType }, key = { it.id.localId }) { item ->
                ResourceListRow(
                    resourceType = resourceType,
                    item = item,
                    isFavorite = item.id in state.favoriteIds,
                    resourceLabel = resourceLabel,
                    onClick = { onItemClick(item.id) },
                    onFavoriteClick = { onFavoriteClick(item.id) },
                )
            }
            item(key = "${resourceType.path}_pagination_status") {
                when {
                    state.isLoadingNextPage -> LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${resourceType.path}_loading_more"),
                    )
                    state.hasPaginationError -> Button(
                        onClick = onRetry,
                        modifier = Modifier.testTag("${resourceType.path}_retry"),
                    ) {
                        Text(stringResource(R.string.list_retry))
                    }
                }
            }
        }
    }
}

@Composable
private fun ResourceListRow(
    resourceType: ResourceType,
    item: SwapiResource,
    isFavorite: Boolean,
    resourceLabel: String,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
) {
    val notInformed = stringResource(R.string.list_not_informed)
    val title = item.displayName?.takeIf(String::isNotBlank) ?: notInformed
    val subtitle = when (item) {
        is Person -> {
            val gender = when (item.gender?.lowercase(Locale.ROOT)) {
                "male" -> stringResource(R.string.people_gender_male)
                "female" -> stringResource(R.string.people_gender_female)
                "unknown", "n/a", null -> notInformed
                else -> item.gender
            }
            stringResource(R.string.people_list_subtitle, item.birthYear ?: notInformed, gender)
        }
        is Film -> stringResource(
            R.string.film_list_subtitle,
            item.episodeId.toString(),
            item.director ?: notInformed,
            item.releaseDate?.take(4) ?: notInformed,
        )
        is Planet -> {
            val population = item.population?.let {
                NumberFormat.getIntegerInstance(Locale.forLanguageTag("pt-BR")).format(it)
            } ?: notInformed
            stringResource(
                R.string.planet_list_subtitle,
                item.climate ?: notInformed,
                item.terrain ?: notInformed,
                population,
            )
        }
    }
    val favoriteStatus = stringResource(
        if (isFavorite) R.string.list_favorite else R.string.list_not_favorite,
    )
    val favoriteDescription = stringResource(
        R.string.list_favorite_description,
        resourceLabel,
        favoriteStatus,
    )
    val favoriteGlyph = stringResource(
        if (isFavorite) R.string.list_favorite_glyph else R.string.list_not_favorite_glyph,
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("${resourceType.path}_item_${item.id.remoteId}")
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ResourceAvatar(name = item.displayName, resourceId = item.id)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = subtitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        IconButton(
            onClick = onFavoriteClick,
            modifier = Modifier
                .testTag("favorite_${item.id.localId}")
                .semantics { contentDescription = favoriteDescription },
        ) {
            Text(text = favoriteGlyph)
        }
    }
}

@Composable
private fun StatusBanner(text: String, tag: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag(tag),
    ) {
        Text(text = text, modifier = Modifier.padding(12.dp))
    }
}

@Composable
private fun ResourceType.localizedName(): String = stringResource(
    when (this) {
        ResourceType.PEOPLE -> R.string.tab_people
        ResourceType.FILMS -> R.string.tab_films
        ResourceType.PLANETS -> R.string.tab_planets
    },
)