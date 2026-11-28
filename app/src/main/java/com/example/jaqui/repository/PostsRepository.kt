
package com.example.jaqui.repository

import com.example.jaqui.data.model.Post

interface PostsRepository {

    suspend fun getPosts(): List<Post>
}
