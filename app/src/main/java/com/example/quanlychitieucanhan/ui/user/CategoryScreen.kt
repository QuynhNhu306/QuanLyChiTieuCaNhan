package com.example.quanlychitieucanhan.ui.user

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
import com.example.quanlychitieucanhan.data.entity.Category
import com.example.quanlychitieucanhan.data.repository.CategoryRepository
import kotlinx.coroutines.launch

@Composable
fun CategoryScreen(userId: Int, onBack: () -> Unit) {
    val primaryBlue = Color(0xFF4A90E2)
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val repo = remember { CategoryRepository(db.categoryDao()) }
    val scope = rememberCoroutineScope()

    val categories by repo.getCategoriesForUser(userId).collectAsState(initial = emptyList())

    var showDialog    by remember { mutableStateOf(false) }
    var editingCat    by remember { mutableStateOf<Category?>(null) }
    var deleteTarget  by remember { mutableStateOf<Category?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Danh mục", fontWeight = FontWeight.Bold) },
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
                onClick = { editingCat = null; showDialog = true },
                containerColor = primaryBlue
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Thêm danh mục", tint = Color.White)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val income  = categories.filter { it.type == "INCOME" }
            val expense = categories.filter { it.type == "EXPENSE" }

            if (income.isNotEmpty()) {
                item { SectionHeader("Thu nhập", Color(0xFF2E7D32)) }
                items(income, key = { it.categoryId }) { cat ->
                    CategoryItem(
                        cat = cat,
                        canEdit = cat.userId != null,
                        onEdit = { editingCat = cat; showDialog = true },
                        onDelete = { deleteTarget = cat }
                    )
                }
            }
            if (expense.isNotEmpty()) {
                item { SectionHeader("Chi tiêu", Color(0xFFC62828)) }
                items(expense, key = { it.categoryId }) { cat ->
                    CategoryItem(
                        cat = cat,
                        canEdit = cat.userId != null,
                        onEdit = { editingCat = cat; showDialog = true },
                        onDelete = { deleteTarget = cat }
                    )
                }
            }
        }
    }

    if (showDialog) {
        CategoryDialog(
            userId = userId,
            category = editingCat,
            onDismiss = { showDialog = false },
            onConfirm = { cat ->
                scope.launch {
                    if (editingCat == null) repo.insert(cat) else repo.update(cat)
                }
                showDialog = false
            }
        )
    }

    deleteTarget?.let { cat ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Xoá danh mục") },
            text = { Text("Bạn có chắc muốn xoá \"${cat.name}\"?") },
            confirmButton = {
                Button(
                    onClick = { scope.launch { repo.delete(cat) }; deleteTarget = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935))
                ) { Text("Xoá") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Huỷ") } }
        )
    }
}

@Composable
private fun SectionHeader(title: String, color: Color) {
    Text(
        text = title,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = color,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
private fun CategoryItem(
    cat: Category,
    canEdit: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (cat.type == "INCOME") Icons.Filled.TrendingUp else Icons.Filled.TrendingDown,
                contentDescription = null,
                tint = if (cat.type == "INCOME") Color(0xFF2E7D32) else Color(0xFFC62828)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(cat.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
            if (cat.userId == null) {
                Text("Mặc định", color = Color.Gray, fontSize = 11.sp)
            }
            if (canEdit) {
                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.Edit, null, tint = Color(0xFF4A90E2), modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.Delete, null, tint = Color(0xFFE53935), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun CategoryDialog(
    userId: Int,
    category: Category?,
    onDismiss: () -> Unit,
    onConfirm: (Category) -> Unit
) {
    var name     by remember { mutableStateOf(category?.name ?: "") }
    var type     by remember { mutableStateOf(category?.type ?: "EXPENSE") }
    var error    by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (category == null) "Thêm danh mục" else "Sửa danh mục") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row {
                    FilterChip(
                        selected = type == "EXPENSE",
                        onClick = { type = "EXPENSE" },
                        label = { Text("Chi tiêu") },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FilterChip(
                        selected = type == "INCOME",
                        onClick = { type = "INCOME" },
                        label = { Text("Thu nhập") },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Tên danh mục") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )
                if (error != null) Text(error!!, color = Color(0xFFE53935), fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isBlank()) { error = "Vui lòng nhập tên danh mục"; return@Button }
                onConfirm(
                    Category(
                        categoryId = category?.categoryId ?: 0,
                        name = name.trim(),
                        type = type,
                        userId = userId
                    )
                )
            }) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Huỷ") } }
    )
}
