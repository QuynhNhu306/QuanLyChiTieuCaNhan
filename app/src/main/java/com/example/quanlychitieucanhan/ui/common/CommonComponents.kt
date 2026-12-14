package com.example.quanlychitieucanhan.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quanlychitieucanhan.data.entity.Notification
import com.example.quanlychitieucanhan.data.entity.Transaction
import java.text.NumberFormat
import java.util.Locale

// ─────────────────────────────────────────────────────────────
// Hàm tiện ích dùng chung
// ─────────────────────────────────────────────────────────────

/** Format số tiền sang định dạng tiếng Việt: 1.500.000 đ */
fun formatCurrency(amount: Double): String {
    val format = NumberFormat.getNumberInstance(Locale("vi", "VN"))
    return "${format.format(amount)} đ"
}

// ─────────────────────────────────────────────────────────────
// UI Components dùng chung
// ─────────────────────────────────────────────────────────────

/**
 * Card hiển thị 1 giao dịch — dùng ở HomeScreen và TransactionScreen.
 */
@Composable
fun TransactionItem(tx: Transaction, categoryName: String = if (tx.type == "INCOME") "Thu nhập" else "Chi tiêu") {
    val isIncome     = tx.type == "INCOME"
    val amountColor  = if (isIncome) Color(0xFF2E7D32) else Color(0xFFC62828)
    val amountPrefix = if (isIncome) "+" else "-"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(12.dp),
        colors   = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA))
    ) {
        Row(
            modifier          = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        if (isIncome) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                        RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector      = if (isIncome) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown,
                    contentDescription = null,
                    tint             = if (isIncome) Color(0xFF2E7D32) else Color(0xFFC62828),
                    modifier         = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text       = categoryName,
                    fontWeight = FontWeight.Bold,
                    fontSize   = 14.sp
                )
                if (!tx.note.isNullOrBlank()) {
                    Text(
                        text     = tx.note,
                        color    = Color.DarkGray,
                        fontSize = 12.sp
                    )
                }
                Text(tx.transactionDate, color = Color.Gray, fontSize = 11.sp)
            }
            Text(
                text       = "$amountPrefix${formatCurrency(tx.amount)}",
                color      = amountColor,
                fontWeight = FontWeight.Bold,
                fontSize   = 14.sp
            )
        }
    }
}

/**
 * Card hiển thị 1 thông báo — dùng ở UserNotificationScreen và NotificationManagementScreen.
 */
@Composable
fun NotificationItem(notification: Notification) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(12.dp),
        colors   = CardDefaults.cardColors(containerColor = Color(0xFFF0F4FF))
    ) {
        Row(modifier = Modifier.padding(14.dp)) {
            Icon(
                Icons.Filled.Notifications,
                contentDescription = null,
                tint               = Color(0xFF4A90E2),
                modifier           = Modifier.size(22.dp).padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(notification.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(notification.content, fontSize = 13.sp, color = Color.DarkGray)
                Spacer(modifier = Modifier.height(4.dp))
                Text(notification.createdDate, fontSize = 11.sp, color = Color.Gray)
            }
        }
    }
}
