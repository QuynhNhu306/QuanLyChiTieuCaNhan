package com.example.quanlychitieucanhan.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.quanlychitieucanhan.data.database.AppDatabase
import com.example.quanlychitieucanhan.data.entity.Notification
import com.example.quanlychitieucanhan.data.repository.NotificationRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class NotificationViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = NotificationRepository(
        AppDatabase.getInstance(application).notificationDao()
    )

    private val _currentUserId = MutableStateFlow(0)

    // Thông báo của user hiện tại
    val notifications: StateFlow<List<Notification>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid == 0) flowOf(emptyList())
            else repository.getNotificationsForUser(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Số thông báo chưa đọc — dùng để hiển thị badge
    val unreadCount: StateFlow<Int> = _currentUserId
        .flatMapLatest { uid ->
            if (uid == 0) flowOf(0)
            else repository.getUnreadCount(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Admin: tất cả thông báo
    val allNotifications: StateFlow<List<Notification>> = repository.getAllNotifications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setUser(userId: Int) { _currentUserId.value = userId }

    // Đánh dấu tất cả đã đọc khi user mở màn hình thông báo
    fun markAllAsRead() {
        val uid = _currentUserId.value
        if (uid == 0) return
        viewModelScope.launch { repository.markAllAsRead(uid) }
    }

    // Đánh dấu 1 thông báo đã đọc
    fun markAsRead(notificationId: Int) {
        viewModelScope.launch { repository.markAsRead(notificationId) }
    }

    fun sendNotification(title: String, content: String, userId: Int? = null) {
        viewModelScope.launch {
            val now = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
            repository.insert(
                Notification(
                    title       = title,
                    content     = content,
                    createdDate = now,
                    userId      = userId,
                    isRead      = false
                )
            )
        }
    }

    fun deleteNotification(notification: Notification) {
        viewModelScope.launch { repository.delete(notification) }
    }
}
