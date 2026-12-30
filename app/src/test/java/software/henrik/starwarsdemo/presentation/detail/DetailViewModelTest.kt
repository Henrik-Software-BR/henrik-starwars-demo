package software.henrik.starwarsdemo.presentation.detail

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import software.henrik.starwarsdemo.core.result.AppError
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.domain.model.FilmDetail
import software.henrik.starwarsdemo.domain.model.Person
import software.henrik.starwarsdemo.domain.model.PersonDetail
import software.henrik.starwarsdemo.domain.model.PlanetDetail
import software.henrik.starwarsdemo.domain.model.RelatedEntity
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.repository.DetailRepository
import software.henrik.starwarsdemo.domain.usecase.ObserveFilmDetailUseCase
import software.henrik.starwarsdemo.domain.usecase.ObservePersonDetailUseCase
import software.henrik.starwarsdemo.domain.usecase.ObservePlanetDetailUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModelTest {
    @Test
    fun mainDetailContentIncludesTypedUnavailableRelation() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val detail = personDetail(
                homeworld = RelatedEntity.Unavailable(ResourceId(ResourceType.PLANETS, 1)),
            )
            val repository = FakeDetailRepository().apply {
                personResult = AppResult.Success(detail)
            }
            val viewModel = viewModel(repository)

            viewModel.load(ResourceType.PEOPLE, "1")
            assertEquals(DetailUiState.Loading, viewModel.state.value)

            runCurrent()

            assertEquals(DetailUiState.PersonContent(detail), viewModel.state.value)
            assertTrue(detail.homeworld is RelatedEntity.Unavailable)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun failedDetailCanRetryAndThenEmitsContent() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val detail = personDetail()
            val repository = FakeDetailRepository()
            val viewModel = viewModel(repository)

            viewModel.load(ResourceType.PEOPLE, "1")
            runCurrent()
            assertEquals(DetailUiState.Error, viewModel.state.value)

            repository.personResult = AppResult.Success(detail)
            viewModel.retry()
            runCurrent()

            assertEquals(DetailUiState.PersonContent(detail), viewModel.state.value)
            assertEquals(2, repository.personRequests)
        } finally {
            Dispatchers.resetMain()
        }
    }

    private fun viewModel(repository: DetailRepository) = DetailViewModel(
        observePersonDetail = ObservePersonDetailUseCase(repository),
        observeFilmDetail = ObserveFilmDetailUseCase(repository),
        observePlanetDetail = ObservePlanetDetailUseCase(repository),
    )

    private fun personDetail(
        homeworld: RelatedEntity? = null,
    ) = PersonDetail(
        person = Person(
            id = ResourceId(ResourceType.PEOPLE, 1),
            name = "Luke Skywalker",
            heightCm = null,
            massKg = null,
            birthYear = null,
            gender = null,
            homeworldId = homeworld?.id,
            filmIds = emptyList(),
        ),
        homeworld = homeworld,
        films = emptyList(),
    )

    private class FakeDetailRepository : DetailRepository {
        var personResult: AppResult<PersonDetail> = AppResult.Failure(AppError.NotFound("people:1"))
        var personRequests = 0

        override fun observePersonDetail(id: Int): Flow<AppResult<PersonDetail>> = flow {
            personRequests += 1
            emit(personResult)
        }

        override fun observeFilmDetail(id: Int): Flow<AppResult<FilmDetail>> = flow {
            emit(AppResult.Failure(AppError.NotFound("films:$id")))
        }

        override fun observePlanetDetail(id: Int): Flow<AppResult<PlanetDetail>> = flow {
            emit(AppResult.Failure(AppError.NotFound("planets:$id")))
        }
    }
}