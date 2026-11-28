package com.example.jaqui.data.model

import androidx.annotation.Keep

// Esta clase representa un post obtenido desde la API pública
@Keep
data class Post(
    val userId: Int,   // ID del usuario que creó el post
    val id: Int,       // ID del post
    val title: String, // Título del post
    val body: String   // Cuerpo o contenido del post
)
