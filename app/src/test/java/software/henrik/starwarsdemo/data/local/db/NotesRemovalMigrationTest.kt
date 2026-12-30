package software.henrik.starwarsdemo.data.local.db

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.JUnitCore
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

class NotesRemovalMigrationTest {
    @org.junit.jupiter.api.Test
    fun `v2 to v3 removes notes and preserves Swapi data`() {
        val result = JUnitCore.runClasses(RobolectricNotesRemovalCases::class.java)

        assertTrue(result.failures.joinToString("\n") { it.trace }, result.wasSuccessful())
        assertEquals(1, result.runCount)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RobolectricNotesRemovalCases {
    @Test
    fun `migration removes only notes and supports the full version chain`() {
        val context = RuntimeEnvironment.getApplication()
        val v2DatabaseName = "migration-v2-notes-removal-test.db"
        context.deleteDatabase(v2DatabaseName)
        createVersionTwoDatabase(context.getDatabasePath(v2DatabaseName))

        val v2Database = openAppDatabase(context, v2DatabaseName)
        try {
            val migratedDatabase = v2Database.openHelper.writableDatabase
            assertEquals(3, migratedDatabase.version)
            assertTableExists(migratedDatabase, "people")
            assertTableExists(migratedDatabase, "films")
            assertTableExists(migratedDatabase, "planets")
            assertTableExists(migratedDatabase, "favorite")
            assertTableExists(migratedDatabase, "page_state")
            assertTableDoesNotExist(migratedDatabase, "notes")

            migratedDatabase.query("SELECT name, massKg FROM people WHERE localId = 'people:1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Luke Skywalker", cursor.getString(0))
                assertEquals(77.0, cursor.getDouble(1), 0.0)
            }
            migratedDatabase.query("SELECT title FROM films WHERE localId = 'films:1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("A New Hope", cursor.getString(0))
            }
            migratedDatabase.query("SELECT name FROM planets WHERE localId = 'planets:1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Tatooine", cursor.getString(0))
            }
            migratedDatabase.query("SELECT resourceType, addedAt FROM favorite WHERE localId = 'people:1'")
                .use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("PEOPLE", cursor.getString(0))
                    assertEquals(103L, cursor.getLong(1))
                }
            migratedDatabase.query(
                "SELECT fetchedAt, hasNext FROM page_state WHERE resourceType = 'PEOPLE' AND page = 1",
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(104L, cursor.getLong(0))
                assertEquals(1, cursor.getInt(1))
            }
        } finally {
            v2Database.close()
            context.deleteDatabase(v2DatabaseName)
        }

