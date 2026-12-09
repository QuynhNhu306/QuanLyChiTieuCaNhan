package com.example.quanlychitieucanhan.data.dao

import androidx.room.*
import com.example.quanlychitieucanhan.data.entity.Wallet
import kotlinx.coroutines.flow.Flow

@Dao
interface WalletDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(wallet: Wallet): Long

    @Update
    suspend fun update(wallet: Wallet)

    @Delete
    suspend fun delete(wallet: Wallet)

    @Query("SELECT * FROM Wallet WHERE userId = :userId ORDER BY name ASC")
    fun getWalletsForUser(userId: Int): Flow<List<Wallet>>

    @Query("SELECT * FROM Wallet WHERE walletId = :walletId LIMIT 1")
    suspend fun findById(walletId: Int): Wallet?
}
