package software.henrik.template.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import software.henrik.template.BuildConfig
import software.henrik.template.data.mapper.NoteMapper
import software.henrik.template.data.remote.NoteApi
import software.henrik.template.data.remote.RemoteNotesSource
import software.henrik.template.data.remote.RemoteNotesSourceDisabled
import software.henrik.template.data.remote.RemoteNotesSourceImpl
import software.henrik.template.data.repository.NoteRepositoryImpl
import software.henrik.template.domain.repository.NoteRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindNoteRepository(impl: NoteRepositoryImpl): NoteRepository

    companion object {
        @Provides
        @Singleton
        fun provideRemoteNotesSource(api: NoteApi, mapper: NoteMapper): RemoteNotesSource =
            if (BuildConfig.REMOTE_ENABLED) RemoteNotesSourceImpl(api, mapper)
            else RemoteNotesSourceDisabled()
    }
}
