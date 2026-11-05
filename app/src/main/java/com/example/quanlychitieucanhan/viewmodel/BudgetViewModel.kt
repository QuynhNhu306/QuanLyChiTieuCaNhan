package com.example.quanlychitieucanhan.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.quanlychitieucanhan.data.database.AppDatabase
import com.example.quanlychitieucanhan.data.entity.Budget
import com.example.quanlychitieucanhan.data.repository.BudgetRepository
import com.example.quanlychitieucanhan.data.repository.TransactionRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

class BudgetViewModel(application: Application) : AndroidViewModel(application) {

    private val budgetRepository = BudgetRepository(
        AppDatabase.getInstance(application).budgetDao()
    )
    private val transactionRepository = TransactionRepository(
        AppDatabase.getInstance(application).transactionDao()
    )

    private val _currentUserId = MutableStateFlow(0)
    private val _selectedMonth = MutableStateFlow(LocalDate.now().monthValue)
    private val _selectedYear  = MutableStateFlow(LocalDate.now().year)

    // Danh sách ngân sách tháng hiện tại
    val budgets: StateFlow<List<Budget>> = combine(
        _currentUserId, _selectedMonth, _selectedYear
    ) { uid, month, year -> Triple(uid, month, year) }
        .flatMapLatest { (uid, month, year) ->
            if (uid == 0) flowOf(emptyList())
            else budgetRepository.getBudgetsByMonth(uid, month, year)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setUser(userId: Int) { _currentUserId.value = userId }

    fun setMonthYear(month: Int, year: Int) {
        _selectedMonth.value = month
        _selectedYear.value  = year
    }

    fun addBudget(budget: Budget) {
        viewModelScope.launch { budgetRepository.insert(budget) }
    }

    fun updateBudget(budget: Budget) {
        viewModelScope.launch { budgetRepository.update(budget) }
    }

    fun deleteBudget(budget: Budget) {
        viewModelScope.launch { budgetRepository.delete(budget) }
    }

    // Lấy tổng chi thực tế theo danh mục để so với hạn mức
    suspend fun getSpentAmount(categoryId: Int, month: Int, year: String): Double {
        return transactionRepository.getTotalExpenseByCategory(
            _currentUserId.value, categoryId, month, year
        )
    }
}
