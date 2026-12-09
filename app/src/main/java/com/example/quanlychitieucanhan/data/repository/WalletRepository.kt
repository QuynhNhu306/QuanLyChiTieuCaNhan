package com.example.quanlychitieucanhan.data.repository

import com.example.quanlychitieucanhan.data.dao.WalletDao
import com.example.quanlychitieucanhan.data.entity.Wallet
import kotlinx.coroutines.flow.Flow

class WalletRepository(private val walletDao: WalletDao) {
    fun getWalletsForUser(userId: Int): Flow<List<Wallet>> = walletDao.getWalletsForUser(userId)
    suspend fun insert(wallet: Wallet) = walletDao.insert(wallet)
    suspend fun update(wallet: Wallet) = walletDao.update(wallet)
    suspend fun delete(wallet: Wallet) = walletDao.delete(wallet)
    suspend fun findById(walletId: Int) = walletDao.findById(walletId)
}
