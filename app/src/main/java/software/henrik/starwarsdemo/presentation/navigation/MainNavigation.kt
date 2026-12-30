package software.henrik.starwarsdemo.presentation.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navigation
import androidx.navigation.toRoute
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.serialization.Serializable
import software.henrik.starwarsdemo.R
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.presentation.list.FilmsListScreen
import software.henrik.starwarsdemo.presentation.list.PageListViewModel
import software.henrik.starwarsdemo.presentation.list.PeopleListScreen
import software.henrik.starwarsdemo.presentation.list.PlanetsListScreen
import software.henrik.starwarsdemo.presentation.search.SearchViewModel
import software.henrik.starwarsdemo.presentation.search.SearchViewModelState
import software.henrik.starwarsdemo.presentation.detail.DetailScreen
import software.henrik.starwarsdemo.presentation.detail.DetailViewModel
import software.henrik.starwarsdemo.presentation.favorite.FavoriteViewModel
import software.henrik.starwarsdemo.presentation.favorite.FavoritesScreen

@Serializable
private data object PeopleGraph

@Serializable
private data object PeopleRoute

@Serializable
private data object PeopleDetailsGraph

@Serializable
private data object PeopleDetailsEntryRoute

@Serializable
private data class PersonDetailRoute(val id: String)

@Serializable
private data object FilmsGraph

@Serializable
private data object FilmsRoute

@Serializable
private data object FilmsDetailsGraph

@Serializable
private data object FilmsDetailsEntryRoute

@Serializable
private data class FilmDetailRoute(val id: String)

@Serializable
private data object PlanetsGraph

@Serializable
private data object PlanetsRoute

@Serializable
private data object PlanetsDetailsGraph

@Serializable
private data object PlanetsDetailsEntryRoute

@Serializable
private data class PlanetDetailRoute(val id: String)

@Serializable
private data object FavoritesGraph

@Serializable
private data object FavoritesRoute

@Composable
fun MainNavigation() {
    val navController = rememberNavController()
    val searchViewModel: SearchViewModel = hiltViewModel()
    val searchState by searchViewModel.state.collectAsStateWithLifecycle()
    val searchQuery by searchViewModel.query.collectAsStateWithLifecycle()
    val currentDestination by navController.currentBackStackEntryAsState()
    val destination = currentDestination?.destination

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = destination.isInGraph<PeopleGraph>(),
                    onClick = { navController.navigateToTab(PeopleGraph) },
                    icon = {},
                    label = { Text(stringResource(R.string.tab_people)) },
                    modifier = Modifier.testTag("tab_people"),
                )
                NavigationBarItem(
                    selected = destination.isInGraph<FilmsGraph>(),
                    onClick = { navController.navigateToTab(FilmsGraph) },
                    icon = {},
                    label = { Text(stringResource(R.string.tab_films)) },
                    modifier = Modifier.testTag("tab_films"),
                )
                NavigationBarItem(
                    selected = destination.isInGraph<PlanetsGraph>(),
                    onClick = { navController.navigateToTab(PlanetsGraph) },
                    icon = {},
                    label = { Text(stringResource(R.string.tab_planets)) },
                    modifier = Modifier.testTag("tab_planets"),
                )
                NavigationBarItem(
                    selected = destination.isInGraph<FavoritesGraph>(),
                    onClick = { navController.navigateToTab(FavoritesGraph) },
                    icon = {},
                    label = { Text(stringResource(R.string.tab_favorites)) },
                    modifier = Modifier.testTag("tab_favorites"),
                )
            }
        },
    ) { innerPadding ->
        MainNavHost(
            navController = navController,
            contentPadding = innerPadding,
            searchViewModel = searchViewModel,
            searchState = searchState,
            searchQuery = searchQuery,
        )
    }
}

@Composable
private fun MainNavHost(
    navController: NavHostController,
    contentPadding: PaddingValues,
    searchViewModel: SearchViewModel,
    searchState: SearchViewModelState,
    searchQuery: String,
) {
    NavHost(
        navController = navController,
        startDestination = PeopleGraph,
        modifier = Modifier.padding(contentPadding),
    ) {
        navigation<PeopleGraph>(startDestination = PeopleRoute) {
            composable<PeopleRoute> {
                PeopleListDestination(navController, searchViewModel, searchState, searchQuery)
            }
            navigation<PeopleDetailsGraph>(startDestination = PeopleDetailsEntryRoute) {
                composable<PeopleDetailsEntryRoute> {
                    DetailPlaceholderScreen()
                }
                composable<PersonDetailRoute> { entry ->
                    DetailDestination(
                        resourceType = ResourceType.PEOPLE,
                        remoteId = entry.toRoute<PersonDetailRoute>().id,
                        onBack = { navController.popBackStack() },
                    )
                }
            }
        }
        navigation<FilmsGraph>(startDestination = FilmsRoute) {
            composable<FilmsRoute> {
                FilmsListDestination(navController, searchViewModel, searchState, searchQuery)
            }
            navigation<FilmsDetailsGraph>(startDestination = FilmsDetailsEntryRoute) {
                composable<FilmsDetailsEntryRoute> {
                    DetailPlaceholderScreen()
                }
                composable<FilmDetailRoute> { entry ->
                    DetailDestination(
                        resourceType = ResourceType.FILMS,
                        remoteId = entry.toRoute<FilmDetailRoute>().id,
                        onBack = { navController.popBackStack() },
                    )
                }
            }
        }
        navigation<PlanetsGraph>(startDestination = PlanetsRoute) {
            composable<PlanetsRoute> {
                PlanetsListDestination(navController, searchViewModel, searchState, searchQuery)
            }
            navigation<PlanetsDetailsGraph>(startDestination = PlanetsDetailsEntryRoute) {
                composable<PlanetsDetailsEntryRoute> {
                    DetailPlaceholderScreen()
                }
                composable<PlanetDetailRoute> { entry ->
                    DetailDestination(
                        resourceType = ResourceType.PLANETS,
                        remoteId = entry.toRoute<PlanetDetailRoute>().id,
                        onBack = { navController.popBackStack() },
                    )
                }
            }
        }
        navigation<FavoritesGraph>(startDestination = FavoritesRoute) {
            composable<FavoritesRoute> {
                FavoritesDestination(navController)
            }
        }
    }
}

