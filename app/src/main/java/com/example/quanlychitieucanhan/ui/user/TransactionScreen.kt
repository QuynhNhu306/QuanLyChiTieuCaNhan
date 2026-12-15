package com.example.quanlychitieucanhan.ui.user

import android.app.Application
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.quanlychitieucanhan.data.database.AppDatabase
import com.example.quanlychitieucanhan.data.entity.Category
import com.example.quanlychitieucanhan.data.entity.Transaction
import com.example.quanlychitieucanhan.data.entity.Wallet
import com.example.quanlychitieucanhan.data.repository.CategoryRepository
import com.example.quanlychitieucanhan.data.repository.WalletRepository
import com.example.quanlychitieucanhan.ui.common.TransactionItem
import com.example.quanlychitieucanhan.viewmodel.TransactionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun TransactionScreen(
    userId: Int,
    viewModel: TransactionViewModel,
    onBack: () -> Unit
) {
    val primaryBlue = Color(0xFF4A90E2)
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val categoryRepo = remember { CategoryRepository(db.categoryDao()) }
    val walletRepo = remember { WalletRepository(db.walletDao()) }

    val routeUserId = userId
    val activeUserId by produceState(initialValue = routeUserId, routeUserId) {
        if (routeUserId > 0) {
            value = routeUserId
        } else {
            val u = withContext(Dispatchers.IO) { db.userDao().getAllUsers().firstOrNull()?.firstOrNull()?.userId ?: 1 }
            value = u
        }
    }

    LaunchedEffect(activeUserId) {
        if (activeUserId > 0) {
            viewModel.setUser(activeUserId)
        }
    }

    val transactions by viewModel.transactions.collectAsState()
    val categories by categoryRepo.getCategoriesForUser(activeUserId).collectAsState(initial = emptyList())
    val wallets by walletRepo.getWalletsForUser(activeUserId).collectAsState(initial = emptyList())
    var searchQuery by remember { mutableStateOf("") }

    val catMap = remember(categories) { categories.associateBy { it.categoryId } }
    val filteredTransactions = remember(transactions, searchQuery, catMap) {
        if (searchQuery.isBlank()) transactions
        else {
            val q = searchQuery.lowercase()
            transactions.filter { tx ->
                val catName = catMap[tx.categoryId]?.name?.lowercase() ?: ""
                val note = tx.note?.lowercase() ?: ""
                val date = tx.transactionDate.lowercase()
                catName.contains(q) || note.contains(q) || date.contains(q)
            }
        }
    }

    var showDialog by remember { mutableStateOf(false) }
    var editingTx  by remember { mutableStateOf<Transaction?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Giao dịch", fontWeight = FontWeight.Bold) },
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
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingTx = null; showDialog = true },
                containerColor = primaryBlue
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Thêm giao dịch", tint = Color.White)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            // Thanh tìm kiếm theo danh mục, ghi chú hoặc ngày
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    viewModel.setSearchQuery(it)
                },
                placeholder = { Text("Tìm theo danh mục, ghi chú, ngày...") },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = primaryBlue) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = ""; viewModel.setSearchQuery("") }) {
                            Icon(Icons.Filled.Clear, null)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = primaryBlue,
                    unfocusedBorderColor = Color.LightGray
                )
            )

            if (filteredTransactions.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (transactions.isEmpty()) "Chưa có giao dịch nào.\nNhấn + để thêm mới."
                        else "Không tìm thấy giao dịch phù hợp.",
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredTransactions, key = { it.transactionId }) { tx ->
                        val catName = catMap[tx.categoryId]?.name ?: if (tx.type == "INCOME") "Thu nhập" else "Chi tiêu"
                        TransactionItem(tx = tx, categoryName = catName)
                    }
                }
            }
        }
    }

    if (showDialog) {
        TransactionDialog(
            userId = userId,
            categories = categories,
            wallets = wallets,
            transaction = editingTx,
            onDismiss = { showDialog = false },
            onConfirm = { tx ->
                if (editingTx == null) viewModel.addTransaction(tx)
                else viewModel.updateTransaction(tx)
                showDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDialog(
    userId: Int,
    categories: List<Category>,
    wallets: List<Wallet>,
    transaction: Transaction?,
    onDismiss: () -> Unit,
    onConfirm: (Transaction) -> Unit
) {
    val isEdit = transaction != null
    var type           by remember { mutableStateOf(transaction?.type ?: "EXPENSE") }
    var amount         by remember { mutableStateOf(transaction?.amount?.toString() ?: "") }
    var note           by remember { mutableStateOf(transaction?.note ?: "") }
    var date           by remember { mutableStateOf(transaction?.transactionDate ?: LocalDate.now().toString()) }
    var selectedCat    by remember { mutableStateOf(transaction?.categoryId) }
    var selectedWallet by remember { mutableStateOf<Int?>(transaction?.walletId) }

    var catExpanded    by remember { mutableStateOf(false) }
    var walletExpanded by remember { mutableStateOf(false) }
    var error          by remember { mutableStateOf<String?>(null) }

    val filteredCats = categories.filter { it.type == type }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Sửa giao dịch" else "Thêm giao dịch") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Loại: THU / CHI
                Row {
                    FilterChip(
                        selected = type == "EXPENSE",
                        onClick = { type = "EXPENSE"; selectedCat = null },
                        label = { Text("Chi tiêu") },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FilterChip(
                        selected = type == "INCOME",
                        onClick = { type = "INCOME"; selectedCat = null },
                        label = { Text("Thu nhập") },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Số tiền
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it; error = null },
                    label = { Text("Số tiền (đ)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(8.dp)
                )

                // Chọn Ví / Tài khoản
                ExposedDropdownMenuBox(
                    expanded = walletExpanded,
                    onExpandedChange = { walletExpanded = it }
                ) {
                    OutlinedTextField(
                        value = wallets.find { it.walletId == selectedWallet }?.name ?: "Chọn ví / tài khoản",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Ví / Tài khoản ngân hàng") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = walletExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        shape = RoundedCornerShape(8.dp)
                    )
                    ExposedDropdownMenu(expanded = walletExpanded, onDismissRequest = { walletExpanded = false }) {
                        wallets.forEach { wallet ->
                            DropdownMenuItem(
                                text = { Text("${wallet.name} (${wallet.type})") },
                                onClick = { selectedWallet = wallet.walletId; walletExpanded = false }
                            )
                        }
                    }
                }

                // Danh mục
                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = it }
                ) {
                    OutlinedTextField(
                        value = filteredCats.find { it.categoryId == selectedCat }?.name ?: "Chọn danh mục",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Danh mục") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        shape = RoundedCornerShape(8.dp)
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        filteredCats.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = { selectedCat = cat.categoryId; catExpanded = false }
                            )
                        }
                    }
                }

                // Ghi chú
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Ghi chú (tuỳ chọn)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                // Ngày
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Ngày (yyyy-MM-dd)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )

                if (error != null) {
                    Text(error!!, color = Color(0xFFE53935), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amount.toDoubleOrNull()
                when {
                    amt == null || amt <= 0 -> error = "Số tiền không hợp lệ"
                    selectedWallet == null  -> error = "Vui lòng chọn ví / tài khoản"
                    selectedCat == null     -> error = "Vui lòng chọn danh mục"
                    date.isBlank()          -> error = "Vui lòng nhập ngày"
                    else -> onConfirm(
                        Transaction(
                            transactionId   = transaction?.transactionId ?: 0,
                            userId          = userId,
                            categoryId      = selectedCat!!,
                            walletId        = selectedWallet!!,
                            type            = type,
                            amount          = amt,
                            transactionDate = date,
                            note            = note.ifBlank { null }
                        )
                    )
                }
            }) { Text("Lưu") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Huỷ") }
        }
    )
}
