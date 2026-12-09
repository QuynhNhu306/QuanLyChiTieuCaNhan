package com.example.quanlychitieucanhan.data.repository

import com.example.quanlychitieucanhan.data.entity.Transaction
import com.example.quanlychitieucanhan.data.entity.Wallet
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class FirestoreSyncManager {
    private val firestore = FirebaseFirestore.getInstance()

    // Sao lưu toàn bộ dữ liệu lên Cloud Firestore (giới hạn thời gian chờ tối đa 15 giây)
    suspend fun backupData(userId: Int, transactions: List<Transaction>, wallets: List<Wallet>): Boolean {
        return try {
            val result = withTimeoutOrNull(15000L) {
                val userDoc = firestore.collection("users").document(userId.toString())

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

    // Khôi phục dữ liệu từ Cloud về máy (giới hạn thời gian chờ tối đa 15 giây)
    suspend fun restoreData(userId: Int): Pair<List<Transaction>, List<Wallet>> {
        return try {
            val result = withTimeoutOrNull(15000L) {
                val userDoc = firestore.collection("users").document(userId.toString())

                val txSnapshot = userDoc.collection("transactions").get().await()
                val transactions = txSnapshot.toObjects(Transaction::class.java)

                val walletSnapshot = userDoc.collection("wallets").get().await()
                val wallets = walletSnapshot.toObjects(Wallet::class.java)

                Pair(transactions, wallets)
            }
            result ?: Pair(emptyList(), emptyList())
        } catch (e: Exception) {
            e.printStackTrace()
            Pair(emptyList(), emptyList())
        }
    }
}
