package com.example.quanlychitieucanhan.data.repository

import com.example.quanlychitieucanhan.data.dao.TransactionDao
import com.example.quanlychitieucanhan.data.entity.Transaction
import kotlinx.coroutines.flow.Flow

class TransactionRepository(private val transactionDao: TransactionDao) {

    fun getTransactionsByUser(userId: Int): Flow<List<Transaction>> =
        transactionDao.getTransactionsByUser(userId)

    fun getTransactionsByMonth(userId: Int, month: Int, year: String): Flow<List<Transaction>> =
        transactionDao.getTransactionsByMonth(userId, month, year)

    fun getTotalIncomeByMonth(userId: Int, month: Int, year: String): Flow<Double> =
        transactionDao.getTotalIncomeByMonth(userId, month, year)

    fun getTotalExpenseByMonth(userId: Int, month: Int, year: String): Flow<Double> =
        transactionDao.getTotalExpenseByMonth(userId, month, year)

    suspend fun getTotalExpenseByCategory(
        userId: Int, categoryId: Int, month: Int, year: String
    ): Double = transactionDao.getTotalExpenseByCategory(userId, categoryId, month, year)

    fun getRecentTransactions(userId: Int): Flow<List<Transaction>> =
        transactionDao.getRecentTransactions(userId)

    fun getTransactionsByDay(userId: Int, date: String): Flow<List<Transaction>> =
        transactionDao.getTransactionsByDay(userId, date)

    fun getTransactionsByDateRange(userId: Int, startDate: String, endDate: String): Flow<List<Transaction>> =
        transactionDao.getTransactionsByDateRange(userId, startDate, endDate)

    fun getTotalIncomeByDay(userId: Int, date: String): Flow<Double> =
        transactionDao.getTotalIncomeByDay(userId, date)

    fun getTotalExpenseByDay(userId: Int, date: String): Flow<Double> =
        transactionDao.getTotalExpenseByDay(userId, date)

    fun getTotalIncomeByRange(userId: Int, startDate: String, endDate: String): Flow<Double> =
        transactionDao.getTotalIncomeByRange(userId, startDate, endDate)

    fun getTotalExpenseByRange(userId: Int, startDate: String, endDate: String): Flow<Double> =
        transactionDao.getTotalExpenseByRange(userId, startDate, endDate)

    suspend fun insert(transaction: Transaction): Long = transactionDao.insert(transaction)

    suspend fun update(transaction: Transaction) = transactionDao.update(transaction)

    suspend fun delete(transaction: Transaction) = transactionDao.delete(transaction)
}
