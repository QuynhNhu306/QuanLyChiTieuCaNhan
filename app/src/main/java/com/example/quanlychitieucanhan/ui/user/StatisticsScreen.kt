package com.example.quanlychitieucanhan.ui.user

import android.app.DatePickerDialog
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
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
import com.example.quanlychitieucanhan.ui.common.formatCurrency
import com.example.quanlychitieucanhan.viewmodel.StatsPeriod
import com.example.quanlychitieucanhan.viewmodel.StatisticsViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(userId: Int, viewModel: StatisticsViewModel, onBack: () -> Unit) {
    val primaryBlue = Color(0xFF4A90E2)
    val context = LocalContext.current

    val db = remember { AppDatabase.getInstance(context) }
    val catRepo = remember { CategoryRepository(db.categoryDao()) }
    val categories by catRepo.getCategoriesForUser(userId).collectAsState(initial = emptyList())

    val period      by viewModel.period.collectAsState()
    val income      by viewModel.totalIncome.collectAsState()
    val expense     by viewModel.totalExpense.collectAsState()
    val byCategory  by viewModel.expenseByCategory.collectAsState()

    val selectedDay   by viewModel.selectedDay.collectAsState()
    val weekStart     by viewModel.weekStart.collectAsState()
    val weekEnd       by viewModel.weekEnd.collectAsState()
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    val selectedYear  by viewModel.selectedYear.collectAsState()

    val chartColors = listOf(
        Color(0xFF4A90E2), Color(0xFFE74C3C), Color(0xFF2ECC71),
        Color(0xFFF39C12), Color(0xFF9B59B6), Color(0xFF1ABC9C),
        Color(0xFFE67E22), Color(0xFF3498DB)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Thống kê", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, null) }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = primaryBlue,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 24.dp, top = 12.dp)
        ) {

            // ── 1. Tab Ngày / Tuần / Tháng ───────────────────
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatsPeriod.entries.forEach { p ->
                        val label = when (p) {
                            StatsPeriod.DAY   -> "Ngày"
                            StatsPeriod.WEEK  -> "Tuần"
                            StatsPeriod.MONTH -> "Tháng"
                        }
                        FilterChip(
                            selected = period == p,
                            onClick  = { viewModel.setPeriod(p) },
                            label    = { Text(label, fontSize = 13.sp) },
                            modifier = Modifier.weight(1f),
                            colors   = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primaryBlue,
                                selectedLabelColor     = Color.White
                            )
                        )
                    }
                }
            }

            // ── 2. Picker tương ứng với chế độ ───────────────
            item {
                when (period) {
                    StatsPeriod.DAY -> {
                        val parsed = LocalDate.parse(selectedDay)
                        DayPickerButton(
                            date     = parsed,
                            onPicked = { viewModel.setDay(it) },
                            color    = primaryBlue
                        )
                    }

                    StatsPeriod.WEEK -> {
                        WeekDropdown(
                            currentStart = weekStart,
                            onSelected   = { viewModel.setWeekStart(it) },
                            color        = primaryBlue
                        )
                    }

                    StatsPeriod.MONTH -> {
                        MonthYearPicker(
                            month      = selectedMonth,
                            year       = selectedYear.toInt(),
                            onSelected = { m, y -> viewModel.setMonthYear(m, y.toString()) },
                            color      = primaryBlue
                        )
                    }
                }
            }

            // ── 3. Nhãn khoảng thời gian đang xem ────────────
            item {
                val rangeLabel = when (period) {
                    StatsPeriod.DAY   -> {
                        val d = LocalDate.parse(selectedDay)
                        val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")
                        when (d) {
                            LocalDate.now()            -> "Hôm nay — ${d.format(fmt)}"
                            LocalDate.now().minusDays(1) -> "Hôm qua — ${d.format(fmt)}"
                            else -> d.format(DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", Locale("vi")))
                        }
                    }
                    StatsPeriod.WEEK  -> {
                        val fmt = DateTimeFormatter.ofPattern("dd/MM")
                        "${weekStart.format(fmt)} – ${weekEnd.format(fmt)}/${weekEnd.year}"
                    }
                    StatsPeriod.MONTH -> "Tháng $selectedMonth/$selectedYear"
                }
                Text(
                    text = rangeLabel,
                    fontSize = 13.sp,
                    color = Color.Gray,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // ── 4. Thẻ tổng hợp Thu / Chi / Số dư ───────────
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryCard("Thu nhập", income,  Color(0xFF2E7D32), Modifier.weight(1f))
                    SummaryCard("Chi tiêu", expense, Color(0xFFC62828), Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                SummaryCard("Số dư", income - expense, primaryBlue, Modifier.fillMaxWidth())
            }

            // ── 5. Biểu đồ hình tròn phân bổ chi tiêu ─────────
            if (byCategory.isNotEmpty()) {
                item {
                    Text("Biểu đồ phân bổ", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                item {
                    ExpensePieChart(byCategory, categories, chartColors)
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Text("Chi tiết theo danh mục", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                val total = byCategory.values.sum()
                items(byCategory.entries.toList().sortedByDescending { it.value }) { (catId, amt) ->
                    val catName = categories.find { it.categoryId == catId }?.name ?: "Danh mục #$catId"
                    val color   = chartColors[(catId - 1) % chartColors.size]
                    val percent = if (total > 0) (amt / total * 100).toInt() else 0
                    CategoryBar(catName, amt, percent, color)
                }
            } else {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Không có dữ liệu chi tiêu.", color = Color.Gray, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
// Biểu đồ hình tròn (Pie Chart)
// ─────────────────────────────────────────────────────────────
@Composable
private fun ExpensePieChart(
    byCategory: Map<Int, Double>,
    categories: List<Category>,
    chartColors: List<Color>
) {
    val total = byCategory.values.sum()
    if (total <= 0.0) return

    val sortedEntries = byCategory.entries.toList().sortedByDescending { it.value }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Vẽ biểu đồ tròn
            Box(
                modifier = Modifier.size(180.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    var startAngle = -90f
                    sortedEntries.forEachIndexed { index, (_, amount) ->
                        val sweepAngle = ((amount / total) * 360f).toFloat()
                        val color = chartColors[index % chartColors.size]
                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = sweepAngle,
                            useCenter = true,
                            size = size
                        )
                        startAngle += sweepAngle
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Chú thích (Legend)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                sortedEntries.forEachIndexed { index, (catId, amount) ->
                    val catName = categories.find { it.categoryId == catId }?.name ?: "Danh mục #$catId"
                    val color = chartColors[index % chartColors.size]
                    val percent = if (total > 0) (amount / total * 100).toInt() else 0

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(12.dp).background(color, CircleShape))
                        Spacer(Modifier.width(8.dp))
                        Text(catName, modifier = Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text("$percent% (${formatCurrency(amount)})", fontSize = 13.sp, color = Color.Gray)
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
// Picker: NGÀY — mở DatePickerDialog của Android
// ─────────────────────────────────────────────────────────────
@Composable
private fun DayPickerButton(date: LocalDate, onPicked: (LocalDate) -> Unit, color: Color) {
    val context = LocalContext.current
    val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    OutlinedButton(
        onClick = {
            DatePickerDialog(
                context,
                { _, year, month, day ->
                    onPicked(LocalDate.of(year, month + 1, day))
                },
                date.year, date.monthValue - 1, date.dayOfMonth
            ).apply {
                datePicker.maxDate = System.currentTimeMillis()
            }.show()
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color)
    ) {
        Icon(Icons.Filled.CalendarMonth, null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Chọn ngày: ${date.format(fmt)}", fontWeight = FontWeight.Medium)
    }
}

// ─────────────────────────────────────────────────────────────
// Picker: TUẦN — dropdown danh sách các tuần trong năm
// ─────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeekDropdown(currentStart: LocalDate, onSelected: (LocalDate) -> Unit, color: Color) {
    var expanded by remember { mutableStateOf(false) }

    val wf    = WeekFields.of(Locale.getDefault())
    val today = LocalDate.now()
    val yearStart = LocalDate.of(today.year, 1, 1)
        .with(wf.dayOfWeek(), 1)

    val weeks = buildList {
        var w = yearStart
        while (!w.isAfter(today)) {
            add(w)
            w = w.plusWeeks(1)
        }
    }.reversed()

    val fmt = DateTimeFormatter.ofPattern("dd/MM")
    val currentLabel = "${currentStart.format(fmt)} – ${currentStart.plusDays(6).format(fmt)}"

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = "Tuần: $currentLabel",
            onValueChange = {},
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor   = color,
                unfocusedBorderColor = Color.LightGray
            )
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            weeks.forEach { weekMon ->
                val end   = weekMon.plusDays(6)
                val label = "${weekMon.format(fmt)} – ${end.format(fmt)}/${end.year}"
                val isCurrentWeek = weekMon == today.with(wf.dayOfWeek(), 1)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (isCurrentWeek) "$label  (tuần này)" else label,
                            fontWeight = if (weekMon == currentStart) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = { onSelected(weekMon); expanded = false }
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
// Picker: THÁNG/NĂM — dropdown tháng + dropdown năm
// ─────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonthYearPicker(
    month: Int,
    year: Int,
    onSelected: (month: Int, year: Int) -> Unit,
    color: Color
) {
    val now = LocalDate.now()
    var monthExpanded by remember { mutableStateOf(false) }
    var yearExpanded  by remember { mutableStateOf(false) }

    val months = (1..12).map { it }
    val years  = ((now.year - 4)..now.year).toList().reversed()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ExposedDropdownMenuBox(
            expanded = monthExpanded,
            onExpandedChange = { monthExpanded = it },
            modifier = Modifier.weight(1f)
        ) {
            OutlinedTextField(
                value = "Tháng $month",
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthExpanded) },
                modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = color,
                    unfocusedBorderColor = Color.LightGray
                )
            )
            ExposedDropdownMenu(expanded = monthExpanded, onDismissRequest = { monthExpanded = false }) {
                months.forEach { m ->
                    val isFuture = year == now.year && m > now.monthValue
                    if (!isFuture) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Tháng $m",
                                    fontWeight = if (m == month) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = { onSelected(m, year); monthExpanded = false }
                        )
                    }
                }
            }
        }

        ExposedDropdownMenuBox(
            expanded = yearExpanded,
            onExpandedChange = { yearExpanded = it },
            modifier = Modifier.weight(1f)
        ) {
            OutlinedTextField(
                value = "$year",
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = yearExpanded) },
                modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = color,
                    unfocusedBorderColor = Color.LightGray
                )
            )
            ExposedDropdownMenu(expanded = yearExpanded, onDismissRequest = { yearExpanded = false }) {
                years.forEach { y ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                "$y",
                                fontWeight = if (y == year) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            val newMonth = if (y == now.year && month > now.monthValue) now.monthValue else month
                            onSelected(newMonth, y)
                            yearExpanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(title: String, amount: Double, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, fontSize = 12.sp, color = Color.Gray)
            Spacer(Modifier.height(4.dp))
            Text(formatCurrency(amount), fontWeight = FontWeight.Bold, color = color, fontSize = 15.sp)
        }
    }
}

@Composable
private fun CategoryBar(name: String, amount: Double, percent: Int, color: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(10.dp).background(color, CircleShape))
                Spacer(Modifier.width(8.dp))
                Text(name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Text("$percent%", color = Color.Gray, fontSize = 13.sp)
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { percent / 100f },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = color,
                trackColor = color.copy(alpha = 0.15f)
            )
            Spacer(Modifier.height(4.dp))
            Text(formatCurrency(amount), fontSize = 13.sp, color = Color(0xFFC62828))
        }
    }
}
