package com.example.quanlychitieucanhan.ui.user

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quanlychitieucanhan.viewmodel.AIViewModel
import com.example.quanlychitieucanhan.viewmodel.AiConfig
import com.example.quanlychitieucanhan.viewmodel.ChatMessage
import com.example.quanlychitieucanhan.viewmodel.ChatSession
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// 3 màn hình trong cùng một Scaffold: chat hiện tại, danh sách lịch sử, xem chi tiết 1 cuộc trò chuyện cũ
private enum class AiScreenMode { CHAT, HISTORY, DETAIL }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AIChatScreen(
    userId: Int,
    viewModel: AIViewModel,
    // Giữ các param này để AppNavigation không cần sửa signature
    income: Double,
    expense: Double,
    walletsSummary: String,
    onBack: () -> Unit
) {
    val primaryBlue = Color(0xFF4A90E2)
    val messages by viewModel.messages.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var mode by remember { mutableStateOf(AiScreenMode.CHAT) }
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var inputMessage by remember { mutableStateOf("") }

    val chatListState = rememberLazyListState()
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("vi", "VN")) }
    val selectedSession = sessions.firstOrNull { it.id == selectedId }

    // Nút Back của điện thoại: Chi tiết -> Lịch sử -> Chat
    BackHandler(enabled = mode != AiScreenMode.CHAT) {
        mode = if (mode == AiScreenMode.DETAIL) AiScreenMode.HISTORY else AiScreenMode.CHAT
    }

    // Tự động cuộn xuống khi có tin nhắn mới (hoặc khi quay lại màn hình chat)
    LaunchedEffect(messages.size, mode) {
        if (mode == AiScreenMode.CHAT && messages.isNotEmpty()) {
            chatListState.animateScrollToItem(messages.size - 1)
        }
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("Xóa toàn bộ lịch sử?") },
            text = { Text("Tất cả cuộc trò chuyện đã lưu sẽ bị xóa và không thể khôi phục.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearAllHistory()
                    showClearAllDialog = false
                }) { Text("Xóa hết", color = Color(0xFFD32F2F)) }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) { Text("Hủy") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            when (mode) {
                                AiScreenMode.CHAT -> "Cố vấn tài chính AI"
                                AiScreenMode.HISTORY -> "Lịch sử trò chuyện"
                                AiScreenMode.DETAIL -> selectedSession?.title ?: "Cuộc trò chuyện"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            when (mode) {
                                AiScreenMode.CHAT -> "Gemini (${AiConfig.MODEL})"
                                AiScreenMode.HISTORY -> "${sessions.size} cuộc trò chuyện"
                                AiScreenMode.DETAIL ->
                                    selectedSession?.let { dateFormat.format(Date(it.updatedAt)) } ?: ""
                            },
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        when (mode) {
                            AiScreenMode.CHAT -> onBack()
                            AiScreenMode.HISTORY -> mode = AiScreenMode.CHAT
                            AiScreenMode.DETAIL -> mode = AiScreenMode.HISTORY
                        }
                    }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    when (mode) {
                        AiScreenMode.CHAT -> {
                            TextButton(onClick = { mode = AiScreenMode.HISTORY }) {
                                Text("Lịch sử", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                            IconButton(onClick = { viewModel.resetChat() }) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Cuộc trò chuyện mới")
                            }
                        }
                        AiScreenMode.HISTORY -> {
                            if (sessions.isNotEmpty()) {
                                TextButton(onClick = { showClearAllDialog = true }) {
                                    Text("Xóa hết", color = Color.White)
                                }
                            }
                        }
                        AiScreenMode.DETAIL -> {}
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = primaryBlue,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        bottomBar = {
            when (mode) {
                AiScreenMode.CHAT -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color.White,
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .navigationBarsPadding(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = inputMessage,
                                onValueChange = { inputMessage = it },
                                placeholder = { Text("Hỏi về chi tiêu, tiết kiệm, kế hoạch...") },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp, max = 120.dp),
                                shape = RoundedCornerShape(24.dp),
                                maxLines = 4,
                                enabled = !isLoading
                            )
                            Spacer(Modifier.width(8.dp))
                            IconButton(
                                onClick = {
                                    if (inputMessage.isNotBlank() && !isLoading) {
                                        viewModel.sendMessage(inputMessage.trim())
                                        inputMessage = ""
                                    }
                                },
                                enabled = inputMessage.isNotBlank() && !isLoading,
                                modifier = Modifier
                                    .size(50.dp)
                                    .background(
                                        if (inputMessage.isNotBlank() && !isLoading) primaryBlue
                                        else Color(0xFFBBBBBB),
                                        CircleShape
                                    )
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Filled.Send, contentDescription = "Gửi", tint = Color.White)
                                }
                            }
                        }
                    }
                }

                AiScreenMode.DETAIL -> {
                    // Nút thao tác khi xem một cuộc trò chuyện cũ
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color.White,
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .navigationBarsPadding(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    selectedId?.let { viewModel.deleteSession(it) }
                                    mode = AiScreenMode.HISTORY
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Xóa", color = Color(0xFFD32F2F)) }
                            Button(
                                onClick = {
                                    selectedId?.let { viewModel.openSession(it) }
                                    mode = AiScreenMode.CHAT
                                },
                                enabled = selectedSession != null && !isLoading,
                                modifier = Modifier.weight(2f),
                                colors = ButtonDefaults.buttonColors(containerColor = primaryBlue)
                            ) { Text("Tiếp tục trò chuyện") }
                        }
                    }
                }

                AiScreenMode.HISTORY -> {}
            }
        }
    ) { padding ->
        when (mode) {
            AiScreenMode.CHAT -> {
                LazyColumn(
                    state = chatListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .background(Color(0xFFF0F4F8))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages) { msg ->
                        ChatBubble(msg)
                    }
                    // Hiển thị "AI đang soạn..." khi đang chờ
                    if (isLoading) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = 16.dp, topEnd = 16.dp,
                                                bottomEnd = 16.dp, bottomStart = 4.dp
                                            )
                                        )
                                        .background(Color.White)
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = Color(0xFF4A90E2)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("AI đang soạn trả lời...", fontSize = 13.sp, color = Color.Gray)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AiScreenMode.HISTORY -> {
                if (sessions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .background(Color(0xFFF0F4F8)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Chưa có lịch sử trò chuyện.\nCác cuộc trò chuyện của bạn sẽ được lưu ở đây.",
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .background(Color(0xFFF0F4F8))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(sessions, key = { it.id }) { session ->
                            SessionItem(
                                session = session,
                                dateText = dateFormat.format(Date(session.updatedAt)),
                                onClick = {
                                    selectedId = session.id
                                    mode = AiScreenMode.DETAIL
                                }
                            )
                        }
                    }
                }
            }

            AiScreenMode.DETAIL -> {
                if (selectedSession == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .background(Color(0xFFF0F4F8)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Không tìm thấy cuộc trò chuyện.", color = Color.Gray)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .background(Color(0xFFF0F4F8))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(selectedSession.messages) { msg ->
                            ChatBubble(msg)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionItem(
    session: ChatSession,
    dateText: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Text(
            text = session.title,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = Color(0xFF1A1A1A),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "$dateText · ${session.messages.size} tin nhắn",
            fontSize = 12.sp,
            color = Color.Gray
        )
    }
}

@Composable
fun ChatBubble(message: ChatMessage) {
    val isUser = message.isUser
    val bubbleColor = if (isUser) Color(0xFF4A90E2) else Color.White
    val textColor = if (isUser) Color.White else Color(0xFF1A1A1A)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        // Avatar AI
        if (!isUser) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(Color(0xFF4A90E2), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("AI", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(6.dp))
        }

        val displayText = remember(message.text) {
            message.text
                .replace("*", "")
                .replace(Regex("FIN\\d+[-_\\s]*", RegexOption.IGNORE_CASE), "")
                .replace("  ", " ")
        }

        Box(
            modifier = Modifier
                .widthIn(max = 290.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp
                    )
                )
                .background(bubbleColor)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = displayText,
                color = textColor,
                fontSize = 14.sp,
                lineHeight = 21.sp
            )
        }

        // Avatar User
        if (isUser) {
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(Color(0xFF6B9FD4), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("Bạn", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}