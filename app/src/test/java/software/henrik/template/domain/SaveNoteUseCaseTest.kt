package software.henrik.template.domain

import io.mockk.coVerify
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import software.henrik.template.core.result.AppError
import software.henrik.template.core.result.AppResult
import software.henrik.template.domain.model.Note
import software.henrik.template.domain.repository.NoteRepository
import software.henrik.template.domain.usecase.SaveNoteUseCase
import java.time.Instant

class SaveNoteUseCaseTest {
    private val repository: NoteRepository = mockk()
    private val useCase = SaveNoteUseCase(repository)

    private fun note(title: String) = Note(
        id = "1",
        title = title,
        body = "",
        updatedAt = Instant.now(),
    )

    @Test
    fun `CA-01 titulo vazio retorna erro de validacao e nao salva`() = runTest {
        val result = useCase(note("   "))
        assertTrue(result is AppResult.Failure && result.error is AppError.Validation)
        coVerify(exactly = 0) { repository.save(any()) }
    }

    @Test
    fun `CA-02 titulo valido salva a nota`() = runTest {
        coEvery { repository.save(any()) } returns AppResult.Success(Unit)
        val result = useCase(note("Compras"))
        assertTrue(result is AppResult.Success)
        coVerify(exactly = 1) { repository.save(any()) }
    }
}
