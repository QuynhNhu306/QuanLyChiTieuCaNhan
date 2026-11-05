package com.example.quanlychitieucanhan.data.dao

import androidx.room.*
import com.example.quanlychitieucanhan.data.entity.User
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: User): Long

    @Update
    suspend fun update(user: User)

    @Delete
    suspend fun delete(user: User)

    @Query("SELECT * FROM User WHERE username = :username LIMIT 1")
    suspend fun findByUsername(username: String): User?

    @Query("SELECT * FROM User WHERE userId = :userId LIMIT 1")
    suspend fun findById(userId: Int): User?

    @Query("SELECT * FROM User ORDER BY displayName ASC")
    fun getAllUsers(): Flow<List<User>>

    @Query("SELECT * FROM User WHERE username = :username AND passwordHash = :passwordHash LIMIT 1")
    suspend fun login(username: String, passwordHash: String): User?
}
