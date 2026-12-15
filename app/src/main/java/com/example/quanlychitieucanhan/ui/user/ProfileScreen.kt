package com.example.quanlychitieucanhan.ui.user

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.quanlychitieucanhan.viewmodel.ProfileState
import com.example.quanlychitieucanhan.viewmodel.ProfileViewModel

@Composable
fun ProfileScreen(
    userId: Int,
    viewModel: ProfileViewModel,
    onBack: () -> Unit,
    onAccountDeleted: () -> Unit = {}
) {
    val primaryBlue = Color(0xFF4A90E2)
    val context = LocalContext.current

    val user         by viewModel.user.collectAsState()
    val profileState by viewModel.profileState.collectAsState()
    val isLoading    = profileState is ProfileState.Loading

    // Tự động khôi phục activeUserId từ user nếu userId = 0
    val activeUserId = if (userId > 0) userId else (user?.userId ?: 1)

    // Load user khi vào màn hình
    LaunchedEffect(userId) { viewModel.loadUser(userId) }

    // Các state chỉnh sửa
    var displayName  by remember(user) { mutableStateOf(user?.displayName ?: "") }
    var avatarUri    by remember(user) { mutableStateOf<Uri?>(
        user?.avatarPath?.let { path ->
            if (path.startsWith("content://") || path.startsWith("file://")) Uri.parse(path)
            else Uri.fromFile(java.io.File(path))
        }
    )}

    // Đổi mật khẩu
    var oldPassword  by remember { mutableStateOf("") }
    var newPassword  by remember { mutableStateOf("") }
    var confirmPass  by remember { mutableStateOf("") }
    var showOld      by remember { mutableStateOf(false) }
    var showNew      by remember { mutableStateOf(false) }
    var showConfirm  by remember { mutableStateOf(false) }

    // Snackbar
    val snackbarHost = remember { SnackbarHostState() }
    LaunchedEffect(profileState) {
        when (val s = profileState) {
            is ProfileState.Success -> {
                snackbarHost.showSnackbar(s.message)
                viewModel.resetState()
                oldPassword = ""; newPassword = ""; confirmPass = ""
            }
            is ProfileState.Error -> {
                snackbarHost.showSnackbar(s.message)
                viewModel.resetState()
            }
            is ProfileState.Deleted -> onAccountDeleted()
            else -> {}
        }
    }

    // State cho dialog xoá tài khoản
    var showDeleteDialog    by remember { mutableStateOf(false) }
    var deletePassword      by remember { mutableStateOf("") }
    var showDeletePassword  by remember { mutableStateOf(false) }

    // Image picker
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { avatarUri = it }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Hồ sơ cá nhân", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, null) }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = primaryBlue,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHost) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {

            // ── Avatar ────────────────────────────────────────
            Box(contentAlignment = Alignment.BottomEnd) {
                if (avatarUri != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(avatarUri)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(110.dp)
                            .clip(CircleShape)
                            .border(3.dp, primaryBlue, CircleShape)
                    )
                } else {
                    // Avatar mặc định — chữ cái đầu tên
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .clip(CircleShape)
                            .background(primaryBlue)
                            .border(3.dp, primaryBlue, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = user?.displayName?.firstOrNull()?.uppercaseChar()?.toString() ?: "U",
                            fontSize = 42.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Nút camera nhỏ ở góc dưới phải
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(primaryBlue)
                        .clickable { imagePicker.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.CameraAlt,
                        contentDescription = "Chọn ảnh",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Tên đăng nhập (chỉ đọc)
            user?.let {
                Text(
                    text = "@${it.username}",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
                Text(
                    text = if (it.role == "ADMIN") "Quản trị viên" else "Người dùng",
                    fontSize = 12.sp,
                    color = if (it.role == "ADMIN") Color(0xFFF39C12) else primaryBlue,
                    fontWeight = FontWeight.Medium
                )
            }

            HorizontalDivider()

            // ── Section: Thông tin cá nhân ────────────────────
            SectionCard(title = "Thông tin cá nhân") {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Họ và tên") },
                    leadingIcon = { Icon(Icons.Filled.Person, null, tint = primaryBlue) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primaryBlue,
                        unfocusedBorderColor = Color.LightGray
                    )
                )

                Spacer(Modifier.height(4.dp))

                // Xem trước ảnh đã chọn (nếu có)
                if (avatarUri != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Image, null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Ảnh đã chọn",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { avatarUri = null }) {
                            Text("Xoá ảnh", color = Color(0xFFE53935), fontSize = 12.sp)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = {
                        val savedAvatarPath = avatarUri?.let { uri ->
                            if (uri.scheme == "file") uri.path
                            else viewModel.saveAvatarImage(context, activeUserId, uri)
                        }
                        viewModel.updateProfile(
                            userId      = activeUserId,
                            displayName = displayName,
                            avatarPath  = savedAvatarPath,
                            onSuccess   = {}
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    enabled = !isLoading,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryBlue)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Save, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Lưu thay đổi", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // ── Section: Đổi mật khẩu ─────────────────────────
            SectionCard(title = "Đổi mật khẩu") {
                PasswordField(
                    value       = oldPassword,
                    onChange    = { oldPassword = it },
                    label       = "Mật khẩu hiện tại",
                    visible     = showOld,
                    onToggle    = { showOld = !showOld },
                    enabled     = !isLoading,
                    primaryBlue = primaryBlue
                )
                Spacer(Modifier.height(8.dp))
                PasswordField(
                    value       = newPassword,
                    onChange    = { newPassword = it },
                    label       = "Mật khẩu mới",
                    visible     = showNew,
                    onToggle    = { showNew = !showNew },
                    enabled     = !isLoading,
                    primaryBlue = primaryBlue
                )
                Spacer(Modifier.height(8.dp))
                PasswordField(
                    value       = confirmPass,
                    onChange    = { confirmPass = it },
                    label       = "Xác nhận mật khẩu mới",
                    visible     = showConfirm,
                    onToggle    = { showConfirm = !showConfirm },
                    enabled     = !isLoading,
                    primaryBlue = primaryBlue
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        viewModel.changePassword(
                            userId          = userId,
                            oldPassword     = oldPassword,
                            newPassword     = newPassword,
                            confirmPassword = confirmPass,
                            onSuccess       = {}
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    enabled = !isLoading && oldPassword.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5C6BC0))
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Lock, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Đổi mật khẩu", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // ── Section: Sao lưu & Khôi phục dữ liệu Cloud ───────
            SectionCard(title = "Đám mây & Sao lưu") {
                Button(
                    onClick = { viewModel.backupToCloud(userId) },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    enabled = !isLoading,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00897B))
                ) {
                    Icon(Icons.Filled.CloudUpload, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sao lưu lên Cloud", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { viewModel.restoreFromCloud(userId) },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    enabled = !isLoading,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF00897B)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00897B))
                ) {
                    Icon(Icons.Filled.CloudDownload, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Khôi phục từ Cloud", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(8.dp))

            // ── Section: Xoá tài khoản ────────────────────────
            Card(
                modifier  = Modifier.fillMaxWidth(),
                shape     = RoundedCornerShape(14.dp),
                colors    = CardDefaults.cardColors(containerColor = Color(0xFFFFF3F3)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text       = "Vùng nguy hiểm",
                        fontWeight = FontWeight.Bold,
                        fontSize   = 15.sp,
                        color      = Color(0xFFE53935)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text       = "Xoá tài khoản sẽ xoá toàn bộ dữ liệu giao dịch, ngân sách và danh mục. Hành động này không thể hoàn tác.",
                        fontSize   = 13.sp,
                        color      = Color.Gray,
                        lineHeight = 18.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    OutlinedButton(
                        onClick  = { showDeleteDialog = true },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        enabled  = !isLoading,
                        shape    = RoundedCornerShape(10.dp),
                        colors   = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE53935)),
                        border   = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE53935))
                    ) {
                        Icon(Icons.Filled.DeleteForever, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Xoá tài khoản", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    // ── Dialog xác nhận xoá tài khoản ────────────────────────
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog   = false
                deletePassword     = ""
                showDeletePassword = false
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Warning,
                        contentDescription = null,
                        tint     = Color(0xFFE53935),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Xác nhận xoá tài khoản", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text     = "Toàn bộ dữ liệu của bạn sẽ bị xoá vĩnh viễn.\nNhập mật khẩu để xác nhận:",
                        fontSize = 14.sp,
                        color    = Color.DarkGray
                    )
                    OutlinedTextField(
                        value         = deletePassword,
                        onValueChange = { deletePassword = it },
                        label         = { Text("Mật khẩu") },
                        modifier      = Modifier.fillMaxWidth(),
                        singleLine    = true,
                        shape         = RoundedCornerShape(10.dp),
                        visualTransformation = if (showDeletePassword)
                            VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showDeletePassword = !showDeletePassword }) {
                                Icon(
                                    imageVector = if (showDeletePassword)
                                        Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    contentDescription = null,
                                    tint = Color.Gray
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor   = Color(0xFFE53935),
                            unfocusedBorderColor = Color.LightGray
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAccount(
                            userId    = userId,
                            password  = deletePassword,
                            onSuccess = {
                                showDeleteDialog = false
                                deletePassword   = ""
                            }
                        )
                    },
                    enabled = deletePassword.isNotBlank() && !isLoading,
                    colors  = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935))
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color       = Color.White,
                            modifier    = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Xác nhận xoá", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog   = false
                        deletePassword     = ""
                        showDeletePassword = false
                    }
                ) {
                    Text("Huỷ", color = Color.Gray)
                }
            }
        )
    }
}
@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.DarkGray)
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

// ── Field mật khẩu tái sử dụng ───────────────────────────────
@Composable
private fun PasswordField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggle: () -> Unit,
    enabled: Boolean,
    primaryBlue: Color
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        leadingIcon = { Icon(Icons.Filled.Lock, null, tint = primaryBlue) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                    contentDescription = null,
                    tint = Color.Gray
                )
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = primaryBlue,
            unfocusedBorderColor = Color.LightGray
        )
    )
}
