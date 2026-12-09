package com.example.quanlychitieucanhan.data.repository

import com.example.quanlychitieucanhan.data.dao.NotificationDao
import com.example.quanlychitieucanhan.data.entity.Notification
import kotlinx.coroutines.flow.Flow

class NotificationRepository(private val notificationDao: NotificationDao) {

    fun getNotificationsForUser(userId: Int): Flow<List<Notification>> =
        notificationDao.getNotificationsForUser(userId)

    fun getAllNotifications(): Flow<List<Notification>> =
        notificationDao.getAllNotifications()

    fun getUnreadCount(userId: Int): Flow<Int> =
        notificationDao.getUnreadCount(userId)

    suspend fun markAllAsRead(userId: Int) =
        notificationDao.markAllAsRead(userId)

    suspend fun markAsRead(notificationId: Int) =
        notificationDao.markAsRead(notificationId)

    suspend fun insert(notification: Notification): Long = notificationDao.insert(notification)

    suspend fun update(notification: Notification) = notificationDao.update(notification)

    suspend fun delete(notification: Notification) = notificationDao.delete(notification)
}
