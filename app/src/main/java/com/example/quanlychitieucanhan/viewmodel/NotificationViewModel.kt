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

    val notifications: StateFlow<List<Notification>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid == 0) flowOf(emptyList())
            else repository.getNotificationsForUser(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Admin: tất cả thông báo
    val allNotifications: StateFlow<List<Notification>> = repository.getAllNotifications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setUser(userId: Int) { _currentUserId.value = userId }

    fun sendNotification(title: String, content: String, userId: Int? = null) {
        viewModelScope.launch {
            val now = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
            repository.insert(
                Notification(
                    title = title,
                    content = content,
                    createdDate = now,
                    userId = userId
                )
            )
        }
    }

    fun deleteNotification(notification: Notification) {
        viewModelScope.launch { repository.delete(notification) }
    }
}
