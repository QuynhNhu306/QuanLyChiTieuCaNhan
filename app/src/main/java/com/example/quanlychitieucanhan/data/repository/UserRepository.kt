package com.example.quanlychitieucanhan.data.repository

import com.example.quanlychitieucanhan.data.dao.UserDao
import com.example.quanlychitieucanhan.data.entity.User
import kotlinx.coroutines.flow.Flow

class UserRepository(private val userDao: UserDao) {

    fun getAllUsers(): Flow<List<User>> = userDao.getAllUsers()

    suspend fun login(username: String, passwordHash: String): User? =
        userDao.login(username, passwordHash)

    suspend fun register(user: User): Long = userDao.insert(user)

    suspend fun findByUsername(username: String): User? =
        userDao.findByUsername(username)

    suspend fun findById(userId: Int): User? = userDao.findById(userId)

    suspend fun update(user: User) = userDao.update(user)

    suspend fun delete(user: User) = userDao.delete(user)

    suspend fun updateProfile(
        userId: Int,
        displayName: String,
        avatarPath: String?
    ) {
        val user = userDao.findById(userId) ?: return
        userDao.update(user.copy(displayName = displayName, avatarPath = avatarPath))
    }

    suspend fun changePassword(
        userId: Int,
        newPasswordHash: String
    ) {
        val user = userDao.findById(userId) ?: return
        userDao.update(user.copy(passwordHash = newPasswordHash))
    }
}
