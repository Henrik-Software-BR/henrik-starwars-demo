package software.henrik.starwarsdemo.data.local.db

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.JUnitCore
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy

class AppDatabaseMigrationTest {
    @org.junit.jupiter.api.Test
    fun `v1 database migration runs under Robolectric`() {
        val result = JUnitCore.runClasses(RobolectricMigrationCases::class.java)

        assertTrue(result.failures.joinToString("\n") { it.trace }, result.wasSuccessful())
        assertEquals(1, result.runCount)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RobolectricMigrationCases {
    @Test
    fun `migration adds Swapi schema and preserves existing notes`() {
        val context = RuntimeEnvironment.getApplication()
        val databaseName = "migration-v1-test.db"
        context.deleteDatabase(databaseName)
        val databaseFile: File = context.getDatabasePath(databaseName)
        databaseFile.parentFile?.mkdirs()

        val legacyDatabase = SQLiteDatabase.openOrCreateDatabase(databaseFile, null)
        try {
            legacyDatabase.execSQL(
                """CREATE TABLE notes (
                id TEXT NOT NULL,
                title TEXT NOT NULL,
                body TEXT NOT NULL,
                updatedAt INTEGER NOT NULL,
                syncedAt INTEGER,
                PRIMARY KEY(id)
            )""".trimIndent(),
            )
            legacyDatabase.insertOrThrow(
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
            legacyDatabase.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
            legacyDatabase.execSQL(
                "INSERT INTO room_master_table (id, identity_hash) VALUES (42, '04e0dca3954f737b9ce088d303e9f2c5')",
            )
            legacyDatabase.version = 1

            val supportDatabase = Proxy.newProxyInstance(
                SupportSQLiteDatabase::class.java.classLoader,
                arrayOf(SupportSQLiteDatabase::class.java),
                InvocationHandler { _, method, args ->
                    assertEquals("execSQL", method.name)
                    legacyDatabase.execSQL(args?.get(0) as String)
                    null
                },
            ) as SupportSQLiteDatabase
            AppDatabase.MIGRATION_1_2.migrate(supportDatabase)
            legacyDatabase.version = 2

            assertEquals(2, legacyDatabase.version)
            listOf("people", "films", "planets", "favorite", "page_state").forEach { table ->
                legacyDatabase.rawQuery("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = '$table'", null)
                    .use { assertTrue("Missing table $table", it.moveToFirst()) }
            }
            legacyDatabase.rawQuery("SELECT title, body, updatedAt FROM notes WHERE id = 'legacy-note'", null)
                .use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("Keep this note", cursor.getString(0))
                    assertEquals("v1 data", cursor.getString(1))
                    assertEquals(123L, cursor.getLong(2))
                }
        } finally {
            legacyDatabase.close()
            context.deleteDatabase(databaseName)
        }
    }
}