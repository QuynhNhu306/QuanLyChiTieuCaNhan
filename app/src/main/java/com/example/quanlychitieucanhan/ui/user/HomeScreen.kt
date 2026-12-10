package com.example.quanlychitieucanhan.ui.user

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quanlychitieucanhan.data.entity.Transaction
import com.example.quanlychitieucanhan.ui.common.TransactionItem
import com.example.quanlychitieucanhan.ui.common.formatCurrency
import com.example.quanlychitieucanhan.viewmodel.NotificationViewModel
import com.example.quanlychitieucanhan.viewmodel.TransactionViewModel

@Composable
fun HomeScreen(
    userId: Int,
    transactionViewModel: TransactionViewModel,
    notificationViewModel: NotificationViewModel,
    onNavigateToTransactions: () -> Unit,
    onNavigateToCategories: () -> Unit,
    onNavigateToBudget: () -> Unit,
    onNavigateToStatistics: () -> Unit,
    onNavigateToWallet: () -> Unit,
    onNavigateToAI: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onLogout: () -> Unit
) {
    val primaryBlue  = Color(0xFF4A90E2)
    val income       by transactionViewModel.totalIncome.collectAsState()
    val expense      by transactionViewModel.totalExpense.collectAsState()
    val recent       by transactionViewModel.recentTransactions.collectAsState()
    val unreadCount  by notificationViewModel.unreadCount.collectAsState()
    val balance = income - expense

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tổng quan", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = primaryBlue,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                actions = {
                    IconButton(onClick = onNavigateToProfile) {
                        Icon(Icons.Filled.AccountCircle, contentDescription = "Hồ sơ")
                    }
                    // Icon chuông với badge số chưa đọc
                    BadgedBox(
                        badge = {
                            if (unreadCount > 0) {
                                Badge {
                                    Text(
                                        text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    ) {
                        IconButton(onClick = onNavigateToNotifications) {
                            Icon(Icons.Filled.Notifications, contentDescription = "Thông báo")
                        }
                    }
                    IconButton(onClick = onLogout) {
                        Icon(Icons.Filled.Logout, contentDescription = "Đăng xuất")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Thẻ tổng quan tài chính
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = primaryBlue)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("Số dư tháng này", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                        Text(
                            text = formatCurrency(balance),
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Thu nhập", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                                Text(formatCurrency(income), color = Color(0xFF98FB98), fontWeight = FontWeight.SemiBold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Chi tiêu", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                                Text(formatCurrency(expense), color = Color(0xFFFFB6C1), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Menu chức năng
            item {
                Text("Chức năng", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MenuButton(Icons.Filled.Receipt,        "Giao dịch",  primaryBlue, onNavigateToTransactions)
                        MenuButton(Icons.Filled.Category,       "Danh mục",   primaryBlue, onNavigateToCategories)
                        MenuButton(Icons.Filled.AccountBalance, "Ngân sách",  primaryBlue, onNavigateToBudget)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MenuButton(Icons.Filled.BarChart,       "Thống kê",   primaryBlue, onNavigateToStatistics)
                        MenuButton(Icons.Filled.Wallet,         "Ví / TK",    primaryBlue, onNavigateToWallet)
                        MenuButton(Icons.Filled.SmartToy,       "Cố vấn AI",  primaryBlue, onNavigateToAI)
                    }
                }
            }

            // Giao dịch gần đây
            item {
                Text("Giao dịch gần đây", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            if (recent.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Chưa có giao dịch nào", color = Color.Gray, fontSize = 14.sp)
                    }
                }
            } else {
                items(recent) { tx ->
                    TransactionItem(tx)
                }
            }

            item {
                TextButton(
                    onClick = onNavigateToTransactions,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Xem tất cả giao dịch →", color = primaryBlue)
                }
            }
        }
    }
}

@Composable
private fun MenuButton(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(color.copy(alpha = 0.12f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(28.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, fontSize = 12.sp, color = Color.DarkGray)
    }
}
