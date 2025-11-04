package com.example.studytrackerapp.data.remote

import retrofit2.http.GET

interface SubjectService {
    @GET("subjects")
    suspend fun getSubjects(): List<SubjectDto>

    companion object {
        const val BASE_URL = "https://687319aac75558e273535336.mockapi.io/api/"
    }
}
