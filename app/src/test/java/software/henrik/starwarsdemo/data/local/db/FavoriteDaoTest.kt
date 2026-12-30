package software.henrik.starwarsdemo.data.local.db

import androidx.room.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.JUnitCore
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import software.henrik.starwarsdemo.domain.model.ResourceType

class FavoriteDaoTest {
    @org.junit.jupiter.api.Test
    fun `Room favorite acceptance cases run under Robolectric`() {
        val result = JUnitCore.runClasses(RobolectricFavoriteDaoCases::class.java)

        assertTrue(result.failures.joinToString("\n") { it.trace }, result.wasSuccessful())
        assertEquals(2, result.runCount)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RobolectricFavoriteDaoCases {
    @Test
    fun `favorites are observed by type with newest first`() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        try {
            database.favoriteDao().upsertAll(
                listOf(
                    FavoriteEntity("people:1", ResourceType.PEOPLE, 100L),
                    FavoriteEntity("people:2", ResourceType.PEOPLE, 300L),
                    FavoriteEntity("films:1", ResourceType.FILMS, 400L),
                    FavoriteEntity("planets:1", ResourceType.PLANETS, 200L),
                ),
            )

            assertEquals(
                listOf("people:2", "people:1"),
                database.favoriteDao().observeByType(ResourceType.PEOPLE).first().map(FavoriteEntity::localId),
            )
            assertEquals(
                listOf("films:1"),
                database.favoriteDao().observeByType(ResourceType.FILMS).first().map(FavoriteEntity::localId),
            )
            assertEquals(
                listOf("planets:1"),
                database.favoriteDao().observeByType(ResourceType.PLANETS).first().map(FavoriteEntity::localId),
            )
            assertNotNull(database.favoriteDao().getById("people:1"))
            assertNull(database.favoriteDao().getById("people:missing"))
        } finally {
            database.close()
        }
    }

    @Test
    fun `favorite remains after Room database is reopened`() = runBlocking {
        val databaseName = "favorite-recreation-test.db"
        val context = RuntimeEnvironment.getApplication()
        context.deleteDatabase(databaseName)

        val firstDatabase = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            databaseName,
        ).allowMainThreadQueries().build()
        try {
            firstDatabase.favoriteDao().upsert(
                FavoriteEntity("people:1", ResourceType.PEOPLE, 123L),
            )
        } finally {
            firstDatabase.close()
        }

        val reopenedDatabase = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            databaseName,
        ).allowMainThreadQueries().build()
        try {
            assertEquals(
                listOf(FavoriteEntity("people:1", ResourceType.PEOPLE, 123L)),
                reopenedDatabase.favoriteDao().observeByType(ResourceType.PEOPLE).first(),
            )
        } finally {
            reopenedDatabase.close()
            context.deleteDatabase(databaseName)
        }
    }
}