package com.example.quanlychitieucanhan.data.dao

import androidx.room.*
import com.example.quanlychitieucanhan.data.entity.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: Transaction): Long

    @Update
    suspend fun update(transaction: Transaction)

    @Delete
    suspend fun delete(transaction: Transaction)

    // Tất cả giao dịch của user, mới nhất trước
    @Query("SELECT * FROM `Transaction` WHERE userId = :userId ORDER BY transactionDate DESC")
    fun getTransactionsByUser(userId: Int): Flow<List<Transaction>>

    // Lọc theo tháng/năm
    @Query("""
        SELECT * FROM `Transaction` 
        WHERE userId = :userId 
          AND strftime('%m', transactionDate) = printf('%02d', :month)
          AND strftime('%Y', transactionDate) = :year
        ORDER BY transactionDate DESC
    """)
    fun getTransactionsByMonth(userId: Int, month: Int, year: String): Flow<List<Transaction>>

    // Tổng thu theo tháng/năm
    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM `Transaction`
        WHERE userId = :userId AND type = 'INCOME'
          AND strftime('%m', transactionDate) = printf('%02d', :month)
          AND strftime('%Y', transactionDate) = :year
    """)
    fun getTotalIncomeByMonth(userId: Int, month: Int, year: String): Flow<Double>

    // Tổng chi theo tháng/năm
    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM `Transaction`
        WHERE userId = :userId AND type = 'EXPENSE'
          AND strftime('%m', transactionDate) = printf('%02d', :month)
          AND strftime('%Y', transactionDate) = :year
    """)
    fun getTotalExpenseByMonth(userId: Int, month: Int, year: String): Flow<Double>

    // Tổng chi theo danh mục trong tháng (dùng cho Budget)
    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM `Transaction`
        WHERE userId = :userId AND categoryId = :categoryId AND type = 'EXPENSE'
          AND strftime('%m', transactionDate) = printf('%02d', :month)
          AND strftime('%Y', transactionDate) = :year
    """)
    suspend fun getTotalExpenseByCategory(userId: Int, categoryId: Int, month: Int, year: String): Double

    // 5 giao dịch gần nhất (hiển thị trên HomeScreen)
    @Query("SELECT * FROM `Transaction` WHERE userId = :userId ORDER BY transactionDate DESC LIMIT 5")
    fun getRecentTransactions(userId: Int): Flow<List<Transaction>>

    // Lọc theo ngày cụ thể (yyyy-MM-dd)
    @Query("""
        SELECT * FROM `Transaction`
        WHERE userId = :userId AND transactionDate = :date
        ORDER BY transactionDate DESC
    """)
    fun getTransactionsByDay(userId: Int, date: String): Flow<List<Transaction>>

    // Lọc theo tuần (từ ngày startDate đến endDate, dạng yyyy-MM-dd)
    @Query("""
        SELECT * FROM `Transaction`
        WHERE userId = :userId
          AND transactionDate >= :startDate
          AND transactionDate <= :endDate
        ORDER BY transactionDate DESC
    """)
    fun getTransactionsByDateRange(userId: Int, startDate: String, endDate: String): Flow<List<Transaction>>

    // Tổng thu theo ngày
    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM `Transaction`
        WHERE userId = :userId AND type = 'INCOME' AND transactionDate = :date
    """)
    fun getTotalIncomeByDay(userId: Int, date: String): Flow<Double>

    // Tổng chi theo ngày
    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM `Transaction`
        WHERE userId = :userId AND type = 'EXPENSE' AND transactionDate = :date
    """)
    fun getTotalExpenseByDay(userId: Int, date: String): Flow<Double>

    // Tổng thu theo khoảng ngày (dùng cho tuần)
    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM `Transaction`
        WHERE userId = :userId AND type = 'INCOME'
          AND transactionDate >= :startDate AND transactionDate <= :endDate
    """)
    fun getTotalIncomeByRange(userId: Int, startDate: String, endDate: String): Flow<Double>

    // Tổng chi theo khoảng ngày (dùng cho tuần)
    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM `Transaction`
        WHERE userId = :userId AND type = 'EXPENSE'
          AND transactionDate >= :startDate AND transactionDate <= :endDate
    """)
    fun getTotalExpenseByRange(userId: Int, startDate: String, endDate: String): Flow<Double>
}
