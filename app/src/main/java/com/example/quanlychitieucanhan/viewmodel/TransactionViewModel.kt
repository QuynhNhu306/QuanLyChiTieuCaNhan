package com.example.quanlychitieucanhan.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.quanlychitieucanhan.data.database.AppDatabase
import com.example.quanlychitieucanhan.data.entity.Transaction
import com.example.quanlychitieucanhan.data.repository.TransactionRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

class TransactionViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TransactionRepository(
        AppDatabase.getInstance(application).transactionDao()
    )

    private val _selectedMonth = MutableStateFlow(LocalDate.now().monthValue)
    private val _selectedYear  = MutableStateFlow(LocalDate.now().year.toString())
    val selectedMonth: StateFlow<Int>    = _selectedMonth.asStateFlow()
    val selectedYear: StateFlow<String>  = _selectedYear.asStateFlow()

    private val _currentUserId = MutableStateFlow(0)
    private val _searchQuery   = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Giao dịch theo tháng được chọn
    val transactions: StateFlow<List<Transaction>> = combine(
        _currentUserId, _selectedMonth, _selectedYear
    ) { uid, month, year -> Triple(uid, month, year) }
        .flatMapLatest { (uid, month, year) ->
            if (uid == 0) flowOf(emptyList())
            else repository.getTransactionsByMonth(uid, month, year)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Giao dịch lọc theo từ khóa hoặc ngày
    val filteredTransactions: StateFlow<List<Transaction>> = combine(
        transactions, _searchQuery
    ) { txs, query ->
        if (query.isBlank()) txs
        else txs.filter {
            (it.note?.contains(query, ignoreCase = true) == true) ||
            it.transactionDate.contains(query, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Tổng thu tháng
    val totalIncome: StateFlow<Double> = combine(
        _currentUserId, _selectedMonth, _selectedYear
    ) { uid, month, year -> Triple(uid, month, year) }
        .flatMapLatest { (uid, month, year) ->
            if (uid == 0) flowOf(0.0)
            else repository.getTotalIncomeByMonth(uid, month, year)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Tổng chi tháng
    val totalExpense: StateFlow<Double> = combine(
        _currentUserId, _selectedMonth, _selectedYear
    ) { uid, month, year -> Triple(uid, month, year) }
        .flatMapLatest { (uid, month, year) ->
            if (uid == 0) flowOf(0.0)
            else repository.getTotalExpenseByMonth(uid, month, year)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Giao dịch gần nhất (HomeScreen)
    val recentTransactions: StateFlow<List<Transaction>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid == 0) flowOf(emptyList())
            else repository.getRecentTransactions(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setUser(userId: Int) {
        if (userId > 0) {
            _currentUserId.value = userId
        }
    }

    fun setMonthYear(month: Int, year: String) {
        _selectedMonth.value = month
        _selectedYear.value  = year
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun addTransaction(transaction: Transaction) {
        val targetUserId = if (transaction.userId > 0) transaction.userId else _currentUserId.value
        if (targetUserId <= 0) {
            Log.e("TransactionViewModel", "Khong the them giao dich voi userId khong hop le: $targetUserId")
            return
        }
        val txToInsert = transaction.copy(userId = targetUserId)
        viewModelScope.launch {
            try {
                repository.insert(txToInsert)
            } catch (e: Exception) {
                Log.e("TransactionViewModel", "Loi khi them giao dich vao DB", e)
            }
        }
    }

    fun updateTransaction(transaction: Transaction) {
        val targetUserId = if (transaction.userId > 0) transaction.userId else _currentUserId.value
        if (targetUserId <= 0) return
        val txToUpdate = transaction.copy(userId = targetUserId)
        viewModelScope.launch {
            try {
                repository.update(txToUpdate)
            } catch (e: Exception) {
                Log.e("TransactionViewModel", "Loi khi cap nhat giao dich trong DB", e)
            }
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            try {
                repository.delete(transaction)
            } catch (e: Exception) {
                Log.e("TransactionViewModel", "Loi khi xoa giao dich khoi DB", e)
            }
        }
    }
}
