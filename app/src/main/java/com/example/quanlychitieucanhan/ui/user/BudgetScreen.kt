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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quanlychitieucanhan.data.database.AppDatabase
import com.example.quanlychitieucanhan.data.entity.Budget
import com.example.quanlychitieucanhan.data.entity.Category
import com.example.quanlychitieucanhan.data.repository.CategoryRepository
import com.example.quanlychitieucanhan.ui.common.formatCurrency
import com.example.quanlychitieucanhan.viewmodel.BudgetViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun BudgetScreen(userId: Int, viewModel: BudgetViewModel, onBack: () -> Unit) {
    val primaryBlue = Color(0xFF4A90E2)
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val catRepo = remember { CategoryRepository(db.categoryDao()) }
    val scope = rememberCoroutineScope()

    val budgets    by viewModel.budgets.collectAsState()
    val categories by catRepo.getCategoriesByType(userId, "EXPENSE").collectAsState(initial = emptyList())

    var showDialog   by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<Budget?>(null) }

    val now = LocalDate.now()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ngân sách tháng ${now.monthValue}/${now.year}", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = primaryBlue,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { editingBudget = null; showDialog = true }, containerColor = primaryBlue) {
                Icon(Icons.Filled.Add, contentDescription = "Thêm ngân sách", tint = Color.White)
            }
        }
    ) { padding ->
        if (budgets.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Chưa có ngân sách nào.\nNhấn + để đặt hạn mức.", color = Color.Gray, fontSize = 14.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(budgets, key = { it.budgetId }) { budget ->
                    val catName = categories.find { it.categoryId == budget.categoryId }?.name ?: "Tổng chi"
                    BudgetItem(
                        budget = budget,
                        categoryName = catName,
                        onEdit = { editingBudget = budget; showDialog = true },
                        onDelete = { viewModel.deleteBudget(budget) }
                    )
                }
            }
        }
    }

    if (showDialog) {
        BudgetDialog(
            userId = userId,
            budget = editingBudget,
            categories = categories,
            onDismiss = { showDialog = false },
            onConfirm = { b ->
                if (editingBudget == null) viewModel.addBudget(b)
                else viewModel.updateBudget(b)
                showDialog = false
            }
        )
    }
}

@Composable
private fun BudgetItem(
    budget: Budget,
    categoryName: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(categoryName, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Edit, null, tint = Color(0xFF4A90E2), modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Delete, null, tint = Color(0xFFE53935), modifier = Modifier.size(16.dp))
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text("Hạn mức: ${formatCurrency(budget.limitAmount)}", fontSize = 14.sp, color = Color.DarkGray)
            Text("Tháng ${budget.month}/${budget.year}", fontSize = 12.sp, color = Color.Gray)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BudgetDialog(
    userId: Int,
    budget: Budget?,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onConfirm: (Budget) -> Unit
) {
    val now = LocalDate.now()
    var limit       by remember { mutableStateOf(budget?.limitAmount?.toString() ?: "") }
    var selectedCat by remember { mutableStateOf(budget?.categoryId) }
    var catExpanded by remember { mutableStateOf(false) }
    var error       by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (budget == null) "Đặt ngân sách" else "Sửa ngân sách") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
                    OutlinedTextField(
                        value = categories.find { it.categoryId == selectedCat }?.name ?: "Chọn danh mục",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Danh mục chi tiêu") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        shape = RoundedCornerShape(8.dp)
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = { selectedCat = cat.categoryId; catExpanded = false }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = limit,
                    onValueChange = { limit = it; error = null },
                    label = { Text("Hạn mức (đ)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(8.dp)
                )

                if (error != null) Text(error!!, color = Color(0xFFE53935), fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = limit.toDoubleOrNull()
                when {
                    selectedCat == null     -> error = "Vui lòng chọn danh mục"
                    amt == null || amt <= 0 -> error = "Hạn mức không hợp lệ"
                    else -> onConfirm(
                        Budget(
                            budgetId = budget?.budgetId ?: 0,
                            userId = userId,
                            categoryId = selectedCat,
                            limitAmount = amt,
                            month = budget?.month ?: now.monthValue,
                            year  = budget?.year  ?: now.year
                        )
                    )
                }
            }) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Huỷ") } }
    )
}
