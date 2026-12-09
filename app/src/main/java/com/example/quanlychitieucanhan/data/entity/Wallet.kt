package com.example.quanlychitieucanhan.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "Wallet",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["userId"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("userId")]
)
data class Wallet(
    @PrimaryKey(autoGenerate = true)
    val walletId: Int = 0,
    val userId: Int,
    val name: String,               // Tên ví / ngân hàng (VD: "Vietcombank", "Tiền mặt", "Momo")
    val initialBalance: Double = 0.0, // Số dư ban đầu
    val type: String = "BANK"       // "BANK" (Ngân hàng), "CASH" (Tiền mặt), "E_WALLET" (Ví điện tử)
)
