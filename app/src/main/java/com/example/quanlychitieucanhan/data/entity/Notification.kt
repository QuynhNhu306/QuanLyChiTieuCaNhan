package com.example.quanlychitieucanhan.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "Notification",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["userId"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("userId")]
)
data class Notification(
    @PrimaryKey(autoGenerate = true)
    val notificationId: Int = 0,
    val title: String,
    val content: String,
    val createdDate: String,  // "yyyy-MM-dd HH:mm:ss"
    val userId: Int? = null,  // null = gửi cho tất cả
    val isRead: Boolean = false
)
