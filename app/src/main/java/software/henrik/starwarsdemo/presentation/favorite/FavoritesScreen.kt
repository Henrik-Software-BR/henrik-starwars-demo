package software.henrik.starwarsdemo.presentation.favorite

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import software.henrik.starwarsdemo.R
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.presentation.list.ResourceAvatar

@Composable
fun FavoritesScreen(
    state: FavoriteViewModelState,
    onOpenDetail: (ResourceId) -> Unit,
    onRemoveFavorite: (ResourceId) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_favorites"),
    ) {
        when (state) {
            is FavoriteViewModelState.Loading -> {
                val description = stringResource(R.string.favorite_loading)
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .testTag("favorites_loading")
                            .semantics {
                                contentDescription = description
                            },
                    )
                }
            }
            is FavoriteViewModelState.Error -> FavoritesMessage(
                text = stringResource(R.string.favorite_error),
                tag = "favorites_error",
            )
            is FavoriteViewModelState.Content -> FavoriteContent(
                state = state,
                onOpenDetail = onOpenDetail,
                onRemoveFavorite = onRemoveFavorite,
            )
        }
    }
}

@Composable
private fun FavoriteContent(
    state: FavoriteViewModelState.Content,
    onOpenDetail: (ResourceId) -> Unit,
    onRemoveFavorite: (ResourceId) -> Unit,
) {
    val resourceTypes = listOf(ResourceType.PEOPLE, ResourceType.FILMS, ResourceType.PLANETS)
    val typesWithFavorites = resourceTypes.filter { !state.groups[it].isNullOrEmpty() }

    if (typesWithFavorites.isEmpty()) {
        FavoritesMessage(
            text = stringResource(R.string.favorite_empty),
            tag = "favorites_empty",
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        typesWithFavorites.forEach { type ->
            item(key = "section_${type.path}") {
                Text(
                    text = type.label(),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("favorites_section_${type.path}"),
                )
            }
            items(
                items = state.groups[type].orEmpty(),
                key = ResourceId::localId,
            ) { id ->
                val label = state.labels[id]?.trim()?.takeUnless {
                    it.isEmpty() || it.equals("unknown", ignoreCase = true) || it.equals("n/a", ignoreCase = true)
                } ?: id.localId
                FavoriteRow(
                    id = id,
                    label = label,
                    pending = id in state.pendingIds,
                    onOpenDetail = { onOpenDetail(id) },
                    onRemoveFavorite = { onRemoveFavorite(id) },
                )
            }
        }
    }
}

@Composable
private fun FavoriteRow(
    id: ResourceId,
    label: String,
    pending: Boolean,
    onOpenDetail: () -> Unit,
    onRemoveFavorite: () -> Unit,
) {
    val openDescription = stringResource(R.string.favorite_open_detail, label)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpenDetail)
            .semantics {
                contentDescription = openDescription
            }
            .testTag("favorite_item_${id.localId.replace(':', '_')}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ResourceAvatar(name = label, resourceId = id)
        Text(
            text = label,
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
        )
        val removeDescription = stringResource(R.string.favorite_remove, label)
        IconButton(
            onClick = onRemoveFavorite,
            enabled = !pending,
            modifier = Modifier
                .testTag("favorite_remove_${id.localId.replace(':', '_')}")
                .semantics {
                    contentDescription = removeDescription
                },
        ) {
            Text(stringResource(R.string.list_favorite_glyph))
        }
    }
}

@Composable
private fun FavoritesMessage(
    text: String,
    tag: String,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(text)
    }
}

@Composable
private fun ResourceType.label(): String = when (this) {
    ResourceType.PEOPLE -> stringResource(R.string.tab_people)
    ResourceType.FILMS -> stringResource(R.string.tab_films)
    ResourceType.PLANETS -> stringResource(R.string.tab_planets)
}