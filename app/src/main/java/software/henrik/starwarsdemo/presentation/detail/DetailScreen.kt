package software.henrik.starwarsdemo.presentation.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.util.Locale
import software.henrik.starwarsdemo.R
import software.henrik.starwarsdemo.domain.model.FilmDetail
import software.henrik.starwarsdemo.domain.model.PersonDetail
import software.henrik.starwarsdemo.domain.model.PlanetDetail
import software.henrik.starwarsdemo.domain.model.RelatedEntity

@Composable
fun DetailScreen(
    state: DetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    when (state) {
        DetailUiState.Loading -> DetailPage(
            screenTag = "detail_loading",
            onBack = onBack,
        ) {
            val loadingDescription = stringResource(R.string.detail_loading)
            CircularProgressIndicator(
                modifier = Modifier.semantics {
                    contentDescription = loadingDescription
                },
            )
        }
        is DetailUiState.PersonContent -> PersonDetailScreen(state.detail, onBack)
        is DetailUiState.FilmContent -> FilmDetailScreen(state.detail, onBack)
        is DetailUiState.PlanetContent -> PlanetDetailScreen(state.detail, onBack)
        DetailUiState.Error -> DetailPage(
            screenTag = "detail_error",
            onBack = onBack,
        ) {
            Text(stringResource(R.string.detail_error))
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier.testTag("detail_retry"),
            ) {
                Text(stringResource(R.string.detail_retry))
            }
        }
    }
}

@Composable
fun PersonDetailScreen(
    detail: PersonDetail,
    onBack: () -> Unit,
) {
    val person = detail.person
    DetailPage(
        title = displayValue(person.name),
        screenTag = "person_detail_screen",
        onBack = onBack,
    ) {
        DetailField("height", R.string.detail_person_height, numericValue(person.heightCm)?.let {
            stringResource(R.string.detail_person_height_value, it)
        } ?: stringResource(R.string.detail_not_informed))
        DetailField("mass", R.string.detail_person_mass, numericValue(person.massKg)?.let {
            stringResource(R.string.detail_person_mass_value, it)
        } ?: stringResource(R.string.detail_not_informed))
        DetailField("birth_year", R.string.detail_person_birth_year, displayValue(person.birthYear))
        DetailField("gender", R.string.detail_person_gender, displayGender(person.gender))
        RelatedSection(
            label = R.string.detail_person_homeworld,
            relationTag = "homeworld",
            relations = listOfNotNull(detail.homeworld),
        )
        RelatedSection(
            label = R.string.detail_person_films,
            relationTag = "film",
            relations = detail.films,
        )
    }
}

@Composable
fun FilmDetailScreen(
    detail: FilmDetail,
    onBack: () -> Unit,
) {
    val film = detail.film
    DetailPage(
        title = displayValue(film.title),
        screenTag = "film_detail_screen",
        onBack = onBack,
    ) {
        DetailField("episode", R.string.detail_film_episode, film.episodeId.toString())
        DetailField("opening_crawl", R.string.detail_film_opening_crawl, displayValue(film.openingCrawl))
        DetailField("director", R.string.detail_film_director, displayValue(film.director))
        DetailField("producer", R.string.detail_film_producer, displayValue(film.producer))
        DetailField("release_date", R.string.detail_film_release_date, displayValue(film.releaseDate))
        RelatedSection(
            label = R.string.detail_film_characters,
            relationTag = "character",
            relations = detail.characters,
        )
        RelatedSection(
            label = R.string.detail_film_planets,
            relationTag = "planet",
            relations = detail.planets,
        )
    }
}

