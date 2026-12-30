package software.henrik.starwarsdemo.data.mapper

import software.henrik.starwarsdemo.data.local.db.FilmEntity
import software.henrik.starwarsdemo.data.local.db.PersonEntity
import software.henrik.starwarsdemo.data.local.db.PlanetEntity
import software.henrik.starwarsdemo.data.remote.dto.SwapiFilmDto
import software.henrik.starwarsdemo.data.remote.dto.SwapiPersonDto
import software.henrik.starwarsdemo.data.remote.dto.SwapiPlanetDto
import software.henrik.starwarsdemo.domain.model.Film
import software.henrik.starwarsdemo.domain.model.Person
import software.henrik.starwarsdemo.domain.model.Planet
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.util.StringNormalizer
import software.henrik.starwarsdemo.domain.util.UrlIdParser

class SwapiMapper {
    fun mapPerson(
        id: Int,
        name: String?,
        height: String?,
        mass: String?,
        birthYear: String?,
        gender: String?,
        homeworld: String?,
        films: List<String>,
    ) = Person(
        id = ResourceId(ResourceType.PEOPLE, id),
        name = StringNormalizer.normalizeText(name),
        heightCm = StringNormalizer.parseInt(height),
        massKg = StringNormalizer.parseDouble(mass),
        birthYear = StringNormalizer.normalizeText(birthYear),
        gender = StringNormalizer.normalizeText(gender),
        homeworldId = parseRelation(homeworld, ResourceType.PLANETS),
        filmIds = parseRelations(films, ResourceType.FILMS),
    )

    fun mapFilm(
        id: Int,
        title: String?,
        episodeId: Int,
        openingCrawl: String?,
        director: String?,
        producer: String?,
        releaseDate: String?,
        characters: List<String>,
        planets: List<String>,
    ) = Film(
        id = ResourceId(ResourceType.FILMS, id),
        title = StringNormalizer.normalizeText(title),
        episodeId = episodeId,
        openingCrawl = StringNormalizer.normalizeText(openingCrawl),
        director = StringNormalizer.normalizeText(director),
        producer = StringNormalizer.normalizeText(producer),
        releaseDate = StringNormalizer.normalizeText(releaseDate),
        characterIds = parseRelations(characters, ResourceType.PEOPLE),
        planetIds = parseRelations(planets, ResourceType.PLANETS),
    )

    fun mapPlanet(
        id: Int,
        name: String?,
        rotationPeriod: String?,
        orbitalPeriod: String?,
        diameter: String?,
        climate: String?,
        gravity: String?,
        terrain: String?,
        surfaceWater: String?,
        population: String?,
        residents: List<String>,
        films: List<String>,
    ) = Planet(
        id = ResourceId(ResourceType.PLANETS, id),
        name = StringNormalizer.normalizeText(name),
        rotationPeriodHours = StringNormalizer.parseInt(rotationPeriod),
        orbitalPeriodDays = StringNormalizer.parseInt(orbitalPeriod),
        diameterKm = StringNormalizer.parseInt(diameter),
        climate = StringNormalizer.normalizeText(climate),
        gravity = StringNormalizer.normalizeText(gravity),
        terrain = StringNormalizer.normalizeText(terrain),
        surfaceWaterPercent = StringNormalizer.parseDouble(surfaceWater),
        population = StringNormalizer.parseLong(population),
        residentIds = parseRelations(residents, ResourceType.PEOPLE),
        filmIds = parseRelations(films, ResourceType.FILMS),
    )

    fun mapPersonEntity(
        id: Int,
        dto: SwapiPersonDto,
        page: Int?,
        fetchedAt: Long,
    ): PersonEntity = toEntity(
        mapPerson(
            id = id,
            name = dto.name,
            height = dto.height,
            mass = dto.mass,
            birthYear = dto.birthYear,
            gender = dto.gender,
            homeworld = dto.homeworld,
            films = dto.films,
        ),
        page,
        fetchedAt,
    )

    fun mapFilmEntity(
        id: Int,
        dto: SwapiFilmDto,
        page: Int?,
        fetchedAt: Long,
    ): FilmEntity = toEntity(
        mapFilm(
            id = id,
            title = dto.title,
            episodeId = dto.episodeId ?: 0,
            openingCrawl = dto.openingCrawl,
            director = dto.director,
            producer = dto.producer,
            releaseDate = dto.releaseDate,
            characters = dto.characters,
            planets = dto.planets,
        ),
        page,
        fetchedAt,
    )

