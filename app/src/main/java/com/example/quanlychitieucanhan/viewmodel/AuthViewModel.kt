package com.example.quanlychitieucanhan.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.quanlychitieucanhan.data.database.AppDatabase
import com.example.quanlychitieucanhan.data.entity.User
import com.example.quanlychitieucanhan.data.repository.UserRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: UserRepository = UserRepository(
        AppDatabase.getInstance(application).userDao()
    )

    private val firebaseAuth = FirebaseAuth.getInstance()
    private val prefs = application.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)

    val rememberedUsername: String
        get() = prefs.getString("remembered_username", "") ?: ""

    val isRemembered: Boolean
        get() = prefs.getBoolean("is_remembered", false)

    private val _loginState = MutableStateFlow<LoginState>(LoginState.Idle)
    val loginState: StateFlow<LoginState> = _loginState.asStateFlow()

    // Lưu thông tin user đang đăng nhập
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    /** Kiểm tra tự động đăng nhập (nếu đã bật "Ghi nhớ" và chưa quá 30 ngày) */
    fun checkAutoLogin(onAutoLoginSuccess: (userId: Int, isAdmin: Boolean) -> Unit) {
        val isRemembered = prefs.getBoolean("is_remembered", false)
        val loginTime = prefs.getLong("login_timestamp", 0L)
        val savedUserId = prefs.getInt("saved_user_id", -1)
        val thirtyDaysMillis = 30L * 24 * 60 * 60 * 1000 // 30 ngày tính theo mili-giây

        if (isRemembered && savedUserId != -1 && (System.currentTimeMillis() - loginTime < thirtyDaysMillis)) {
            viewModelScope.launch {
                val user = repository.findById(savedUserId)
                if (user != null) {
                    _currentUser.value = user
                    onAutoLoginSuccess(user.userId, user.role == "ADMIN")
                }
            }
        }
    }

    fun login(username: String, password: String, rememberMe: Boolean, onNavigate: (Boolean) -> Unit) {
        if (username.isBlank() || password.isBlank()) {
            _loginState.value = LoginState.Error("Vui lòng điền đầy đủ thông tin")
            return
        }

        viewModelScope.launch {
            _loginState.value = LoginState.Loading
            val cleanUsername = username.trim()
            val emailForFirebase = if (cleanUsername.contains("@")) cleanUsername else "$cleanUsername@quanlychitieu.local"

            try {
                // Thử đăng nhập qua Firebase Auth
                val authResult = firebaseAuth.signInWithEmailAndPassword(emailForFirebase, password).await()
                val firebaseUser = authResult.user

                if (firebaseUser != null) {
                    // Kiểm tra user trong Room DB local, nếu chưa có thì tạo mới
                    var user = repository.findByUsername(cleanUsername)
                    if (user == null) {
                        val newUserId = repository.register(
                            User(
                                username = cleanUsername,
                                passwordHash = md5(password),
                                displayName = cleanUsername,
                                role = if (cleanUsername == "admin") "ADMIN" else "USER"
                            )
                        ).toInt()
                        user = repository.findById(newUserId)
                    }

                    if (user != null) {
                        _currentUser.value = user
                        _loginState.value = LoginState.Success

                        if (rememberMe) {
                            prefs.edit()
                                .putBoolean("is_remembered", true)
                                .putInt("saved_user_id", user.userId)
                                .putString("remembered_username", cleanUsername)
                                .putLong("login_timestamp", System.currentTimeMillis())
                                .apply()
                        } else {
                            prefs.edit().clear().apply()
                        }

                        onNavigate(user.role == "ADMIN")
                    } else {
                        _loginState.value = LoginState.Error("Không thể tải thông tin người dùng")
                    }
                }
            } catch (e: Exception) {
                // Fallback: Kiểm tra Room DB local (nếu mất mạng hoặc tài khoản local)
                val passwordHash = md5(password)
                val localUser = repository.login(cleanUsername, passwordHash)
                if (localUser != null) {
                    _currentUser.value = localUser
                    _loginState.value = LoginState.Success

                    if (rememberMe) {
                        prefs.edit()
                            .putBoolean("is_remembered", true)
                            .putInt("saved_user_id", localUser.userId)
                            .putString("remembered_username", cleanUsername)
                            .putLong("login_timestamp", System.currentTimeMillis())
                            .apply()
                    } else {
                        prefs.edit().clear().apply()
                    }

                    onNavigate(localUser.role == "ADMIN")
                } else {
                    val userExists = repository.findByUsername(cleanUsername) != null
                    _loginState.value = if (userExists)
                        LoginState.Error("Mật khẩu không đúng")
                    else
                        LoginState.UserNotFound(cleanUsername)
                }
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
            val cleanUsername = username.trim()
            val emailForFirebase = if (cleanUsername.contains("@")) cleanUsername else "$cleanUsername@quanlychitieu.local"

            try {
                // 1. Thử tạo tài khoản trên Firebase Auth (bắt lỗi nếu chưa bật Sign-in method)
                try {
                    firebaseAuth.createUserWithEmailAndPassword(emailForFirebase, password).await()
                } catch (e: Exception) {
                    e.printStackTrace() // Cho phép fallback sang Room DB nếu chưa cấu hình trên Firebase console
                }

                // 2. Kiểm tra tên đăng nhập đã tồn tại trong Room DB local chưa
                val existing = repository.findByUsername(cleanUsername)
                if (existing != null) {
                    onError("Tên đăng nhập đã tồn tại")
                    return@launch
                }

                // 3. Lưu vào Room DB local
                repository.register(
                    User(
                        username = cleanUsername,
                        passwordHash = md5(password),
                        displayName = displayName.trim(),
                        role = "USER"
                    )
                )
                onSuccess()
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Đăng ký thất bại")
            }
        }
    }

    fun logout() {
        prefs.edit().clear().apply() // Xóa phiên đăng nhập khi người dùng bấm đăng xuất
        firebaseAuth.signOut()
        _currentUser.value = null
        _loginState.value = LoginState.Idle
    }

    fun resetPassword(
        username: String,
        newPass: String,
        confirmPass: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (username.isBlank() || newPass.isBlank() || confirmPass.isBlank()) {
            onError("Vui lòng điền đầy đủ thông tin")
            return
        }
        if (newPass.length < 6) {
            onError("Mật khẩu mới phải có ít nhất 6 ký tự")
            return
        }
        if (newPass != confirmPass) {
            onError("Mật khẩu xác nhận không khớp")
            return
        }

        viewModelScope.launch {
            val cleanUser = username.trim()
            val existing = repository.findByUsername(cleanUser)
            if (existing == null) {
                onError("Tên đăng nhập không tồn tại")
                return@launch
            }

            repository.changePassword(existing.userId, md5(newPass))

            try {
                val emailForFirebase = if (cleanUser.contains("@")) cleanUser else "$cleanUser@quanlychitieu.local"
                val firebaseUser = firebaseAuth.currentUser
                if (firebaseUser != null) {
                    firebaseUser.updatePassword(newPass).await()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            onSuccess()
        }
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
