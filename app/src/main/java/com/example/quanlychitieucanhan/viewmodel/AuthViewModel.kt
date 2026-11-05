package com.example.quanlychitieucanhan.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.quanlychitieucanhan.data.database.AppDatabase
import com.example.quanlychitieucanhan.data.entity.User
import com.example.quanlychitieucanhan.data.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.security.MessageDigest

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: UserRepository = UserRepository(
        AppDatabase.getInstance(application).userDao()
    )

    private val _loginState = MutableStateFlow<LoginState>(LoginState.Idle)
    val loginState: StateFlow<LoginState> = _loginState.asStateFlow()

    // Lưu thông tin user đang đăng nhập
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    fun login(username: String, password: String, onNavigate: (Boolean) -> Unit) {
        if (username.isBlank() || password.isBlank()) {
            _loginState.value = LoginState.Error("Vui lòng điền đầy đủ thông tin")
            return
        }

        viewModelScope.launch {
            _loginState.value = LoginState.Loading
            val passwordHash = md5(password)
            val user = repository.login(username.trim(), passwordHash)
            if (user != null) {
                _currentUser.value = user
                _loginState.value = LoginState.Success
                onNavigate(user.role == "ADMIN")
            } else {
                // Kiểm tra username có tồn tại không để hiện thông báo phù hợp
                val userExists = repository.findByUsername(username.trim()) != null
                _loginState.value = if (userExists)
                    LoginState.Error("Mật khẩu không đúng")
                else
                    LoginState.UserNotFound(username.trim())
            }
        }
    }

    fun register(
        username: String,
        password: String,
        displayName: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (username.isBlank() || password.isBlank() || displayName.isBlank()) {
            onError("Vui lòng điền đầy đủ thông tin")
            return
        }
        if (password.length < 6) {
            onError("Mật khẩu phải có ít nhất 6 ký tự")
            return
        }

        viewModelScope.launch {
            val existing = repository.findByUsername(username.trim())
            if (existing != null) {
                onError("Tên đăng nhập đã tồn tại")
                return@launch
            }
            repository.register(
                User(
                    username = username.trim(),
                    passwordHash = md5(password),
                    displayName = displayName.trim(),
                    role = "USER"
                )
            )
            onSuccess()
        }
    }

    fun logout() {
        _currentUser.value = null
        _loginState.value = LoginState.Idle
    }

    fun resetState() {
        _loginState.value = LoginState.Idle
    }

    // Hash MD5 đơn giản — đủ dùng cho app local
    private fun md5(input: String): String {
        val md = MessageDigest.getInstance("MD5")
        return md.digest(input.toByteArray())
            .joinToString("") { "%02x".format(it) }
    }
}

sealed class LoginState {
    object Idle    : LoginState()
    object Loading : LoginState()
    object Success : LoginState()
    data class Error(val message: String)         : LoginState()
    data class UserNotFound(val username: String) : LoginState() // tài khoản chưa tồn tại
}
