package software.henrik.starwarsdemo.data.local.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PeopleDao {
    @Query("SELECT * FROM people WHERE page = :page")
    fun observePage(page: Int): Flow<List<PersonEntity>>

    @Query("SELECT * FROM people WHERE localId = :localId")
    suspend fun getById(localId: String): PersonEntity?

    @Query("SELECT * FROM people WHERE localId = :localId")
    fun observeById(localId: String): Flow<PersonEntity?>

    @Upsert
    suspend fun upsertAll(entities: List<PersonEntity>)

    @Upsert
    suspend fun upsert(entity: PersonEntity)

    @Query("SELECT * FROM people WHERE name LIKE '%' || :query || '%' COLLATE NOCASE")
    suspend fun searchLocal(query: String): List<PersonEntity>

    @Transaction
    suspend fun upsertSearch(entity: PersonEntity) {
        val existingPage = getById(entity.localId)?.page
        upsert(entity.copy(page = existingPage))
    }

    @Transaction
    suspend fun upsertSearch(entities: List<PersonEntity>) {
        entities.forEach { upsertSearch(it) }
    }

    @Upsert
    suspend fun upsertPageState(entity: PageStateEntity)

    @Transaction
    suspend fun upsertPage(entities: List<PersonEntity>, pageState: PageStateEntity) {
        upsertAll(entities)
        upsertPageState(pageState)
    }
}