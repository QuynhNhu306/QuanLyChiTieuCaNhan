package com.example.quanlychitieucanhan.ui.admin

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quanlychitieucanhan.data.database.AppDatabase
import com.example.quanlychitieucanhan.data.entity.User
import com.example.quanlychitieucanhan.data.repository.UserRepository
import kotlinx.coroutines.launch

@Composable
fun UserManagementScreen(onBack: () -> Unit) {
    val primaryBlue = Color(0xFF4A90E2)
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val repo = remember { UserRepository(db.userDao()) }
    val scope = rememberCoroutineScope()

    val users by repo.getAllUsers().collectAsState(initial = emptyList())
    var deleteTarget by remember { mutableStateOf<User?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Người dùng", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = primaryBlue,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(users, key = { it.userId }) { user ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA))
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (user.role == "ADMIN") Icons.Filled.AdminPanelSettings else Icons.Filled.Person,
                            contentDescription = null,
                            tint = if (user.role == "ADMIN") Color(0xFFF39C12) else primaryBlue,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.displayName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("@${user.username}", fontSize = 12.sp, color = Color.Gray)
                            Text(
                                text = if (user.role == "ADMIN") "Quản trị viên" else "Người dùng",
                                fontSize = 11.sp,
                                color = if (user.role == "ADMIN") Color(0xFFF39C12) else primaryBlue
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                scope.launch {
                                    val newRole = if (user.role == "ADMIN") "USER" else "ADMIN"
                                    repo.update(user.copy(role = newRole))
                                }
                            }) {
                                Icon(
                                    imageVector = if (user.role == "ADMIN") Icons.Filled.Person else Icons.Filled.AdminPanelSettings,
                                    contentDescription = "Đổi vai trò",
                                    tint = if (user.role == "ADMIN") primaryBlue else Color(0xFFF39C12)
                                )
                            }
                            if (user.role != "ADMIN") {
                                IconButton(onClick = { deleteTarget = user }) {
                                    Icon(Icons.Filled.Delete, null, tint = Color(0xFFE53935))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { user ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Xoá người dùng") },
            text = { Text("Xoá tài khoản \"${user.displayName}\"? Toàn bộ dữ liệu liên quan sẽ bị xoá.") },
            confirmButton = {
                Button(
                    onClick = { scope.launch { repo.delete(user) }; deleteTarget = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935))
                ) { Text("Xoá") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Huỷ") } }
        )
    }
}
