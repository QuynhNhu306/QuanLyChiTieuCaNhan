package com.example.quanlychitieucanhan.ui.user

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quanlychitieucanhan.data.entity.Wallet
import com.example.quanlychitieucanhan.ui.common.formatCurrency
import com.example.quanlychitieucanhan.viewmodel.WalletViewModel
import com.example.quanlychitieucanhan.viewmodel.WalletWithBalance

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    userId: Int,
    viewModel: WalletViewModel,
    onBack: () -> Unit
) {
    val primaryBlue = Color(0xFF4A90E2)
    val walletsWithBalance by viewModel.walletsWithBalance.collectAsState()

    LaunchedEffect(userId) {
        viewModel.setUser(userId)
    }

    var showDialog by remember { mutableStateOf(false) }
    var editingWallet by remember { mutableStateOf<Wallet?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quản lý Ví & Tài khoản", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = primaryBlue,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingWallet = null
                    showDialog = true
                },
                containerColor = primaryBlue,
                contentColor = Color.White
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Thêm ví")
            }
        }
    ) { padding ->
        if (walletsWithBalance.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Chưa có ví hoặc tài khoản nào. Hãy thêm mới!", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(walletsWithBalance) { item ->
                    WalletItem(
                        wallet = item.wallet,
                        currentBalance = item.currentBalance,
                        primaryColor = primaryBlue,
                        onEdit = {
                            editingWallet = item.wallet
                            showDialog = true
                        },
                        onDelete = {
                            viewModel.deleteWallet(item.wallet)
                        }
                    )
                }
            }
        }

        if (showDialog) {
            WalletDialog(
                userId = userId,
                wallet = editingWallet,
                onDismiss = { showDialog = false },
                onConfirm = { wallet ->
                    if (editingWallet == null) {
                        viewModel.addWallet(wallet)
                    } else {
                        viewModel.updateWallet(wallet)
                    }
                    showDialog = false
                }
            )
        }
    }
}

@Composable
fun WalletItem(
    wallet: Wallet,
    currentBalance: Double,
    primaryColor: Color,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = wallet.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Spacer(modifier = Modifier.height(4.dp))
                val typeLabel = when (wallet.type) {
                    "BANK" -> "Tài khoản ngân hàng"
                    "CASH" -> "Tiền mặt"
                    "E_WALLET" -> "Ví điện tử"
                    else -> wallet.type
                }
                Text(
                    text = "Loại: $typeLabel",
                    fontSize = 13.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Số dư hiện tại: ${formatCurrency(currentBalance)}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
                Text(
                    text = "Số dư ban đầu: ${formatCurrency(wallet.initialBalance)}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = "Sửa", tint = primaryColor)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Xóa", tint = Color(0xFFE53935))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletDialog(
    userId: Int,
    wallet: Wallet?,
    onDismiss: () -> Unit,
    onConfirm: (Wallet) -> Unit
) {
    var name by remember { mutableStateOf(wallet?.name ?: "") }
    var balance by remember { mutableStateOf(wallet?.initialBalance?.toString() ?: "") }
    var type by remember { mutableStateOf(wallet?.type ?: "BANK") }
    var error by remember { mutableStateOf<String?>(null) }

    val types = listOf("BANK" to "Tài khoản ngân hàng", "CASH" to "Tiền mặt", "E_WALLET" to "Ví điện tử")
    var typeExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (wallet == null) "Thêm Ví / Tài khoản" else "Sửa Ví / Tài khoản") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Tên ví / Ngân hàng") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = balance,
                    onValueChange = { balance = it; error = null },
                    label = { Text("Số dư ban đầu") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Dropdown chọn loại
                ExposedDropdownMenuBox(
                    expanded = typeExpanded,
                    onExpandedChange = { typeExpanded = !typeExpanded }
                ) {
                    OutlinedTextField(
                        value = types.find { it.first == type }?.second ?: type,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Loại ví") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                    )
                    ExposedDropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false }
                    ) {
                        types.forEach { (key, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    type = key
                                    typeExpanded = false
                                }
                            )
                        }
                    }
                }

                if (error != null) {
                    Text(text = error!!, color = Color.Red, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        error = "Vui lòng nhập tên ví"
                        return@Button
                    }
                    val amount = balance.toDoubleOrNull() ?: 0.0
                    val newWallet = Wallet(
                        walletId = wallet?.walletId ?: 0,
                        userId = userId,
                        name = name.trim(),
                        initialBalance = amount,
                        type = type
                    )
                    onConfirm(newWallet)
                }
            ) {
                Text("Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy")
            }
        }
    )
}
