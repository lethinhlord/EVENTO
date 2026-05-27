package com.eventconcierge.app.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.eventconcierge.app.data.*
import com.eventconcierge.app.ui.components.*
import com.eventconcierge.app.ui.localization.LocalAppLocale
import com.eventconcierge.app.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BudgetManagementScreen(
    state: AppState,
    event: Event,
    onBack: () -> Unit,
    onAddExpense: (BudgetItem) -> Unit,
    onDeleteExpense: (String) -> Unit,
) {
    // Module Ngân sách: tổng hợp kế hoạch, chi tiêu thực tế và cảnh báo vượt ngân sách của sự kiện.
    val ui = LocalAppLocale.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var showAddScreen by remember { mutableStateOf(false) }
    var showExpenseSuccess by remember { mutableStateOf(false) }

    val totalSpent = remember(event.budgetItems) { event.budgetItems.sumOf { it.amount } }
    val budgetGoal = event.budgetGoal.takeIf { it > 0 } ?: 21000.0 // Default or real goal
    val remaining = budgetGoal - totalSpent
    val isWithinBudget = remaining >= 0

    val filteredExpenses = remember(searchQuery, selectedCategory, event.budgetItems) {
        event.budgetItems.filter { item ->
            val matchesSearch = searchQuery.isBlank() || 
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.note.contains(searchQuery, ignoreCase = true)
            
            val matchesCategory = selectedCategory == "All" || item.category == selectedCategory
            
            matchesSearch && matchesCategory
        }.sortedByDescending { it.date }
    }

    if (showAddScreen) {
        AddExpenseScreen(
            remainingBalance = remaining,
            onBack = { showAddScreen = false },
            onConfirm = { newItem ->
                onAddExpense(newItem)
                showAddScreen = false
                showExpenseSuccess = true
            }
        )
    } else if (event.budgetItems.isEmpty()) {
        BudgetEmptyState(
            onBack = onBack,
            onAddExpense = { showAddScreen = true }
        )
    } else {
    FixedScreenFrame(
        title = ui.t("Budget Management", "Quản lý chi tiêu"),
        onBack = onBack,
        actions = {
            IconButton(onClick = { showAddScreen = true }) {
                Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = RosePrimary)
            }
        }
    ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize(),
                contentPadding = PaddingValues(bottom = 100.dp)
            ) {
                // Budget Header Card
                item {
                    BudgetSummaryHeader(
                        totalSpent = totalSpent,
                        budgetGoal = budgetGoal,
                        remaining = remaining,
                        isWithinBudget = isWithinBudget
                    )
                }

                // Filter & Search
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)) {
                        BudgetSearchBar(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = ui.t("Search expenses...", "Tìm kiếm chi tiêu...")
                        )
                        
                        Spacer(modifier = Modifier.height(20.dp))
                        
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val categories = listOf("All", "Catering", "Venue", "Decor", "Logistics", "Other")
                            categories.forEach { cat ->
                                val isSelected = selectedCategory == cat
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(if (cat == "All") ui.t("All Expenses", "Tất cả") else cat) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RosePrimary,
                                        selectedLabelColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(99.dp),
                                    border = null
                                )
                            }
                        }
                    }
                }

                // Recent Expenses List
                item {
                    Text(
                        text = ui.t("Recent Expenses", "Chi tiêu gần đây"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                }

                if (filteredExpenses.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                            Text(ui.t("No record match your search.", "Không tìm thấy chi tiêu nào."), color = Color.Gray)
                        }
                    }
                } else {
                    items(filteredExpenses, key = { it.id }) { expense ->
                        ExpenseItemCard(
                            expense = expense,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }

    if (showExpenseSuccess) {
        AlertDialog(
            onDismissRequest = { showExpenseSuccess = false },
            title = { Text(ui.t("Expense added", "Đã thêm khoản chi")) },
            text = {
                Text(
                    ui.t(
                        "Your expense was saved successfully. You can review the budget list or add another expense.",
                        "Khoản chi đã được lưu thành công. Bạn có thể xem lại danh sách ngân sách hoặc thêm khoản chi khác.",
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = { showExpenseSuccess = false }) {
                    Text(ui.t("Back to budget", "Quay lại ngân sách"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showExpenseSuccess = false
                        showAddScreen = true
                    }
                ) {
                    Text(ui.t("Add more", "Thêm tiếp"))
                }
            },
        )
    }
}

@Composable
fun AddExpenseScreen(
    remainingBalance: Double,
    onBack: () -> Unit,
    onConfirm: (BudgetItem) -> Unit,
) {
    // Tính năng Thêm chi phí: kiểm tra số tiền nhập vào trước khi ghi khoản chi vào ngân sách sự kiện.
    val ui = LocalAppLocale.current
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Venue") }
    var note by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))) }
    var status by remember { mutableStateOf(BudgetStatus.Paid) }
    val today = LocalDate.now()
    val dateDialog = remember {
        DatePickerDialog(context, { _, y, m, d ->
            date = LocalDate.of(y, m + 1, d).format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
        }, today.year, today.monthValue - 1, today.dayOfMonth)
    }
    
    var showLimitDialog by remember { mutableStateOf(false) }
    val parsedAmount = remember(amountStr, ui.currencyUnit) { ui.parseMoneyInput(amountStr) ?: 0.0 }

    if (showLimitDialog) {
        BudgetLimitDialog(
            amount = parsedAmount,
            remaining = remainingBalance,
            onCancel = { showLimitDialog = false },
            onConfirm = {
                onConfirm(
                    BudgetItem(
                        id = UUID.randomUUID().toString(),
                        title = title,
                        category = category,
                        amount = parsedAmount,
                        date = date,
                        status = status,
                        note = note
                    )
                )
                showLimitDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            EventoTopBar(
                title = ui.t("Add Expense", "Thêm chi tiêu"),
                onBack = onBack
            )
        },
        containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Planning Item Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(32.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFEF2F2), Color.White)))
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = ui.t("New Planning Item", "Khoản chi tiêu mới"),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Black,
                        color = Color.Black,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = ui.t("Keep your celebration's budget in perfect harmony.", "Giữ cho ngân sách sự kiện luôn trong tầm kiểm soát."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Form Fields
            BudgetFormField(label = ui.t("Expense Title", "Tên chi tiêu"), value = title, onValueChange = { title = it }, placeholder = "e.g. Skyline Ballroom Venue")
            
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(ui.t("Category", "Phân loại"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                CategoryDropdown(selected = category, onSelect = { category = it })
            }

            BudgetFormField(label = ui.t("Internal Note", "Ghi chú nội bộ"), value = note, onValueChange = { note = it }, placeholder = "Additional details or contract terms...", isTextArea = true)

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(ui.t("Total Budget", "Tổng chi phí"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    BudgetPriceField(value = amountStr, onValueChange = { amountStr = it })
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(ui.t("Remaining Balance", "Số dư còn lại"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF3F4F6)
                    ) {
                        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 16.dp)) {
                            Text(ui.formatMoneyUsd(remainingBalance), style = MaterialTheme.typography.bodyLarge, color = Color.Gray)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(ui.t("Payment Date", "Ngày thanh toán"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Surface(
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF3F4F6),
                    onClick = { dateDialog.show() }
                ) {
                    Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(date, style = MaterialTheme.typography.bodyLarge)
                        Icon(Icons.Rounded.CalendarToday, null, tint = RosePrimary)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(ui.t("Status", "Trạng thái"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatusButton(label = ui.t("Paid", "Đã trả"), selected = status == BudgetStatus.Paid, onClick = { status = BudgetStatus.Paid })
                    StatusButton(label = ui.t("Pending", "Chờ xử lý"), selected = status == BudgetStatus.Pending, onClick = { status = BudgetStatus.Pending })
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            
            EventoGradientButton(
                text = ui.t("+ Add Expense", "+ Thêm chi tiêu"),
                onClick = {
                    val amount = parsedAmount
                    if (amount > remainingBalance) {
                        showLimitDialog = true
                    } else {
                        onConfirm(
                            BudgetItem(
                                id = UUID.randomUUID().toString(),
                                title = title,
                                category = category,
                                amount = amount,
                                date = date,
                                status = status,
                                note = note
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp)
            )
        }
    }
}

@Composable
private fun BudgetSummaryHeader(
    totalSpent: Double,
    budgetGoal: Double,
    remaining: Double,
    isWithinBudget: Boolean
) {
    val ui = LocalAppLocale.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        shape = RoundedCornerShape(40.dp),
        colors = CardDefaults.cardColors(containerColor = if (isWithinBudget) Color.Black else RosePrimary)
    ) {
        Column(modifier = Modifier.padding(32.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = ui.t("TOTAL BALANCE", "TỔNG SỐ DƯ"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Text(
                            text = if (isWithinBudget) ui.t("WITHIN BUDGET", "TRONG NGÂN SÁCH") else ui.t("OVER BUDGET", "VƯỢT NGÂN SÁCH"),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }
                }
                Icon(Icons.Rounded.AccountBalanceWallet, null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = ui.formatMoneyUsd(remaining),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Black,
                color = Color.White
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(ui.t("Spent", "Đã chi"), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                    Text(ui.formatMoneyUsd(totalSpent), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(ui.t("Budget Goal", "Mục tiêu"), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                    Text(ui.formatMoneyUsd(budgetGoal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun ExpenseItemCard(expense: BudgetItem, modifier: Modifier = Modifier) {
    val ui = LocalAppLocale.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFF9F9F9)),
                contentAlignment = Alignment.Center
            ) {
                val icon = when (expense.category) {
                    "Venue" -> Icons.Rounded.Place
                    "Catering" -> Icons.Rounded.Restaurant
                    "Decor" -> Icons.Rounded.AutoAwesome
                    else -> Icons.Rounded.Wallet
                }
                Icon(icon, null, tint = RosePrimary.copy(alpha = 0.8f), modifier = Modifier.size(22.dp))
            }
            
            Column(modifier = Modifier.weight(1f)) {
                Text(expense.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("${expense.date} • ${expense.category}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(ui.formatMoneyUsd(expense.amount), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
                val palette = expense.status.palette()
                Surface(
                    color = palette.container,
                    shape = RoundedCornerShape(99.dp)
                ) {
                    Text(
                        text = if (expense.status == BudgetStatus.Paid) ui.t("PAID", "ĐÃ TRẢ") else ui.t("PENDING", "ĐANG CHỜ"),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = palette.content
                    )
                }
            }
        }
    }
}

@Composable
fun BudgetLimitDialog(
    amount: Double,
    remaining: Double,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    // Tính năng Cảnh báo vượt ngân sách: chặn mềm để người dùng xác nhận khi khoản chi vượt kế hoạch.
    val ui = LocalAppLocale.current
    val formattedAmount = ui.formatMoneyUsd(amount)
    val formattedRemaining = ui.formatMoneyUsd(remaining)
    val formattedOverage = ui.formatMoneyUsd(amount - remaining)
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.padding(24.dp).fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Box(
                    modifier = Modifier.size(64.dp).clip(CircleShape).background(Color(0xFFFEF2F2)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Warning, null, tint = Color.Red, modifier = Modifier.size(32.dp))
                }
                
                Text(ui.t("Budget Limit Exceeded", "Vượt quá ngân sách"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                
                Text(
                    text = ui.t(
                        "This expense of $formattedAmount will put you $formattedOverage over your planned budget of $formattedRemaining. Do you wish to proceed with this expenditure?",
                        "Khoản chi $formattedAmount này sẽ khiến bạn vượt mức ngân sách $formattedRemaining khoảng $formattedOverage. Bạn có muốn tiếp tục?"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
                
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFAA2E3F)),
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text(ui.t("Confirm Expense", "Xác nhận chi tiêu"), fontWeight = FontWeight.Bold)
                    }
                    
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(99.dp),
                        border = BorderStroke(1.dp, Color.LightGray)
                    ) {
                        Text(ui.t("Cancel", "Hủy bỏ"), color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun BudgetEmptyState(onBack: () -> Unit, onAddExpense: () -> Unit) {
    val ui = LocalAppLocale.current
    Scaffold(
        topBar = {
            EventoTopBar(
                title = ui.t("Budget Management", "Quản lý chi tiêu"),
                onBack = onBack
            )
        },
        containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(160.dp).clip(RoundedCornerShape(40.dp)).background(Color(0xFFFEF2F2)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.AccountBalanceWallet, null, tint = RosePrimary, modifier = Modifier.size(64.dp))
            }
            
            Spacer(modifier = Modifier.height(40.dp))
            
            Text(
                ui.t("Every penny tells a story.", "Mọi chi tiêu đều có ý nghĩa."),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                ui.t("You have no expenses to track yet. Let's start building your event budget.", "Bạn chưa có khoản chi nào. Hãy bắt đầu xây dựng ngân sách sự kiện của bạn."),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(40.dp))
            
            Button(
                onClick = onAddExpense,
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(99.dp)
            ) {
                Icon(Icons.Rounded.Add, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(ui.t("Add Expense", "Thêm chi tiêu"), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BudgetTopBar(title: String, onBack: () -> Unit) {
    CenterAlignedTopAppBar(
        title = { Text(title, fontWeight = FontWeight.Bold, color = RosePrimary) },
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = RosePrimary) } },
        actions = { IconButton(onClick = {}) { Icon(Icons.Rounded.MoreVert, null, tint = RosePrimary) } },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
    )
}

@Composable
private fun BudgetSearchBar(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, color = Color.Gray) },
        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color.Gray) },
        shape = RoundedCornerShape(20.dp),
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedContainerColor = Color(0xFFF1F1F1),
            unfocusedContainerColor = Color(0xFFF1F1F1)
        ),
        singleLine = true
    )
}

@Composable
private fun BudgetFormField(label: String, value: String, onValueChange: (String) -> Unit, placeholder: String, isTextArea: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().let { if(isTextArea) it.height(120.dp) else it },
            placeholder = { Text(placeholder, color = Color.Gray) },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RosePrimary,
                unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f)
            )
        )
    }
}

@Composable
private fun BudgetPriceField(value: String, onValueChange: (String) -> Unit) {
    val ui = LocalAppLocale.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        prefix = { Text(ui.moneyInputPrefix(), fontWeight = FontWeight.Bold, color = RosePrimary) },
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = RosePrimary,
            unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f)
        )
    )
}

@Composable
private fun CategoryDropdown(selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Surface(
            modifier = Modifier.fillMaxWidth().height(56.dp).clickable { expanded = true },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))
        ) {
            Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(selected, style = MaterialTheme.typography.bodyLarge)
                Icon(Icons.Rounded.KeyboardArrowDown, null, tint = RosePrimary)
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf("Catering", "Venue", "Decor", "Logistics", "Entertainment", "Other").forEach { cat ->
                DropdownMenuItem(text = { Text(cat) }, onClick = { onSelect(cat); expanded = false })
            }
        }
    }
}

@Composable
private fun StatusButton(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.height(48.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) RosePrimary.copy(alpha = 0.1f) else Color(0xFFF3F4F6),
        border = if (selected) BorderStroke(1.dp, RosePrimary) else null
    ) {
        Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null, tint = if (selected) RosePrimary else Color.Gray, modifier = Modifier.size(20.dp))
            Text(label, fontWeight = FontWeight.Bold, color = if (selected) RosePrimary else Color.Gray)
        }
    }
}