        val v1DatabaseName = "migration-v1-to-v3-notes-removal-test.db"
        context.deleteDatabase(v1DatabaseName)
        createVersionOneDatabase(context.getDatabasePath(v1DatabaseName))
        val v1Database = openAppDatabase(context, v1DatabaseName)
        try {
            val migratedDatabase = v1Database.openHelper.writableDatabase
            assertEquals(3, migratedDatabase.version)
            assertTableDoesNotExist(migratedDatabase, "notes")
            listOf("people", "films", "planets", "favorite", "page_state").forEach { table ->
                assertTableExists(migratedDatabase, table)
            }
        } finally {
            v1Database.close()
            context.deleteDatabase(v1DatabaseName)
        }
    }

    private fun openAppDatabase(context: android.content.Context, databaseName: String): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .addMigrations(*appDatabaseMigrations())
            .allowMainThreadQueries()
            .build()

    private fun appDatabaseMigrations(): Array<Migration> {
        val migrations = mutableListOf(AppDatabase.MIGRATION_1_2)
        val companion = AppDatabase::class.java.getField("Companion").get(null)
        val migration2To3 = companion.javaClass.methods
            .firstOrNull { it.name == "getMIGRATION_2_3" }
            ?.invoke(companion) as? Migration
        if (migration2To3 != null) migrations += migration2To3
        return migrations.toTypedArray()
    }

    private fun createVersionOneDatabase(databaseFile: File) {
        databaseFile.parentFile?.mkdirs()
        val database = SQLiteDatabase.openOrCreateDatabase(databaseFile, null)
        database.execSQL(
            """CREATE TABLE notes (
                id TEXT NOT NULL,
                title TEXT NOT NULL,
                body TEXT NOT NULL,
                updatedAt INTEGER NOT NULL,
                syncedAt INTEGER,
                PRIMARY KEY(id)
            )""".trimIndent(),
        )
        database.insertOrThrow(
            "notes",
            null,
            ContentValues().apply {
                put("id", "legacy-note")
                put("title", "Keep this note")
                put("body", "v1 data")
                put("updatedAt", 123L)
                putNull("syncedAt")
            },
        )
        database.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
        database.execSQL(
            "INSERT INTO room_master_table (id, identity_hash) VALUES (42, '04e0dca3954f737b9ce088d303e9f2c5')",
        )
        database.version = 1
        database.close()
    }

    private fun createVersionTwoDatabase(databaseFile: File) {
        databaseFile.parentFile?.mkdirs()
        val database = SQLiteDatabase.openOrCreateDatabase(databaseFile, null)
        database.execSQL(
            "CREATE TABLE notes (id TEXT NOT NULL, title TEXT NOT NULL, body TEXT NOT NULL, " +
                "updatedAt INTEGER NOT NULL, syncedAt INTEGER, PRIMARY KEY(id))",
        )
        database.execSQL(
            "CREATE TABLE people (localId TEXT NOT NULL, remoteId INTEGER NOT NULL, name TEXT NOT NULL, " +
                "heightCm INTEGER, massKg REAL, birthYear TEXT, gender TEXT, homeworldId INTEGER, " +
                "filmIds TEXT NOT NULL, page INTEGER, fetchedAt INTEGER NOT NULL, PRIMARY KEY(localId))",
        )
        database.execSQL("CREATE INDEX index_people_name ON people (name)")
        database.execSQL(
            "CREATE TABLE films (localId TEXT NOT NULL, remoteId INTEGER NOT NULL, title TEXT NOT NULL, " +
                "episodeId INTEGER NOT NULL, openingCrawl TEXT, director TEXT, producer TEXT, releaseDate TEXT, " +
                "characterIds TEXT NOT NULL, planetIds TEXT NOT NULL, page INTEGER, fetchedAt INTEGER NOT NULL, " +
                "PRIMARY KEY(localId))",
        )
        database.execSQL("CREATE INDEX index_films_title ON films (title)")
        database.execSQL(
            "CREATE TABLE planets (localId TEXT NOT NULL, remoteId INTEGER NOT NULL, name TEXT NOT NULL, " +
                "rotationPeriodHours INTEGER, orbitalPeriodDays INTEGER, diameterKm INTEGER, climate TEXT, " +
                "gravity TEXT, terrain TEXT, surfaceWaterPercent REAL, population INTEGER, residentIds TEXT NOT NULL, " +
                "filmIds TEXT NOT NULL, page INTEGER, fetchedAt INTEGER NOT NULL, PRIMARY KEY(localId))",
        )
        database.execSQL("CREATE INDEX index_planets_name ON planets (name)")
        database.execSQL(
            "CREATE TABLE favorite (localId TEXT NOT NULL, resourceType TEXT NOT NULL, addedAt INTEGER NOT NULL, " +
                "PRIMARY KEY(localId))",
        )
        database.execSQL("CREATE INDEX index_favorite_resourceType_addedAt ON favorite (resourceType, addedAt)")
        database.execSQL(
            "CREATE TABLE page_state (resourceType TEXT NOT NULL, page INTEGER NOT NULL, fetchedAt INTEGER NOT NULL, " +
                "hasNext INTEGER NOT NULL, PRIMARY KEY(resourceType, page))",
        )
        database.insertOrThrow(
            "notes",
            null,
            ContentValues().apply {
                put("id", "legacy-note")
                put("title", "Delete this note")
                put("body", "v2 data")
                put("updatedAt", 123L)
                putNull("syncedAt")
            },
        )
        database.execSQL(
            "INSERT INTO people VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            arrayOf<Any>("people:1", 1, "Luke Skywalker", 172, 77.0, "19BBY", "male", 1, "films:1", 1, 100L),
        )
        database.execSQL(
            "INSERT INTO films VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            arrayOf<Any>("films:1", 1, "A New Hope", 4, "crawl", "George Lucas", "Gary Kurtz", "1977-05-25", "people:1", "planets:1", 1, 101L),
        )
        database.execSQL(
            "INSERT INTO planets VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            arrayOf<Any>("planets:1", 1, "Tatooine", 23, 304, 10465, "arid", "1 standard", "desert", 1.0, 200000, "people:1", "films:1", 1, 102L),
        )
        database.execSQL("INSERT INTO favorite VALUES (?, ?, ?)", arrayOf<Any>("people:1", "PEOPLE", 103L))
        database.execSQL("INSERT INTO page_state VALUES (?, ?, ?, ?)", arrayOf<Any>("PEOPLE", 1, 104L, 1))
        database.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
        database.execSQL(
            "INSERT INTO room_master_table (id, identity_hash) VALUES (42, 'f507cde2d95cf757e64da5d864684308')",
        )
        database.version = 2
        database.close()
    }

    private fun assertTableExists(database: SupportSQLiteDatabase, table: String) {
        database.query("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = '$table'").use {
            assertTrue("Missing table $table", it.moveToFirst())
        }
    }

    private fun assertTableDoesNotExist(database: SupportSQLiteDatabase, table: String) {
        database.query("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = '$table'").use {
            assertFalse("Unexpected table $table", it.moveToFirst())
        }
    }
}