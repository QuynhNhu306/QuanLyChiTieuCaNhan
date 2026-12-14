package com.example.quanlychitieucanhan.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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

@Composable
fun AdminHomeScreen(
    userId: Int,
    onNavigateToUsers: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToAI: () -> Unit,
    onLogout: () -> Unit
) {
    val primaryBlue = Color(0xFF4A90E2)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Trang quản trị", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = primaryBlue,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                actions = {
                    IconButton(onClick = onLogout) {
                        Icon(Icons.Filled.Logout, contentDescription = "Đăng xuất")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Banner chào mừng admin
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = primaryBlue)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Xin chào, Quản trị viên", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Hệ thống quản lý chi tiêu cá nhân", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text("Chức năng quản trị", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)

            AdminMenuItem(
                icon = Icons.Filled.People,
                title = "Quản lý người dùng",
                subtitle = "Xem, cấp quyền, chỉnh sửa hoặc xoá tài khoản",
                color = Color(0xFF4A90E2),
                onClick = onNavigateToUsers
            )

            AdminMenuItem(
                icon = Icons.Filled.Notifications,
                title = "Quản lý thông báo",
                subtitle = "Gửi thông báo và tin tức đến người dùng",
                color = Color(0xFFF39C12),
                onClick = onNavigateToNotifications
            )

            AdminMenuItem(
                icon = Icons.Filled.SmartToy,
                title = "Trợ lý Cố vấn AI",
                subtitle = "Trò chuyện và nhận tư vấn tài chính thông minh",
                color = Color(0xFF8E44AD),
                onClick = onNavigateToAI
            )
        }
    }
}

@Composable
private fun AdminMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(color.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(26.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(subtitle, fontSize = 12.sp, color = Color.Gray)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color.LightGray)
        }
    }
}
