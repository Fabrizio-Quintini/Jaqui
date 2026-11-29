
package com.example.jaqui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jaqui.data.model.Post
import com.example.jaqui.repository.PostRepository
import com.example.jaqui.repository.PostsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PostUiState(
    val cargando: Boolean = true,
    val posts: List<Post> = emptyList(),
    val error: String? = null
)

class PostViewModel(
    private val repository: PostsRepository = PostRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow(PostUiState())
    val estado: StateFlow<PostUiState> = _estado.asStateFlow()

    init {
        cargarPosts()
    }

    fun recargar() {
        cargarPosts()
    }

    private fun cargarPosts() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                val posts = repository.getPosts()
                _estado.value = PostUiState(cargando = false, posts = posts)
            } catch (e: Exception) {
                _estado.value = PostUiState(
                    cargando = false,
                    error = "No se pudieron cargar los posts. Revisa tu conexión e inténtalo de nuevo."
                )
            }
        }
    }
}
