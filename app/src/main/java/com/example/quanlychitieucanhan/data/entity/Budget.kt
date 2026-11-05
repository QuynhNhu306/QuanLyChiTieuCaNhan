package com.example.quanlychitieucanhan.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "Budget",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["userId"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Category::class,
            parentColumns = ["categoryId"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("userId"), Index("categoryId")]
)
data class Budget(
    @PrimaryKey(autoGenerate = true)
    val budgetId: Int = 0,
    val userId: Int,
    val categoryId: Int? = null, // null = ngân sách tổng
    val limitAmount: Double,
    val month: Int,  // 1–12
    val year: Int
)