@Composable
private fun FavoritesDestination(navController: NavHostController) {
    val viewModel: FavoriteViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    FavoritesScreen(
        state = state,
        onOpenDetail = { id ->
            when (id.type) {
                ResourceType.PEOPLE -> navController.navigate(PersonDetailRoute(id.remoteId.toString()))
                ResourceType.FILMS -> navController.navigate(FilmDetailRoute(id.remoteId.toString()))
                ResourceType.PLANETS -> navController.navigate(PlanetDetailRoute(id.remoteId.toString()))
            }
        },
        onRemoveFavorite = viewModel::toggle,
    )
}

@Composable
private fun DetailDestination(
    resourceType: ResourceType,
    remoteId: String,
    onBack: () -> Unit,
) {
    val viewModel: DetailViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel, resourceType, remoteId) {
        viewModel.load(resourceType, remoteId)
    }
    DetailScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
    )
}

@Composable
private fun PeopleListDestination(
    navController: NavHostController,
    searchViewModel: SearchViewModel,
    searchState: SearchViewModelState,
    searchQuery: String,
) {
    val viewModel: PageListViewModel = hiltViewModel()
    val favoriteViewModel: FavoriteViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.load(ResourceType.PEOPLE) }
    PeopleListScreen(
        state = state,
        onRefresh = viewModel::refresh,
        onLoadNextPage = viewModel::loadNextPage,
        onRetry = viewModel::retry,
        onSearchQueryChange = searchViewModel::onQueryChanged,
        onFavoriteClick = favoriteViewModel::toggle,
        onRetrySearch = searchViewModel::retry,
        searchState = searchState,
        searchQuery = searchQuery,
        onItemClick = { id: ResourceId ->
            navController.navigate(PersonDetailRoute(id.remoteId.toString()))
        },
    )
}

@Composable
private fun FilmsListDestination(
    navController: NavHostController,
    searchViewModel: SearchViewModel,
    searchState: SearchViewModelState,
    searchQuery: String,
) {
    val viewModel: PageListViewModel = hiltViewModel()
    val favoriteViewModel: FavoriteViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.load(ResourceType.FILMS) }
    FilmsListScreen(
        state = state,
        onRefresh = viewModel::refresh,
        onLoadNextPage = viewModel::loadNextPage,
        onRetry = viewModel::retry,
        onSearchQueryChange = searchViewModel::onQueryChanged,
        onFavoriteClick = favoriteViewModel::toggle,
        onRetrySearch = searchViewModel::retry,
        searchState = searchState,
        searchQuery = searchQuery,
        onItemClick = { id: ResourceId ->
            navController.navigate(FilmDetailRoute(id.remoteId.toString()))
        },
    )
}

@Composable
private fun PlanetsListDestination(
    navController: NavHostController,
    searchViewModel: SearchViewModel,
    searchState: SearchViewModelState,
    searchQuery: String,
) {
    val viewModel: PageListViewModel = hiltViewModel()
    val favoriteViewModel: FavoriteViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.load(ResourceType.PLANETS) }
    PlanetsListScreen(
        state = state,
        onRefresh = viewModel::refresh,
        onLoadNextPage = viewModel::loadNextPage,
        onRetry = viewModel::retry,
        onSearchQueryChange = searchViewModel::onQueryChanged,
        onFavoriteClick = favoriteViewModel::toggle,
        onRetrySearch = searchViewModel::retry,
        searchState = searchState,
        searchQuery = searchQuery,
        onItemClick = { id: ResourceId ->
            navController.navigate(PlanetDetailRoute(id.remoteId.toString()))
        },
    )
}

@Composable
private fun TabPlaceholderScreen(
    title: String,
    screenTag: String,
    onOpenDetail: (() -> Unit)? = null,
    detailButtonTag: String? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag(screenTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title)
        if (onOpenDetail != null && detailButtonTag != null) {
            Button(
                onClick = onOpenDetail,
                modifier = Modifier.testTag(detailButtonTag),
            ) {
                Text(stringResource(R.string.open_detail_placeholder))
            }
        }
    }
}

@Composable
private fun DetailPlaceholderScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_detail"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.placeholder_detail))
    }
}

private inline fun <reified T : Any> NavDestination?.isInGraph(): Boolean =
    this?.hierarchy?.any { it.hasRoute<T>() } == true

private fun NavHostController.navigateToTab(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}