package software.henrik.starwarsdemo.data.local.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PlanetsDao {
    @Query("SELECT * FROM planets WHERE page = :page")
    fun observePage(page: Int): Flow<List<PlanetEntity>>

    @Query("SELECT * FROM planets WHERE localId = :localId")
    suspend fun getById(localId: String): PlanetEntity?

    @Query("SELECT * FROM planets WHERE localId = :localId")
    fun observeById(localId: String): Flow<PlanetEntity?>

    @Upsert
    suspend fun upsertAll(entities: List<PlanetEntity>)

    @Upsert
    suspend fun upsert(entity: PlanetEntity)

    @Query("SELECT * FROM planets WHERE name LIKE '%' || :query || '%' COLLATE NOCASE")
    suspend fun searchLocal(query: String): List<PlanetEntity>

    @Transaction
    suspend fun upsertSearch(entity: PlanetEntity) {
        val existingPage = getById(entity.localId)?.page
        upsert(entity.copy(page = existingPage))
    }

    @Transaction
    suspend fun upsertSearch(entities: List<PlanetEntity>) {
        entities.forEach { upsertSearch(it) }
    }

    @Upsert
    suspend fun upsertPageState(entity: PageStateEntity)

    @Transaction
    suspend fun upsertPage(entities: List<PlanetEntity>, pageState: PageStateEntity) {
        upsertAll(entities)
        upsertPageState(pageState)
    }
}