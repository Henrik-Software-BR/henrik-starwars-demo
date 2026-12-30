package software.henrik.starwarsdemo.domain.model

data class PersonDetail(
    val person: Person,
    val homeworld: RelatedEntity?,
    val films: List<RelatedEntity>,
)

data class FilmDetail(
    val film: Film,
    val characters: List<RelatedEntity>,
    val planets: List<RelatedEntity>,
)

data class PlanetDetail(
    val planet: Planet,
    val residents: List<RelatedEntity>,
    val films: List<RelatedEntity>,
)