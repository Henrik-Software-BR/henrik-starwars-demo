package software.henrik.starwarsdemo.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "planets", indices = [Index(value = ["name"])])
data class PlanetEntity(
    @PrimaryKey val localId: String,
    val remoteId: Int,
    val name: String,
    val rotationPeriodHours: Int?,
    val orbitalPeriodDays: Int?,
    val diameterKm: Int?,
    val climate: String?,
    val gravity: String?,
    val terrain: String?,
    val surfaceWaterPercent: Double?,
    val population: Long?,
    val residentIds: List<Int>,
    val filmIds: List<Int>,
    val page: Int?,
    val fetchedAt: Long,
)