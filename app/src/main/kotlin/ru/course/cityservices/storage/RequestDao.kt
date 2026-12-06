package ru.course.cityservices.storage

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface RequestDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(request: RequestEntity)

    @Query(value = "SELECT * FROM requests WHERE userId = :userId ORDER BY createdAt DESC")
    suspend fun forUser(userId: Long): List<RequestEntity>

    @Query("SELECT * FROM requests WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): RequestEntity?

    @Query("DELETE FROM requests WHERE id = :localId AND userId = :userId AND clientRequestId = :clientRequestId AND submissionState = 'UNCONFIRMED'")
    suspend fun deleteUnconfirmed(localId: Long, userId: Long, clientRequestId: String): Int

    @Transaction
    suspend fun reconcileUnconfirmed(localId: Long, confirmed: RequestEntity): Boolean {
        val key = confirmed.clientRequestId ?: return false
        val existing = findById(confirmed.id)
        if (existing != null && existing.userId != confirmed.userId) return false
        if (deleteUnconfirmed(localId, confirmed.userId, key) != 1) return false
        insert(confirmed)
        return true
    }
}
