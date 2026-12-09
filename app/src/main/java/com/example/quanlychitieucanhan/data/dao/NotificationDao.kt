package com.example.quanlychitieucanhan.data.dao

import androidx.room.*
import com.example.quanlychitieucanhan.data.entity.Notification
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notification: Notification): Long

    @Update
    suspend fun update(notification: Notification)

    @Delete
    suspend fun delete(notification: Notification)

    // Thông báo dành cho user (userId khớp) hoặc thông báo chung (userId = null)
    @Query("SELECT * FROM Notification WHERE userId = :userId OR userId IS NULL ORDER BY createdDate DESC")
    fun getNotificationsForUser(userId: Int): Flow<List<Notification>>

    // Admin: tất cả thông báo
    @Query("SELECT * FROM Notification ORDER BY createdDate DESC")
    fun getAllNotifications(): Flow<List<Notification>>

    // Đếm thông báo chưa đọc của user
    @Query("SELECT COUNT(*) FROM Notification WHERE (userId = :userId OR userId IS NULL) AND isRead = 0")
    fun getUnreadCount(userId: Int): Flow<Int>

    // Đánh dấu tất cả là đã đọc
    @Query("UPDATE Notification SET isRead = 1 WHERE userId = :userId OR userId IS NULL")
    suspend fun markAllAsRead(userId: Int)

    // Đánh dấu 1 thông báo là đã đọc
    @Query("UPDATE Notification SET isRead = 1 WHERE notificationId = :notificationId")
    suspend fun markAsRead(notificationId: Int)
}
