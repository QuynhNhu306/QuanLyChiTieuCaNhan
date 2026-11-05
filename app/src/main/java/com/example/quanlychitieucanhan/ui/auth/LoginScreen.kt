package com.example.quanlychitieucanhan.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quanlychitieucanhan.R
import com.example.quanlychitieucanhan.viewmodel.AuthViewModel
import com.example.quanlychitieucanhan.viewmodel.LoginState

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onNavigateToHome: (Boolean) -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToForgotPassword: () -> Unit
) {
    var username        by remember { mutableStateOf("") }
    var password        by remember { mutableStateOf("") }
    var rememberMe      by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }

    val loginState by viewModel.loginState.collectAsState()
    val isLoading  = loginState is LoginState.Loading

    // Lỗi thông thường (sai mật khẩu, thiếu thông tin...)
    val errorMessage = (loginState as? LoginState.Error)?.message

    // Tài khoản chưa tồn tại → hiện dialog gợi ý đăng ký
    val userNotFound = loginState as? LoginState.UserNotFound

    val primaryBlue = Color(0xFF4A90E2)

    // Dialog gợi ý đăng ký
    if (userNotFound != null) {
        AlertDialog(
            onDismissRequest = { viewModel.resetState() },
            title = {
                Text(
                    text = "Tài khoản chưa có",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = "Tài khoản \"${userNotFound.username}\" chưa được đăng ký.\n\nBạn có muốn tạo tài khoản mới không?",
                    fontSize = 14.sp,
                    color = Color.DarkGray,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetState()
                        onNavigateToRegister()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primaryBlue)
                ) {
                    Text("Đăng ký ngay", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.resetState() }) {
                    Text("Huỷ", color = Color.Gray)
                }
            }
        )
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Color.White) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Logo
            Image(
                painter            = painterResource(id = R.drawable.ic_piggy_bank),
                contentDescription = "Logo heo tiết kiệm",
                modifier           = Modifier.size(110.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text       = "Chào mừng quay lại",
                fontSize   = 24.sp,
                fontWeight = FontWeight.Bold,
                color      = Color.Black
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Tên đăng nhập
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(text = "Tên đăng nhập", fontSize = 14.sp, color = Color.Gray)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value         = username,
                    onValueChange = { username = it; viewModel.resetState() },
                    placeholder   = { Text("Nhập tên đăng nhập", color = Color.LightGray) },
                    modifier      = Modifier.fillMaxWidth(),
                    shape         = MaterialTheme.shapes.medium,
                    singleLine    = true,
                    enabled       = !isLoading,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = Color.LightGray,
                        focusedBorderColor   = primaryBlue
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Mật khẩu
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(text = "Mật khẩu", fontSize = 14.sp, color = Color.Gray)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value         = password,
                    onValueChange = { password = it; viewModel.resetState() },
                    placeholder   = { Text("Nhập mật khẩu", color = Color.LightGray) },
                    modifier      = Modifier.fillMaxWidth(),
                    shape         = MaterialTheme.shapes.medium,
                    singleLine    = true,
                    enabled       = !isLoading,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        val icon = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(imageVector = icon, contentDescription = "Ẩn/Hiện mật khẩu")
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = Color.LightGray,
                        focusedBorderColor   = primaryBlue
                    )
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Ghi nhớ & Quên mật khẩu
            Row(
                modifier            = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment   = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked       = rememberMe,
                        onCheckedChange = { rememberMe = it },
                        enabled       = !isLoading,
                        colors        = CheckboxDefaults.colors(checkedColor = primaryBlue)
                    )
                    Text(text = "Ghi nhớ", fontSize = 14.sp, color = Color.DarkGray)
                }
                Text(
                    text       = "Quên mật khẩu?",
                    fontSize   = 14.sp,
                    color      = primaryBlue,
                    fontWeight = FontWeight.Medium,
                    modifier   = Modifier.clickable(enabled = !isLoading) { onNavigateToForgotPassword() }
                )
            }

            // Thông báo lỗi (sai mật khẩu, bỏ trống...)
            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text     = errorMessage,
                    color    = Color(0xFFE53935),
                    fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Nút Đăng nhập
            Button(
                onClick = {
                    viewModel.login(username, password) { isAdmin ->
                        onNavigateToHome(isAdmin)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                enabled  = !isLoading,
                colors   = ButtonDefaults.buttonColors(
                    containerColor         = primaryBlue,
                    disabledContainerColor = primaryBlue.copy(alpha = 0.5f)
                ),
                shape = MaterialTheme.shapes.medium
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color       = Color.White,
                        modifier    = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        text       = "Đăng nhập",
                        fontSize   = 16.sp,
                        color      = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text       = "Đăng ký tài khoản mới",
                fontSize   = 14.sp,
                color      = primaryBlue,
                fontWeight = FontWeight.Medium,
                modifier   = Modifier.clickable(enabled = !isLoading) { onNavigateToRegister() }
            )
        }
    }
}
