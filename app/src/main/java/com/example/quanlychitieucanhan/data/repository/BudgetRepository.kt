package com.example.quanlychitieucanhan.data.repository

import com.example.quanlychitieucanhan.data.dao.BudgetDao
import com.example.quanlychitieucanhan.data.entity.Budget
import kotlinx.coroutines.flow.Flow

class BudgetRepository(private val budgetDao: BudgetDao) {

    fun getBudgetsByMonth(userId: Int, month: Int, year: Int): Flow<List<Budget>> =
        budgetDao.getBudgetsByMonth(userId, month, year)

    suspend fun getBudgetByCategory(
        userId: Int, categoryId: Int, month: Int, year: Int
    ): Budget? = budgetDao.getBudgetByCategory(userId, categoryId, month, year)

    suspend fun insert(budget: Budget): Long = budgetDao.insert(budget)

    suspend fun update(budget: Budget) = budgetDao.update(budget)

    suspend fun delete(budget: Budget) = budgetDao.delete(budget)
}
