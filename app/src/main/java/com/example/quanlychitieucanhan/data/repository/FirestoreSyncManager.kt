package com.example.quanlychitieucanhan.data.repository

import com.example.quanlychitieucanhan.data.entity.Transaction
import com.example.quanlychitieucanhan.data.entity.Wallet
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class FirestoreSyncManager {
    private val firestore = FirebaseFirestore.getInstance()

    // Sao lưu toàn bộ dữ liệu lên Cloud Firestore theo username
    suspend fun backupData(username: String, transactions: List<Transaction>, wallets: List<Wallet>): Boolean {
        return try {
            val result = withTimeoutOrNull(15000L) {
                val userDoc = firestore.collection("users").document(username.lowercase().trim())

                // Lưu danh sách ví
                for (w in wallets) {
                    userDoc.collection("wallets").document(w.walletId.toString()).set(w).await()
                }

                // Lưu danh sách giao dịch
                for (tx in transactions) {
                    userDoc.collection("transactions").document(tx.transactionId.toString()).set(tx).await()
                }
                true
            }
            result == true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // Khôi phục dữ liệu từ Cloud về máy theo username (sử dụng mapping thủ công để tránh lỗi serialize)
    suspend fun restoreData(username: String): Pair<List<Transaction>, List<Wallet>> {
        return try {
            val result = withTimeoutOrNull(15000L) {
                val userDoc = firestore.collection("users").document(username.lowercase().trim())

                // 1. Tải giao dịch
                val txSnapshot = userDoc.collection("transactions").get().await()
                val transactions = txSnapshot.documents.mapNotNull { doc ->
                    try {
                        val transactionId = doc.getLong("transactionId")?.toInt() ?: 0
                        val userId = doc.getLong("userId")?.toInt() ?: 0
                        val categoryId = doc.getLong("categoryId")?.toInt() ?: 0
                        val walletId = doc.getLong("walletId")?.toInt() ?: 1
                        val type = doc.getString("type") ?: "EXPENSE"
                        val amount = doc.getDouble("amount") ?: 0.0
                        val transactionDate = doc.getString("transactionDate") ?: ""
                        val note = doc.getString("note")

                        Transaction(
                            transactionId = transactionId,
                            userId = userId,
                            categoryId = categoryId,
                            walletId = walletId,
                            type = type,
                            amount = amount,
                            transactionDate = transactionDate,
                            note = note
                        )
                    } catch (e: Exception) {
                        null
                    }
                }

                // 2. Tải ví
                val walletSnapshot = userDoc.collection("wallets").get().await()
                val wallets = walletSnapshot.documents.mapNotNull { doc ->
                    try {
                        val walletId = doc.getLong("walletId")?.toInt() ?: 0
                        val userId = doc.getLong("userId")?.toInt() ?: 0
                        val name = doc.getString("name") ?: ""
                        val initialBalance = doc.getDouble("initialBalance") ?: 0.0
                        val type = doc.getString("type") ?: "BANK"

                        Wallet(
                            walletId = walletId,
                            userId = userId,
                            name = name,
                            initialBalance = initialBalance,
                            type = type
                        )
                    } catch (e: Exception) {
                        null
                    }
                }

                Pair(transactions, wallets)
            }
            result ?: Pair(emptyList(), emptyList())
        } catch (e: Exception) {
            e.printStackTrace()
            Pair(emptyList(), emptyList())
        }
    }
}
