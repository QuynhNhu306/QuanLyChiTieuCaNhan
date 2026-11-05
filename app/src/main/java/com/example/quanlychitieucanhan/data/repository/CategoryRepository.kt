package com.example.quanlychitieucanhan.data.repository

import com.example.quanlychitieucanhan.data.dao.CategoryDao
import com.example.quanlychitieucanhan.data.entity.Category
import kotlinx.coroutines.flow.Flow

class CategoryRepository(private val categoryDao: CategoryDao) {

    fun getCategoriesForUser(userId: Int): Flow<List<Category>> =
        categoryDao.getCategoriesForUser(userId)

    fun getCategoriesByType(userId: Int, type: String): Flow<List<Category>> =
        categoryDao.getCategoriesByType(userId, type)

    suspend fun insert(category: Category): Long = categoryDao.insert(category)

    suspend fun update(category: Category) = categoryDao.update(category)

    suspend fun delete(category: Category) = categoryDao.delete(category)

    suspend fun findById(categoryId: Int): Category? = categoryDao.findById(categoryId)
}
