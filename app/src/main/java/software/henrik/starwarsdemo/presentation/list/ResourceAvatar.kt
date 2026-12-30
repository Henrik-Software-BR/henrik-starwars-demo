package software.henrik.starwarsdemo.presentation.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.util.Locale
import software.henrik.starwarsdemo.R
import software.henrik.starwarsdemo.domain.model.ResourceId

const val AVATAR_COLOR_COUNT = 3

data class AvatarPresentation(
    val initials: String,
    val colorIndex: Int,
)

fun avatarPresentation(name: String?): AvatarPresentation {
    val normalized = name?.trim().orEmpty()
    val words = normalized.split(Regex("\\s+"))
        .map { word -> word.filter(Char::isLetterOrDigit) }
        .filter(String::isNotBlank)
    val initials = when {
        words.isEmpty() -> "?"
        words.size == 1 -> words.first().take(2).uppercase(Locale.ROOT)
        else -> "${words.first().first()}${words.last().first()}".uppercase(Locale.ROOT)
    }
    val colorIndex = Math.floorMod(normalized.lowercase(Locale.ROOT).hashCode(), AVATAR_COLOR_COUNT)
    return AvatarPresentation(initials, colorIndex)
}

@Composable
fun ResourceAvatar(
    name: String?,
    resourceId: ResourceId,
    modifier: Modifier = Modifier,
) {
    val presentation = avatarPresentation(name)
    val colorScheme = MaterialTheme.colorScheme
    val backgroundColors = listOf(
        colorScheme.primaryContainer,
        colorScheme.secondaryContainer,
        colorScheme.tertiaryContainer,
    )
    val contentColors = listOf(
        colorScheme.onPrimaryContainer,
        colorScheme.onSecondaryContainer,
        colorScheme.onTertiaryContainer,
    )
    val accessibleName = name?.takeIf(String::isNotBlank) ?: stringResource(R.string.list_not_informed)
    val description = stringResource(R.string.resource_avatar_description, accessibleName)

    Surface(
        modifier = modifier
            .size(44.dp)
            .semantics { contentDescription = description },
        shape = CircleShape,
        color = backgroundColors[presentation.colorIndex],
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = presentation.initials,
                color = contentColors[presentation.colorIndex],
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.testTag("resource_avatar_${resourceId.localId}"),
            )
        }
    }
}