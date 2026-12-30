package software.henrik.starwarsdemo.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PersonEntity::class,
        FilmEntity::class,
        PlanetEntity::class,
        FavoriteEntity::class,
        PageStateEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
@TypeConverters(SwapiConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun peopleDao(): PeopleDao
    abstract fun filmsDao(): FilmsDao
    abstract fun planetsDao(): PlanetsDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun pageStateDao(): PageStateDao

    companion object {
        const val NAME = "henrik.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `people` (`localId` TEXT NOT NULL, `remoteId` INTEGER NOT NULL, `name` TEXT NOT NULL, `heightCm` INTEGER, `massKg` REAL, `birthYear` TEXT, `gender` TEXT, `homeworldId` INTEGER, `filmIds` TEXT NOT NULL, `page` INTEGER, `fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`localId`))""",
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `films` (`localId` TEXT NOT NULL, `remoteId` INTEGER NOT NULL, `title` TEXT NOT NULL, `episodeId` INTEGER NOT NULL, `openingCrawl` TEXT, `director` TEXT, `producer` TEXT, `releaseDate` TEXT, `characterIds` TEXT NOT NULL, `planetIds` TEXT NOT NULL, `page` INTEGER, `fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`localId`))""",
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `planets` (`localId` TEXT NOT NULL, `remoteId` INTEGER NOT NULL, `name` TEXT NOT NULL, `rotationPeriodHours` INTEGER, `orbitalPeriodDays` INTEGER, `diameterKm` INTEGER, `climate` TEXT, `gravity` TEXT, `terrain` TEXT, `surfaceWaterPercent` REAL, `population` INTEGER, `residentIds` TEXT NOT NULL, `filmIds` TEXT NOT NULL, `page` INTEGER, `fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`localId`))""",
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `favorite` (`localId` TEXT NOT NULL, `resourceType` TEXT NOT NULL, `addedAt` INTEGER NOT NULL, PRIMARY KEY(`localId`))""",
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `page_state` (`resourceType` TEXT NOT NULL, `page` INTEGER NOT NULL, `fetchedAt` INTEGER NOT NULL, `hasNext` INTEGER NOT NULL, PRIMARY KEY(`resourceType`, `page`))""",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_people_name` ON `people` (`name`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_films_title` ON `films` (`title`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_planets_name` ON `planets` (`name`)")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_favorite_resourceType_addedAt` ON `favorite` (`resourceType`, `addedAt`)",
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `notes`")
            }
        }
    }
}
