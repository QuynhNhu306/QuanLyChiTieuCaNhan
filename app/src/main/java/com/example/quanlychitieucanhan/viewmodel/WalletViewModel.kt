package com.example.quanlychitieucanhan.viewmodel

import android.app.Application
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
        _userId.value = userId
    }

    fun addWallet(wallet: Wallet) {
        viewModelScope.launch { repository.insert(wallet) }
    }

    fun updateWallet(wallet: Wallet) {
        viewModelScope.launch { repository.update(wallet) }
    }

    fun deleteWallet(wallet: Wallet) {
        viewModelScope.launch { repository.delete(wallet) }
    }
}
