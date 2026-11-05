package com.example.quanlychitieucanhan.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "User",
    indices = [Index(value = ["username"], unique = true)]
)
data class User(
    @PrimaryKey(autoGenerate = true)
    val userId: Int = 0,
    val username: String,
    val passwordHash: String,
    val displayName: String,
    val role: String = "USER",       // "ADMIN" hoặc "USER"
    val avatarPath: String? = null   // đường dẫn ảnh local trên thiết bị
)
