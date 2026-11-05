package com.example.quanlychitieucanhan.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quanlychitieucanhan.ui.common.NotificationItem
import com.example.quanlychitieucanhan.viewmodel.NotificationViewModel

@Composable
fun NotificationManagementScreen(
    userId: Int,
    viewModel: NotificationViewModel,
    onBack: () -> Unit
) {
    val primaryBlue = Color(0xFF4A90E2)
    val notifications by viewModel.allNotifications.collectAsState()
    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quản lý thông báo", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = primaryBlue,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }, containerColor = primaryBlue) {
                Icon(Icons.Filled.Send, contentDescription = "Gửi thông báo", tint = Color.White)
            }
        }
    ) { padding ->
        if (notifications.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Chưa có thông báo nào.", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(notifications, key = { it.notificationId }) { notification ->
                    Box {
                        NotificationItem(notification)
                        IconButton(
                            onClick = { viewModel.deleteNotification(notification) },
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Icon(Icons.Filled.Delete, null, tint = Color(0xFFE53935), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        SendNotificationDialog(
            onDismiss = { showDialog = false },
            onSend = { title, content, targetUserId ->
                viewModel.sendNotification(title, content, targetUserId)
                showDialog = false
            }
        )
    }
}

@Composable
private fun SendNotificationDialog(
    onDismiss: () -> Unit,
    onSend: (title: String, content: String, userId: Int?) -> Unit
) {
    var title   by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var sendAll by remember { mutableStateOf(true) }
    var error   by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gửi thông báo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = { Text("Tiêu đề") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it; error = null },
                    label = { Text("Nội dung") },
                    modifier = Modifier.fillMaxWidth().height(100.dp),
                    shape = RoundedCornerShape(8.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = sendAll, onCheckedChange = { sendAll = it })
                    Text("Gửi cho tất cả người dùng", fontSize = 14.sp)
                }
                if (error != null) Text(error!!, color = Color(0xFFE53935), fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    title.isBlank()   -> error = "Vui lòng nhập tiêu đề"
                    content.isBlank() -> error = "Vui lòng nhập nội dung"
                    else -> onSend(title.trim(), content.trim(), if (sendAll) null else null)
                }
            }) { Text("Gửi") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Huỷ") } }
    )
}
