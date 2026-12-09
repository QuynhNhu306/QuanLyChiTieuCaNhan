package com.example.quanlychitieucanhan.ui.user

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quanlychitieucanhan.ui.common.NotificationItem
import com.example.quanlychitieucanhan.viewmodel.NotificationViewModel

@Composable
fun UserNotificationScreen(
    userId: Int,
    viewModel: NotificationViewModel,
    onBack: () -> Unit
) {
    val primaryBlue   = Color(0xFF4A90E2)
    val notifications by viewModel.notifications.collectAsState()

    // Tự động đánh dấu tất cả đã đọc khi mở màn hình
    LaunchedEffect(userId) { viewModel.markAllAsRead() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Thông báo", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, null) }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor        = primaryBlue,
                    titleContentColor     = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        if (notifications.isEmpty()) {
            Box(
                modifier         = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Không có thông báo nào.", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier        = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(notifications, key = { it.notificationId }) { notification ->
                    NotificationItem(notification)
                }
            }
        }
    }
}
