package ru.course.cityservices.domain

interface LoginSource {
    suspend fun login(username: String, password: String): String?
}
