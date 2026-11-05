package com.example.quanlychitieucanhan.data.dao

import androidx.room.*
import com.example.quanlychitieucanhan.data.entity.Category
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: Category): Long

    @Update
    suspend fun update(category: Category)

    @Delete
    suspend fun delete(category: Category)

    // Lấy danh mục mặc định (userId = null) + danh mục của user hiện tại
    @Query("SELECT * FROM Category WHERE userId IS NULL OR userId = :userId ORDER BY name ASC")
    fun getCategoriesForUser(userId: Int): Flow<List<Category>>

    // Lấy theo loại INCOME/EXPENSE
    @Query("SELECT * FROM Category WHERE (userId IS NULL OR userId = :userId) AND type = :type ORDER BY name ASC")
    fun getCategoriesByType(userId: Int, type: String): Flow<List<Category>>

    @Query("SELECT * FROM Category WHERE categoryId = :categoryId LIMIT 1")
    suspend fun findById(categoryId: Int): Category?
}
