package software.henrik.starwarsdemo.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import software.henrik.starwarsdemo.data.mapper.SwapiMapper
import software.henrik.starwarsdemo.data.repository.FavoriteRepositoryImpl
import software.henrik.starwarsdemo.data.repository.SwapiDetailRelationRepository
import software.henrik.starwarsdemo.data.repository.SwapiDetailRepository
import software.henrik.starwarsdemo.data.repository.SwapiPageRepository
import software.henrik.starwarsdemo.data.repository.SwapiSearchRepository
import software.henrik.starwarsdemo.domain.repository.DetailRelationRepository
import software.henrik.starwarsdemo.domain.repository.DetailRepository
import software.henrik.starwarsdemo.domain.repository.FavoriteRepository
import software.henrik.starwarsdemo.domain.repository.PageRepository
import software.henrik.starwarsdemo.domain.repository.SearchRepository
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityMonitor
import software.henrik.starwarsdemo.domain.usecase.ObserveFilmDetailUseCase
import software.henrik.starwarsdemo.domain.usecase.ObservePersonDetailUseCase
import software.henrik.starwarsdemo.domain.usecase.ObservePlanetDetailUseCase
import software.henrik.starwarsdemo.domain.usecase.GlobalSearchUseCase
import software.henrik.starwarsdemo.domain.usecase.ResolveRelatedEntities
import software.henrik.starwarsdemo.domain.usecase.SearchLocalUseCase
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindFavoriteRepository(impl: FavoriteRepositoryImpl): FavoriteRepository

    @Binds
    abstract fun bindPageRepository(impl: SwapiPageRepository): PageRepository

    @Binds
    abstract fun bindSearchRepository(impl: SwapiSearchRepository): SearchRepository

    @Binds
    abstract fun bindDetailRepository(impl: SwapiDetailRepository): DetailRepository

    @Binds
    abstract fun bindDetailRelationRepository(impl: SwapiDetailRelationRepository): DetailRelationRepository

    companion object {
        @Provides
        @Singleton
        fun provideSwapiMapper(): SwapiMapper = SwapiMapper()

        @Provides
        @Singleton
        fun provideClock(): Clock = Clock.systemUTC()

        @Provides
        fun provideResolveRelatedEntities(repository: DetailRelationRepository) =
            ResolveRelatedEntities(repository)

        @Provides
        fun provideSearchLocalUseCase(repository: SearchRepository) = SearchLocalUseCase(repository)

        @Provides
        fun provideGlobalSearchUseCase(
            repository: SearchRepository,
            connectivityMonitor: ConnectivityMonitor,
        ) = GlobalSearchUseCase(repository, connectivityMonitor)

        @Provides
        fun provideObservePersonDetailUseCase(repository: DetailRepository) =
            ObservePersonDetailUseCase(repository)

        @Provides
        fun provideObserveFilmDetailUseCase(repository: DetailRepository) =
            ObserveFilmDetailUseCase(repository)

        @Provides
        fun provideObservePlanetDetailUseCase(repository: DetailRepository) =
            ObservePlanetDetailUseCase(repository)

    }
}
