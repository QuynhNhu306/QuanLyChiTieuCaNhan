package com.example.quanlychitieucanhan.data.dao

import androidx.room.*
import com.example.quanlychitieucanhan.data.entity.Budget
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(budget: Budget): Long

    @Update
    suspend fun update(budget: Budget)

    @Delete
    suspend fun delete(budget: Budget)

    // Tất cả ngân sách của user trong tháng/năm
    @Query("SELECT * FROM Budget WHERE userId = :userId AND month = :month AND year = :year")
    fun getBudgetsByMonth(userId: Int, month: Int, year: Int): Flow<List<Budget>>

    // Ngân sách theo danh mục cụ thể
    @Query("SELECT * FROM Budget WHERE userId = :userId AND categoryId = :categoryId AND month = :month AND year = :year LIMIT 1")
    suspend fun getBudgetByCategory(userId: Int, categoryId: Int, month: Int, year: Int): Budget?
}
