
package com.example.jaqui.repository

import com.example.jaqui.data.model.Post
import com.example.jaqui.data.remote.ApiService
import com.example.jaqui.data.remote.RetrofitInstance

class PostRepository(
    private val apiService: ApiService = RetrofitInstance.api
) : PostsRepository {

    override suspend fun getPosts(): List<Post> {
        return apiService.getPosts()
    }
}
