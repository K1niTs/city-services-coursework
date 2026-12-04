package ru.course.cityservices.domain

data class SessionData(val username: String, val userId: Long, val displayName: String)

interface SessionStorage {
    suspend fun save(username: String, userId: Long, displayName: String)
    suspend fun load(): SessionData?
    suspend fun clear()
}
