package com.example.quanlychitieucanhan.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.quanlychitieucanhan.data.database.AppDatabase
import com.example.quanlychitieucanhan.data.entity.Transaction
import com.example.quanlychitieucanhan.data.repository.TransactionRepository
import kotlinx.coroutines.flow.*
import java.time.LocalDate
import java.time.temporal.WeekFields
import java.util.Locale

// 3 chế độ thống kê
enum class StatsPeriod { DAY, WEEK, MONTH }

class StatisticsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TransactionRepository(
        AppDatabase.getInstance(application).transactionDao()
    )

    private val _currentUserId = MutableStateFlow(0)

    // Chế độ hiện tại
    private val _period = MutableStateFlow(StatsPeriod.MONTH)
    val period: StateFlow<StatsPeriod> = _period.asStateFlow()

    // --- THÁNG ---
    private val _selectedMonth = MutableStateFlow(LocalDate.now().monthValue)
    private val _selectedYear  = MutableStateFlow(LocalDate.now().year.toString())
    val selectedMonth: StateFlow<Int>    = _selectedMonth.asStateFlow()
    val selectedYear: StateFlow<String>  = _selectedYear.asStateFlow()

    // --- NGÀY ---
    private val _selectedDay = MutableStateFlow(LocalDate.now().toString()) // "yyyy-MM-dd"
    val selectedDay: StateFlow<String> = _selectedDay.asStateFlow()

    // --- TUẦN --- (lưu ngày đầu tuần, Monday)
    private val _weekStart = MutableStateFlow(getMonday(LocalDate.now()))
    val weekStart: StateFlow<LocalDate> = _weekStart.asStateFlow()
    val weekEnd: StateFlow<LocalDate> = _weekStart.map { it.plusDays(6) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, getMonday(LocalDate.now()).plusDays(6))

    // ── Giao dịch theo chế độ đang chọn ──────────────────────
    val transactions: StateFlow<List<Transaction>> = combine(
        _currentUserId, _period, _selectedDay, _weekStart, _selectedMonth, _selectedYear
    ) { arr -> arr }.flatMapLatest {
        val uid   = _currentUserId.value
        if (uid == 0) return@flatMapLatest flowOf(emptyList())
        when (_period.value) {
            StatsPeriod.DAY   -> repository.getTransactionsByDay(uid, _selectedDay.value)
            StatsPeriod.WEEK  -> repository.getTransactionsByDateRange(
                uid, _weekStart.value.toString(), _weekStart.value.plusDays(6).toString()
            )
            StatsPeriod.MONTH -> repository.getTransactionsByMonth(uid, _selectedMonth.value, _selectedYear.value)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ── Tổng thu ──────────────────────────────────────────────
    val totalIncome: StateFlow<Double> = combine(
        _currentUserId, _period, _selectedDay, _weekStart, _selectedMonth, _selectedYear
    ) { arr -> arr }.flatMapLatest {
        val uid = _currentUserId.value
        if (uid == 0) return@flatMapLatest flowOf(0.0)
        when (_period.value) {
            StatsPeriod.DAY   -> repository.getTotalIncomeByDay(uid, _selectedDay.value)
            StatsPeriod.WEEK  -> repository.getTotalIncomeByRange(
                uid, _weekStart.value.toString(), _weekStart.value.plusDays(6).toString()
            )
            StatsPeriod.MONTH -> repository.getTotalIncomeByMonth(uid, _selectedMonth.value, _selectedYear.value)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // ── Tổng chi ──────────────────────────────────────────────
    val totalExpense: StateFlow<Double> = combine(
        _currentUserId, _period, _selectedDay, _weekStart, _selectedMonth, _selectedYear
    ) { arr -> arr }.flatMapLatest {
        val uid = _currentUserId.value
        if (uid == 0) return@flatMapLatest flowOf(0.0)
        when (_period.value) {
            StatsPeriod.DAY   -> repository.getTotalExpenseByDay(uid, _selectedDay.value)
            StatsPeriod.WEEK  -> repository.getTotalExpenseByRange(
                uid, _weekStart.value.toString(), _weekStart.value.plusDays(6).toString()
            )
            StatsPeriod.MONTH -> repository.getTotalExpenseByMonth(uid, _selectedMonth.value, _selectedYear.value)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // ── Chi theo danh mục (từ transactions hiện tại) ──────────
    val expenseByCategory: StateFlow<Map<Int, Double>> = transactions
        .map { list ->
            list.filter { it.type == "EXPENSE" }
                .groupBy { it.categoryId }
                .mapValues { (_, txList) -> txList.sumOf { it.amount } }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // ── Public functions ──────────────────────────────────────
    fun setUser(userId: Int)  { _currentUserId.value = userId }
    fun setPeriod(p: StatsPeriod) { _period.value = p }

    fun setDay(date: LocalDate) { _selectedDay.value = date.toString() }

    fun setMonthYear(month: Int, year: String) {
        _selectedMonth.value = month
        _selectedYear.value  = year
    }

    /** Đặt trực tiếp ngày đầu tuần (Monday) */
    fun setWeekStart(monday: LocalDate) {
        _weekStart.value = monday
    }

    /** Chuyển tuần: offset = +1 (tuần sau) hoặc -1 (tuần trước) */
    fun shiftWeek(offset: Int) {
        _weekStart.value = _weekStart.value.plusWeeks(offset.toLong())
    }

    /** Chuyển ngày: offset = +1 (ngày mai) hoặc -1 (hôm qua) */
    fun shiftDay(offset: Int) {
        val current = LocalDate.parse(_selectedDay.value)
        _selectedDay.value = current.plusDays(offset.toLong()).toString()
    }

    private fun getMonday(date: LocalDate): LocalDate {
        val wf = WeekFields.of(Locale.getDefault())
        return date.with(wf.dayOfWeek(), 1)
    }
}
