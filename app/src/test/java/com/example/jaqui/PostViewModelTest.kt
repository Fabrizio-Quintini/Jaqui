
package com.example.jaqui

import com.example.jaqui.data.model.Post
import com.example.jaqui.repository.PostsRepository
import com.example.jaqui.viewmodel.PostViewModel
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PostViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun configurarDispatcher() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun restaurarDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun `viewModel recibe y guarda los posts del repositorio`() =
        runTest(testDispatcher) {

            val postsFalsos = listOf(
                Post(
                    userId = 1,
                    id = 1,
                    title = "Post de prueba",
                    body = "Contenido de prueba"
                )
            )

            val repositorioFalso = mockk<PostsRepository>()
            coEvery { repositorioFalso.getPosts() } returns postsFalsos

            val viewModel = PostViewModel(repositorioFalso)
            advanceUntilIdle()

            viewModel.estado.value.cargando shouldBe false
            viewModel.estado.value.error shouldBe null
            viewModel.estado.value.posts shouldBe postsFalsos
        }

    @Test
    fun `viewModel expone error cuando falla la carga`() =
        runTest(testDispatcher) {

            val repositorioFalso = mockk<PostsRepository>()
            coEvery { repositorioFalso.getPosts() } throws RuntimeException("sin red")

            val viewModel = PostViewModel(repositorioFalso)
            advanceUntilIdle()

            viewModel.estado.value.cargando shouldBe false
            viewModel.estado.value.posts shouldBe emptyList()
            (viewModel.estado.value.error != null) shouldBe true
        }
}
