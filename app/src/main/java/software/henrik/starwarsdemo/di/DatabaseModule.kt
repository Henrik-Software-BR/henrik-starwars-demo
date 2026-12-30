package software.henrik.starwarsdemo.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import software.henrik.starwarsdemo.data.local.db.AppDatabase
import software.henrik.starwarsdemo.data.local.db.FavoriteDao
import software.henrik.starwarsdemo.data.local.db.FilmsDao
import software.henrik.starwarsdemo.data.local.db.PageStateDao
import software.henrik.starwarsdemo.data.local.db.PeopleDao
import software.henrik.starwarsdemo.data.local.db.PlanetsDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext ctx: Context): AppDatabase =
        Room.databaseBuilder(ctx, AppDatabase::class.java, AppDatabase.NAME)
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3)
            .build()

    @Provides
    fun provideFavoriteDao(db: AppDatabase): FavoriteDao = db.favoriteDao()

    @Provides
    fun providePeopleDao(db: AppDatabase): PeopleDao = db.peopleDao()

    @Provides
    fun provideFilmsDao(db: AppDatabase): FilmsDao = db.filmsDao()

    @Provides
    fun providePlanetsDao(db: AppDatabase): PlanetsDao = db.planetsDao()

    @Provides
    fun providePageStateDao(db: AppDatabase): PageStateDao = db.pageStateDao()

    @Provides
    @Singleton
    fun providePreferences(@ApplicationContext ctx: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { ctx.preferencesDataStoreFile("user_prefs") }
}