@Composable
fun PlanetDetailScreen(
    detail: PlanetDetail,
    onBack: () -> Unit,
) {
    val planet = detail.planet
    DetailPage(
        title = displayValue(planet.name),
        screenTag = "planet_detail_screen",
        onBack = onBack,
    ) {
        DetailField(
            "rotation_period",
            R.string.detail_planet_rotation_period,
            numericValue(planet.rotationPeriodHours)?.let {
                stringResource(R.string.detail_planet_rotation_period_value, it)
            } ?: stringResource(R.string.detail_not_informed),
        )
        DetailField(
            "orbital_period",
            R.string.detail_planet_orbital_period,
            numericValue(planet.orbitalPeriodDays)?.let {
                stringResource(R.string.detail_planet_orbital_period_value, it)
            } ?: stringResource(R.string.detail_not_informed),
        )
        DetailField(
            "diameter",
            R.string.detail_planet_diameter,
            numericValue(planet.diameterKm)?.let {
                stringResource(R.string.detail_planet_diameter_value, it)
            } ?: stringResource(R.string.detail_not_informed),
        )
        DetailField("climate", R.string.detail_planet_climate, displayValue(planet.climate))
        DetailField("gravity", R.string.detail_planet_gravity, displayValue(planet.gravity))
        DetailField("terrain", R.string.detail_planet_terrain, displayValue(planet.terrain))
        DetailField(
            "surface_water",
            R.string.detail_planet_surface_water,
            numericValue(planet.surfaceWaterPercent)?.let {
                stringResource(R.string.detail_planet_surface_water_value, it)
            } ?: stringResource(R.string.detail_not_informed),
        )
        DetailField(
            "population",
            R.string.detail_planet_population,
            numericValue(planet.population) ?: stringResource(R.string.detail_not_informed),
        )
        RelatedSection(
            label = R.string.detail_planet_residents,
            relationTag = "resident",
            relations = detail.residents,
        )
        RelatedSection(
            label = R.string.detail_planet_films,
            relationTag = "film",
            relations = detail.films,
        )
    }
}

@Composable
private fun DetailPage(
    title: String? = null,
    screenTag: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag(screenTag),
    ) {
        Button(
            onClick = onBack,
            modifier = Modifier.testTag("detail_back"),
        ) {
            Text(stringResource(R.string.detail_back))
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            title?.let { Text(it, style = MaterialTheme.typography.headlineSmall) }
            content()
        }
    }
}

@Composable
private fun DetailField(
    tag: String,
    label: Int,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("detail_field_$tag"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(stringResource(label), modifier = Modifier.weight(1f))
        Text(
            value,
            modifier = Modifier
                .weight(1f)
                .testTag("detail_field_${tag}_value"),
        )
    }
}

@Composable
private fun RelatedSection(
    label: Int,
    relationTag: String,
    relations: List<RelatedEntity>,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
        if (relations.isEmpty()) {
            Text(stringResource(R.string.detail_not_informed))
        } else {
            relations.forEach { relation ->
                when (relation) {
                    is RelatedEntity.Available -> Text(
                        displayValue(relation.resource.displayName),
                        modifier = Modifier.testTag("detail_relation_available_$relationTag"),
                    )
                    is RelatedEntity.Unavailable -> Text(
                        stringResource(R.string.detail_relation_unavailable),
                        modifier = Modifier.testTag("detail_relation_unavailable"),
                    )
                    is RelatedEntity.Resolving -> {
                        val loadingDescription = stringResource(R.string.detail_relation_loading)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .height(20.dp)
                                    .semantics {
                                        contentDescription = loadingDescription
                                    },
                                strokeWidth = 2.dp,
                            )
                            Text(loadingDescription)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun displayValue(value: String?): String {
    val normalized = value?.trim()
    return if (
        normalized.isNullOrEmpty() ||
        normalized.equals("unknown", ignoreCase = true) ||
        normalized.equals("n/a", ignoreCase = true)
    ) {
        stringResource(R.string.detail_not_informed)
    } else {
        normalized
    }
}

@Composable
private fun displayGender(value: String?): String = when (value?.trim()?.lowercase(Locale.ROOT)) {
    "male" -> stringResource(R.string.people_gender_male)
    "female" -> stringResource(R.string.people_gender_female)
    else -> displayValue(value)
}

private fun numericValue(value: Number?): String? = value?.let {
    NumberFormat.getNumberInstance(Locale("pt", "BR")).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }.format(it)
}