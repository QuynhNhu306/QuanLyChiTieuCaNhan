package com.example.quanlychitieucanhan.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.quanlychitieucanhan.data.database.AppDatabase
import com.example.quanlychitieucanhan.data.entity.User
import com.example.quanlychitieucanhan.data.repository.FirestoreSyncManager
import com.example.quanlychitieucanhan.data.repository.UserRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = UserRepository(
        AppDatabase.getInstance(application).userDao()
    )
    private val firestoreSync = FirestoreSyncManager()

    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()

    private val _profileState = MutableStateFlow<ProfileState>(ProfileState.Idle)
    val profileState: StateFlow<ProfileState> = _profileState.asStateFlow()

    fun loadUser(userId: Int) {
        viewModelScope.launch {
            var targetId = userId
            if (targetId <= 0) {
                targetId = repository.getAllUsers().first().firstOrNull()?.userId ?: 1
            }
            val loaded = repository.findById(targetId)
            _user.value = loaded
        }
    }

    /** Lưu file ảnh đại diện vào bộ nhớ nội bộ của ứng dụng để không bị mất khi thoát màn hình */
    fun saveAvatarImage(context: Context, userId: Int, imageUri: Uri): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(imageUri) ?: return imageUri.toString()
            val file = File(context.filesDir, "avatar_$userId.jpg")
            val outputStream = FileOutputStream(file)
            inputStream.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
            file.absolutePath
        } catch (e: Exception) {
            Log.e("ProfileViewModel", "Loi khi luu anh avatar vao bo nho noi bo", e)
            imageUri.toString()
        }
    }

    /** Cập nhật tên hiển thị và/hoặc ảnh đại diện */
    fun updateProfile(
        userId: Int,
        displayName: String,
        avatarPath: String?,
        onSuccess: () -> Unit
    ) {
        if (displayName.isBlank()) {
            _profileState.value = ProfileState.Error("Tên hiển thị không được để trống")
            return
        }
        viewModelScope.launch {
            _profileState.value = ProfileState.Loading
            var targetId = userId
            if (targetId <= 0) {
                targetId = _user.value?.userId ?: repository.getAllUsers().first().firstOrNull()?.userId ?: 1
            }
            repository.updateProfile(targetId, displayName.trim(), avatarPath)
            _user.value = repository.findById(targetId)
            _profileState.value = ProfileState.Success("Cập nhật hồ sơ thành công")
            onSuccess()
        }
    }

    /** Đổi mật khẩu — kiểm tra mật khẩu cũ trước */
    fun changePassword(
        userId: Int,
        oldPassword: String,
        newPassword: String,
        confirmPassword: String,
        onSuccess: () -> Unit
    ) {
        when {
            oldPassword.isBlank() || newPassword.isBlank() ->
                _profileState.value = ProfileState.Error("Vui lòng điền đầy đủ thông tin")
            newPassword.length < 6 ->
                _profileState.value = ProfileState.Error("Mật khẩu mới phải có ít nhất 6 ký tự")
            newPassword != confirmPassword ->
                _profileState.value = ProfileState.Error("Mật khẩu xác nhận không khớp")
            else -> viewModelScope.launch {
                _profileState.value = ProfileState.Loading
                var targetId = userId
                if (targetId <= 0) targetId = _user.value?.userId ?: 1
                val current = repository.findById(targetId)
                if (current == null || current.passwordHash != md5(oldPassword)) {
                    _profileState.value = ProfileState.Error("Mật khẩu hiện tại không đúng")
                    return@launch
                }
                repository.changePassword(targetId, md5(newPassword))
                _profileState.value = ProfileState.Success("Đổi mật khẩu thành công")
                onSuccess()
            }
        }
    }

    /** Sao lưu dữ liệu lên Cloud Firestore theo username */
    fun backupToCloud(userId: Int) {
        viewModelScope.launch {
            _profileState.value = ProfileState.Loading
            try {
                var targetId = userId
                if (targetId <= 0) targetId = _user.value?.userId ?: 1
                val db = AppDatabase.getInstance(getApplication())
                val user = repository.findById(targetId)
                val username = user?.username ?: "user_$targetId"

                val transactions = db.transactionDao().getTransactionsByUser(targetId).first()
                val wallets = db.walletDao().getWalletsForUser(targetId).first()

                val success = firestoreSync.backupData(username, transactions, wallets)
                if (success) {
                    _profileState.value = ProfileState.Success("Sao lưu dữ liệu lên Cloud thành công!")
                } else {
                    _profileState.value = ProfileState.Error("Sao lưu thất bại, vui lòng kiểm tra kết nối.")
                }
            } catch (e: Exception) {
                _profileState.value = ProfileState.Error("Lỗi sao lưu: ${e.localizedMessage}")
            }
        }
    }

    /** Khôi phục dữ liệu từ Cloud Firestore theo username */
    fun restoreFromCloud(userId: Int) {
        viewModelScope.launch {
            _profileState.value = ProfileState.Loading
            try {
                var targetId = userId
                if (targetId <= 0) targetId = _user.value?.userId ?: 1
                val user = repository.findById(targetId)
                val username = user?.username ?: "user_$targetId"

                val (transactions, wallets) = firestoreSync.restoreData(username)
                val db = AppDatabase.getInstance(getApplication())

                wallets.forEach { w ->
                    val restoredWallet = w.copy(userId = targetId)
                    db.walletDao().insert(restoredWallet)
                }
                transactions.forEach { tx ->
                    val restoredTx = tx.copy(userId = targetId)
                    db.transactionDao().insert(restoredTx)
                }

                _profileState.value = ProfileState.Success("Khôi phục dữ liệu từ Cloud thành công!")
            } catch (e: Exception) {
                _profileState.value = ProfileState.Error("Lỗi khôi phục: ${e.localizedMessage}")
            }
        }
    }

    fun resetState() { _profileState.value = ProfileState.Idle }

    /** Xoá tài khoản — yêu cầu nhập mật khẩu để xác nhận */
    fun deleteAccount(
        userId: Int,
        password: String,
        onSuccess: () -> Unit
    ) {
        if (password.isBlank()) {
            _profileState.value = ProfileState.Error("Vui lòng nhập mật khẩu để xác nhận")
            return
        }
        viewModelScope.launch {
            _profileState.value = ProfileState.Loading
            var targetId = userId
            if (targetId <= 0) targetId = _user.value?.userId ?: 1
            val current = repository.findById(targetId)
            if (current == null || current.passwordHash != md5(password)) {
                _profileState.value = ProfileState.Error("Mật khẩu không đúng")
                return@launch
            }
            repository.delete(current)
            _profileState.value = ProfileState.Deleted
            onSuccess()
        }
    }

    private fun md5(input: String): String {
        val md = MessageDigest.getInstance("MD5")
        return md.digest(input.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}

sealed class ProfileState {
    object Idle    : ProfileState()
    object Loading : ProfileState()
    object Deleted : ProfileState()
    data class Success(val message: String) : ProfileState()
    data class Error(val message: String)   : ProfileState()
}