    fun mapPlanetEntity(
        id: Int,
        dto: SwapiPlanetDto,
        page: Int?,
        fetchedAt: Long,
    ): PlanetEntity = toEntity(
        mapPlanet(
            id = id,
            name = dto.name,
            rotationPeriod = dto.rotationPeriod,
            orbitalPeriod = dto.orbitalPeriod,
            diameter = dto.diameter,
            climate = dto.climate,
            gravity = dto.gravity,
            terrain = dto.terrain,
            surfaceWater = dto.surfaceWater,
            population = dto.population,
            residents = dto.residents,
            films = dto.films,
        ),
        page,
        fetchedAt,
    )

    fun mapPerson(entity: PersonEntity) = Person(
        id = ResourceId(ResourceType.PEOPLE, entity.remoteId),
        name = StringNormalizer.normalizeText(entity.name),
        heightCm = entity.heightCm,
        massKg = entity.massKg,
        birthYear = StringNormalizer.normalizeText(entity.birthYear),
        gender = StringNormalizer.normalizeText(entity.gender),
        homeworldId = entity.homeworldId?.let { ResourceId(ResourceType.PLANETS, it) },
        filmIds = entity.filmIds.map { ResourceId(ResourceType.FILMS, it) },
    )

    fun mapFilm(entity: FilmEntity) = Film(
        id = ResourceId(ResourceType.FILMS, entity.remoteId),
        title = StringNormalizer.normalizeText(entity.title),
        episodeId = entity.episodeId,
        openingCrawl = StringNormalizer.normalizeText(entity.openingCrawl),
        director = StringNormalizer.normalizeText(entity.director),
        producer = StringNormalizer.normalizeText(entity.producer),
        releaseDate = StringNormalizer.normalizeText(entity.releaseDate),
        characterIds = entity.characterIds.map { ResourceId(ResourceType.PEOPLE, it) },
        planetIds = entity.planetIds.map { ResourceId(ResourceType.PLANETS, it) },
    )

    fun mapPlanet(entity: PlanetEntity) = Planet(
        id = ResourceId(ResourceType.PLANETS, entity.remoteId),
        name = StringNormalizer.normalizeText(entity.name),
        rotationPeriodHours = entity.rotationPeriodHours,
        orbitalPeriodDays = entity.orbitalPeriodDays,
        diameterKm = entity.diameterKm,
        climate = StringNormalizer.normalizeText(entity.climate),
        gravity = StringNormalizer.normalizeText(entity.gravity),
        terrain = StringNormalizer.normalizeText(entity.terrain),
        surfaceWaterPercent = entity.surfaceWaterPercent,
        population = entity.population,
        residentIds = entity.residentIds.map { ResourceId(ResourceType.PEOPLE, it) },
        filmIds = entity.filmIds.map { ResourceId(ResourceType.FILMS, it) },
    )

    private fun toEntity(person: Person, page: Int?, fetchedAt: Long) = PersonEntity(
        localId = person.id.localId,
        remoteId = person.id.remoteId,
        name = person.name.orEmpty(),
        heightCm = person.heightCm,
        massKg = person.massKg,
        birthYear = person.birthYear,
        gender = person.gender,
        homeworldId = person.homeworldId?.remoteId,
        filmIds = person.filmIds.map { it.remoteId },
        page = page,
        fetchedAt = fetchedAt,
    )

    private fun toEntity(film: Film, page: Int?, fetchedAt: Long) = FilmEntity(
        localId = film.id.localId,
        remoteId = film.id.remoteId,
        title = film.title.orEmpty(),
        episodeId = film.episodeId,
        openingCrawl = film.openingCrawl,
        director = film.director,
        producer = film.producer,
        releaseDate = film.releaseDate,
        characterIds = film.characterIds.map { it.remoteId },
        planetIds = film.planetIds.map { it.remoteId },
        page = page,
        fetchedAt = fetchedAt,
    )

    private fun toEntity(planet: Planet, page: Int?, fetchedAt: Long) = PlanetEntity(
        localId = planet.id.localId,
        remoteId = planet.id.remoteId,
        name = planet.name.orEmpty(),
        rotationPeriodHours = planet.rotationPeriodHours,
        orbitalPeriodDays = planet.orbitalPeriodDays,
        diameterKm = planet.diameterKm,
        climate = planet.climate,
        gravity = planet.gravity,
        terrain = planet.terrain,
        surfaceWaterPercent = planet.surfaceWaterPercent,
        population = planet.population,
        residentIds = planet.residentIds.map { it.remoteId },
        filmIds = planet.filmIds.map { it.remoteId },
        page = page,
        fetchedAt = fetchedAt,
    )

    private fun parseRelations(urls: List<String>, type: ResourceType) = urls.mapNotNull { url ->
        parseRelation(url, type)
    }

    private fun parseRelation(url: String?, type: ResourceType): ResourceId? =
        UrlIdParser.parse(url)?.let { ResourceId(type, it) }
}