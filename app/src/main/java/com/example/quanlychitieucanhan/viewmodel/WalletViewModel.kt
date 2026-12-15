package com.example.quanlychitieucanhan.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.quanlychitieucanhan.data.database.AppDatabase
import com.example.quanlychitieucanhan.data.entity.Wallet
import com.example.quanlychitieucanhan.data.repository.WalletRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class WalletWithBalance(
    val wallet: Wallet,
    val currentBalance: Double
)

class WalletViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: WalletRepository = WalletRepository(
        AppDatabase.getInstance(application).walletDao()
    )

    private val _userId = MutableStateFlow<Int?>(null)

    val wallets: StateFlow<List<Wallet>> = _userId
        .filterNotNull()
        .flatMapLatest { userId -> repository.getWalletsForUser(userId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val walletsWithBalance: StateFlow<List<WalletWithBalance>> = _userId
        .filterNotNull()
        .flatMapLatest { userId ->
            val db = AppDatabase.getInstance(getApplication())
            combine(
                repository.getWalletsForUser(userId),
                db.transactionDao().getTransactionsByUser(userId)
            ) { wallets, transactions ->
                wallets.map { wallet ->
                    val txs = transactions.filter { it.walletId == wallet.walletId }
                    val income = txs.filter { it.type == "INCOME" }.sumOf { it.amount }
                    val expense = txs.filter { it.type == "EXPENSE" }.sumOf { it.amount }
                    val currentBalance = wallet.initialBalance + income - expense
                    WalletWithBalance(wallet, currentBalance)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setUser(userId: Int) {
        if (userId > 0) {
            _userId.value = userId
        }
    }

    fun addWallet(wallet: Wallet) {
        val targetUserId = if (wallet.userId > 0) wallet.userId else (_userId.value ?: 0)
        if (targetUserId <= 0) {
            Log.e("WalletViewModel", "Khong the them vi voi userId khong hop le: $targetUserId")
            return
        }
        val walletToInsert = wallet.copy(userId = targetUserId)
        viewModelScope.launch {
            try {
                repository.insert(walletToInsert)
            } catch (e: Exception) {
                Log.e("WalletViewModel", "Loi khi them vi vao database", e)
            }
        }
    }

    fun updateWallet(wallet: Wallet) {
        val targetUserId = if (wallet.userId > 0) wallet.userId else (_userId.value ?: 0)
        if (targetUserId <= 0) return
        val walletToUpdate = wallet.copy(userId = targetUserId)
        viewModelScope.launch {
            try {
                repository.update(walletToUpdate)
            } catch (e: Exception) {
                Log.e("WalletViewModel", "Loi khi cap nhat vi", e)
            }
        }
    }

    fun deleteWallet(wallet: Wallet) {
        viewModelScope.launch {
            try {
                repository.delete(wallet)
            } catch (e: Exception) {
                Log.e("WalletViewModel", "Loi khi xoa vi", e)
            }
        }
    }
}
