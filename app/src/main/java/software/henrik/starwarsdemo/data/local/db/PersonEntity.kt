package software.henrik.starwarsdemo.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "people", indices = [Index(value = ["name"])])
data class PersonEntity(
    @PrimaryKey val localId: String,
    val remoteId: Int,
    val name: String,
    val heightCm: Int?,
    val massKg: Double?,
    val birthYear: String?,
    val gender: String?,
    val homeworldId: Int?,
    val filmIds: List<Int>,
    val page: Int?,
    val fetchedAt: Long,
)