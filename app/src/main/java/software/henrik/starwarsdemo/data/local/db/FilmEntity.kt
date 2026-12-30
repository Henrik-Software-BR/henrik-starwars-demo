package software.henrik.starwarsdemo.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "films", indices = [Index(value = ["title"])])
data class FilmEntity(
    @PrimaryKey val localId: String,
    val remoteId: Int,
    val title: String,
    val episodeId: Int,
    val openingCrawl: String?,
    val director: String?,
    val producer: String?,
    val releaseDate: String?,
    val characterIds: List<Int>,
    val planetIds: List<Int>,
    val page: Int?,
    val fetchedAt: Long,
)