package software.henrik.starwarsdemo.data.local.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface FilmsDao {
    @Query("SELECT * FROM films WHERE page = :page")
    fun observePage(page: Int): Flow<List<FilmEntity>>

    @Query("SELECT * FROM films WHERE localId = :localId")
    suspend fun getById(localId: String): FilmEntity?

    @Query("SELECT * FROM films WHERE localId = :localId")
    fun observeById(localId: String): Flow<FilmEntity?>

    @Upsert
    suspend fun upsertAll(entities: List<FilmEntity>)

    @Upsert
    suspend fun upsert(entity: FilmEntity)

    @Query("SELECT * FROM films WHERE title LIKE '%' || :query || '%' COLLATE NOCASE")
    suspend fun searchLocal(query: String): List<FilmEntity>

    @Transaction
    suspend fun upsertSearch(entity: FilmEntity) {
        val existingPage = getById(entity.localId)?.page
        upsert(entity.copy(page = existingPage))
    }

    @Transaction
    suspend fun upsertSearch(entities: List<FilmEntity>) {
        entities.forEach { upsertSearch(it) }
    }

    @Upsert
    suspend fun upsertPageState(entity: PageStateEntity)

    @Transaction
    suspend fun upsertPage(entities: List<FilmEntity>, pageState: PageStateEntity) {
        upsertAll(entities)
        upsertPageState(pageState)
    }
}