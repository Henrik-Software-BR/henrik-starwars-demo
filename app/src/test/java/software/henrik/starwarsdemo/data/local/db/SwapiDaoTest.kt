package software.henrik.starwarsdemo.data.local.db

import androidx.room.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.JUnitCore
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import software.henrik.starwarsdemo.domain.model.ResourceType

class SwapiDaoTest {
    @org.junit.jupiter.api.Test
    fun `Room DAO acceptance cases run under Robolectric`() {
        val result = JUnitCore.runClasses(RobolectricSwapiDaoCases::class.java)

        assertTrue(result.failures.joinToString("\n") { it.trace }, result.wasSuccessful())
        assertEquals(7, result.runCount)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RobolectricSwapiDaoCases {
    private val database: AppDatabase by lazy {
        Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @Test
    fun `resource tables keep same remote id under typed local ids and convert relations`() = runBlocking {
        database.peopleDao().upsertAll(listOf(person(page = 1)))
        database.filmsDao().upsertAll(listOf(film(page = 1)))
        database.planetsDao().upsertAll(listOf(planet(page = 1)))

        assertNotNull(database.peopleDao().getById("people:1"))
        assertEquals(listOf(1, 2), database.filmsDao().getById("films:1")?.characterIds)
        assertEquals(listOf(3), database.planetsDao().getById("planets:1")?.residentIds)
    }

    @Test
    fun `search upsert preserves page and entity freshness is independent of page state`() = runBlocking {
        database.peopleDao().upsertAll(listOf(person(page = 2, fetchedAt = 100L)))
        database.pageStateDao().upsert(PageStateEntity(ResourceType.PEOPLE, 2, 150L, true))

        database.peopleDao().upsertSearch(person(name = "Updated Luke", page = 9, fetchedAt = 200L))

        assertEquals(2, database.peopleDao().getById("people:1")?.page)
        assertEquals(200L, database.peopleDao().getById("people:1")?.fetchedAt)
        assertEquals(150L, database.pageStateDao().get(ResourceType.PEOPLE, 2)?.fetchedAt)
    }

    @Test
    fun `search only entity keeps null page and does not create page state`() = runBlocking {
        database.peopleDao().upsertSearch(person(page = 1))

        assertNull(database.peopleDao().getById("people:1")?.page)
        assertNull(database.pageStateDao().get(ResourceType.PEOPLE, 1))
    }

    @Test
    fun `page entities and state roll back together when page state write fails`() = runBlocking {
        database.openHelper.writableDatabase.execSQL(
            """CREATE TRIGGER reject_page_state BEFORE INSERT ON page_state
                BEGIN SELECT RAISE(ABORT, 'rejected by test'); END""".trimIndent(),
        )

        assertThrows(RuntimeException::class.java) {
            runBlocking {
                database.peopleDao().upsertPage(
                    listOf(person(page = 3)),
                    PageStateEntity(ResourceType.PEOPLE, 3, 300L, true),
                )
            }
        }

        assertNull(database.peopleDao().getById("people:1"))
        assertNull(database.pageStateDao().get(ResourceType.PEOPLE, 3))
    }

    @Test
    fun `favorites are grouped by resource and newest first`() = runBlocking {
        database.favoriteDao().upsertAll(
            listOf(
                FavoriteEntity("people:1", ResourceType.PEOPLE, 100L),
                FavoriteEntity("people:2", ResourceType.PEOPLE, 300L),
                FavoriteEntity("films:1", ResourceType.FILMS, 400L),
            ),
        )

        val people = database.favoriteDao().observeByType(ResourceType.PEOPLE).first()

        assertEquals(listOf("people:2", "people:1"), people.map(FavoriteEntity::localId))
        assertTrue(people.zipWithNext().all { (newer, older) -> newer.addedAt >= older.addedAt })
        assertFalse(people.any { it.resourceType == ResourceType.FILMS })
    }

    @Test
    fun `search and favorite indexes and page state composite key are present`() = runBlocking {
        val sqlite = database.openHelper.writableDatabase

        assertTrue(indexColumns("people").contains(listOf("name")))
        assertTrue(indexColumns("films").contains(listOf("title")))
        assertTrue(indexColumns("planets").contains(listOf("name")))
        assertTrue(indexColumns("favorite").contains(listOf("resourceType", "addedAt")))

        val primaryKeyColumns = mutableListOf<Pair<Int, String>>()
        sqlite.query("PRAGMA table_info(page_state)").use { cursor ->
            while (cursor.moveToNext()) {
                val primaryKeyOrder = cursor.getInt(5)
                if (primaryKeyOrder > 0) {
                    primaryKeyColumns += primaryKeyOrder to cursor.getString(1)
                }
            }
        }
        assertEquals(listOf("resourceType", "page"), primaryKeyColumns.sortedBy { it.first }.map { it.second })

        database.pageStateDao().upsert(PageStateEntity(ResourceType.PEOPLE, 1, 100L, false))
        database.pageStateDao().upsert(PageStateEntity(ResourceType.FILMS, 1, 200L, true))
        assertEquals(100L, database.pageStateDao().get(ResourceType.PEOPLE, 1)?.fetchedAt)
        assertEquals(200L, database.pageStateDao().get(ResourceType.FILMS, 1)?.fetchedAt)
    }

    @Test
    fun `page state derives has next from the response next url`() {
        val lastPage = PageStateEntity.fromNext(ResourceType.PEOPLE, 1, 100L, null)
        val continuingPage = PageStateEntity.fromNext(
            ResourceType.PEOPLE,
            1,
            100L,
            "https://swapi.dev/api/people/?page=2",
        )

        assertFalse(lastPage.hasNext)
        assertTrue(continuingPage.hasNext)
    }

    private fun indexColumns(table: String): Set<List<String>> {
        val sqlite = database.openHelper.writableDatabase
        val indexes = mutableSetOf<List<String>>()
        sqlite.query("PRAGMA index_list(`$table`)").use { cursor ->
            while (cursor.moveToNext()) {
                val indexName = cursor.getString(1)
                val columns = mutableListOf<String>()
                sqlite.query("PRAGMA index_info(`$indexName`)").use { indexCursor ->
                    while (indexCursor.moveToNext()) {
                        columns += indexCursor.getString(2)
                    }
                }
                indexes += columns
            }
        }
        return indexes
    }

    private fun person(
        name: String = "Luke Skywalker",
        page: Int?,
        fetchedAt: Long = 100L,
    ) = PersonEntity(
        localId = "people:1",
        remoteId = 1,
        name = name,
        heightCm = 172,
        massKg = 77.0,
        birthYear = "19BBY",
        gender = "male",
        homeworldId = 1,
        filmIds = listOf(1, 2),
        page = page,
        fetchedAt = fetchedAt,
    )

    private fun film(page: Int?) = FilmEntity(
        localId = "films:1",
        remoteId = 1,
        title = "A New Hope",
        episodeId = 4,
        openingCrawl = "A long time ago...",
        director = "George Lucas",
        producer = "Gary Kurtz",
        releaseDate = "1977-05-25",
        characterIds = listOf(1, 2),
        planetIds = listOf(1),
        page = page,
        fetchedAt = 100L,
    )

    private fun planet(page: Int?) = PlanetEntity(
        localId = "planets:1",
        remoteId = 1,
        name = "Tatooine",
        rotationPeriodHours = 23,
        orbitalPeriodDays = 304,
        diameterKm = 10465,
        climate = "arid",
        gravity = "1 standard",
        terrain = "desert",
        surfaceWaterPercent = 1.0,
        population = 200000L,
        residentIds = listOf(3),
        filmIds = listOf(1),
        page = page,
        fetchedAt = 100L,
    )
}