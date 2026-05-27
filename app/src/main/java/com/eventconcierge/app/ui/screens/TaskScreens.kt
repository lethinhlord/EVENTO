package com.eventconcierge.app.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eventconcierge.app.data.*
import com.eventconcierge.app.ui.components.*
import com.eventconcierge.app.ui.localization.LocalAppLocale
import com.eventconcierge.app.ui.theme.RosePrimary
import com.eventconcierge.app.ui.theme.TextPrimary
import com.eventconcierge.app.ui.theme.TextSecondary
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.*
import kotlinx.coroutines.delay

private val TASK_CATEGORY_OPTIONS = listOf(
    "Catering",
    "Logistics",
    "Creative",
    "Guest Management",
    "Venue",
    "Decor",
    "Audio / Lighting",
    "Photography / Video",
    "Transportation",
    "Registration",
    "Education",
    "Academic Affairs",
    "Student Experience",
    "Admissions",
    "Training",
    "Curriculum",
    "Legal",
    "Finance",
    "Production",
    "Marketing",
    "Other",
)

@Composable
fun TaskManagementScreen(
    state: AppState,
    event: Event,
    onBack: () -> Unit,
    onAddTask: (ScheduleItem) -> Unit,
    onUpdateTask: (ScheduleItem) -> Unit,
    onDeleteTask: (String) -> Unit,
) {
    // Module Công việc/Lịch trình: hiển thị timeline việc cần làm và cho phép cập nhật trạng thái hoàn thành.
    val ui = LocalAppLocale.current
    var showCreateScreen by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<ScheduleItem?>(null) }
    var optimisticSchedule by remember(event.id) { mutableStateOf<List<ScheduleItem>?>(null) }
    LaunchedEffect(event.schedule) {
        optimisticSchedule = null
    }
    val visibleSchedule = optimisticSchedule ?: event.schedule
    val orderedSchedule = remember(visibleSchedule) {
        visibleSchedule.sortedWith(
            compareBy<ScheduleItem>(
                { parseTaskDate(it.dueDate.orEmpty()) ?: LocalDate.MAX },
                { parseTaskTime(it.time) },
                { it.title.lowercase() },
            )
        )
    }

    if (showCreateScreen || editingTask != null) {
        CreateTaskScreen(
            state = state,
            initialTask = editingTask,
            onBack = { 
                showCreateScreen = false
                editingTask = null
            },
            onSave = { 
                val savedTask = it
                val wasEditing = editingTask != null
                optimisticSchedule = if (wasEditing) {
                    visibleSchedule.map { current -> if (current.id == savedTask.id) savedTask else current }
                } else {
                    visibleSchedule + savedTask
                }
                showCreateScreen = false
                editingTask = null
                if (wasEditing) onUpdateTask(savedTask) else onAddTask(savedTask)
            }
        )
    } else {
        PinnedHeaderLazyScreen(
            title = ui.t("Task Management", "Quản lý công việc"),
            onBack = onBack,
            subtitle = ui.t("Stay organized", "Luôn ngăn nắp"),
            trailing = {
                if (orderedSchedule.isNotEmpty()) {
                    IconButton(onClick = { showCreateScreen = true }) {
                        Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = RosePrimary)
                    }
                }
            }
        ) {
            if (orderedSchedule.isEmpty()) {
                item {
                    TaskEmptyState(
                        onAddClick = { showCreateScreen = true }
                    )
                }
            } else {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = ui.t("Upcoming Tasks", "Công việc sắp tới"),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Black,
                            color = Color.Black
                        )
                        Text(
                            text = ui.t("Your curated journey to the perfect event.", "Hành trình chuẩn bị cho sự kiện hoàn hảo của bạn."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }

                items(orderedSchedule, key = { it.id }) { task ->
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        TaskCardHighFidelity(
                            task = task,
                            onClick = { editingTask = task },
                            onToggleComplete = {
                                val updated = task.copy(status = if (task.status == ScheduleStatus.Done) ScheduleStatus.Pending else ScheduleStatus.Done)
                                optimisticSchedule = visibleSchedule.map { current -> if (current.id == updated.id) updated else current }
                                onUpdateTask(updated)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskEmptyState(
    modifier: Modifier = Modifier,
    onAddClick: () -> Unit,
) {
    val ui = LocalAppLocale.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(240.dp)
                .clip(RoundedCornerShape(40.dp))
                .background(Color(0xFFFFF2F4)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    modifier = Modifier.size(100.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 8.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Rounded.List,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = RosePrimary
                        )
                    }
                }
            }
            Box(Modifier.align(Alignment.TopEnd).padding(30.dp).size(40.dp).clip(CircleShape).background(RosePrimary.copy(alpha = 0.2f)))
            Box(Modifier.align(Alignment.BottomStart).padding(30.dp).size(30.dp).clip(CircleShape).background(Color(0xFF8E2243).copy(alpha = 0.2f)))
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Text(
            text = ui.t("No tasks yet.", "Chưa có công việc nào."),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )
        Text(
            text = ui.t("Ready to start planning?", "Sẵn sàng bắt đầu kế hoạch?"),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black,
            color = RosePrimary
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = ui.t("Every great event begins with a single step. Add your first milestone and let's bring your vision to life.", "Mọi sự kiện tuyệt vời đều bắt đầu từ một bước nhỏ. Hãy thêm cột mốc đầu tiên và hiện thực hóa tầm nhìn của bạn."),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            lineHeight = 22.sp
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        PrimaryButton(
            text = ui.t("Add New Task", "Thêm công việc mới"),
            onClick = onAddClick,
            modifier = Modifier.fillMaxWidth(0.8f)
        )
        
        Spacer(modifier = Modifier.height(48.dp))
        
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SuggestedTaskChip(ui.t("Book the venue", "Đặt địa điểm"))
            SuggestedTaskChip(ui.t("Send Invitations", "Gửi lời mời"))
            SuggestedTaskChip(ui.t("Choose Catering", "Chọn ẩm thực"))
        }
    }
}

@Composable
private fun SuggestedTaskChip(label: String) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
        color = Color.White
    ) {
        Text(
            text = "\"$label\"",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary
        )
    }
}

@Composable
private fun TaskCardHighFidelity(
    task: ScheduleItem,
    onClick: () -> Unit,
    onToggleComplete: () -> Unit,
) {
    val ui = LocalAppLocale.current
    val categoryColors = taskCategoryColors(task.category)
    val nowMillis = rememberCurrentTimeMillis()
    val countdown = task.dueDate?.let { parseAndFormatCountdown(it, nowMillis) }
    val isOverdue = task.dueDate != null && isPast(task.dueDate, nowMillis) && task.status != ScheduleStatus.Done

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = categoryColors.container
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = task.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = categoryColors.content
                        )
                    }
                }
                
                if (task.isCritical) {
                    Icon(
                        Icons.Rounded.PriorityHigh,
                        contentDescription = "Urgent",
                        tint = Color(0xFFE91E63),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Text(
                    text = task.dueDate ?: ui.t("No due date", "Không có hạn chót"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            
            if (countdown != null && task.status != ScheduleStatus.Done) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (isOverdue) Color(0xFFFFEBEE) else Color(0xFFF5F5F5)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = if (isOverdue) Color.Red else TextSecondary
                        )
                        Text(
                            text = countdown,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isOverdue) Color.Red else TextSecondary
                        )
                    }
                }
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(modifier = Modifier.size(28.dp), shape = CircleShape, color = Color(0xFFFCE4EC)) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                task.owner.take(2).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = RosePrimary
                            )
                        }
                    }
                    Text(task.owner, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                }
                
                Checkbox(
                    checked = task.status == ScheduleStatus.Done,
                    onCheckedChange = { onToggleComplete() },
                    colors = CheckboxDefaults.colors(checkedColor = RosePrimary)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTaskScreen(
    state: AppState,
    initialTask: ScheduleItem? = null,
    onBack: () -> Unit,
    onSave: (ScheduleItem) -> Unit,
) {
    // Tính năng Tạo/Sửa công việc: gom deadline, người phụ trách, vendor và subtask thành một ScheduleItem.
    val ui = LocalAppLocale.current
    val context = LocalContext.current
    val taskFormKey = initialTask?.id ?: "new-task"
    var title by rememberSaveable(taskFormKey) { mutableStateOf(initialTask?.title.orEmpty()) }
    var category by rememberSaveable(taskFormKey) { mutableStateOf(initialTask?.category.orEmpty()) }
    var dueDate by rememberSaveable(taskFormKey) { mutableStateOf(initialTask?.dueDate.orEmpty()) }
    var note by rememberSaveable(taskFormKey) { mutableStateOf(initialTask?.note.orEmpty()) }
    var status by rememberSaveable(taskFormKey) { mutableStateOf(initialTask?.status ?: ScheduleStatus.Pending) }
    var responsibleParty by rememberSaveable(taskFormKey) { mutableStateOf(initialTask?.responsibleParty ?: "Person") }
    var personName by rememberSaveable(taskFormKey) { mutableStateOf(initialTask?.takeIf { it.vendorId == null }?.owner.orEmpty()) }
    var vendorId by rememberSaveable(taskFormKey) { mutableStateOf(initialTask?.vendorId.orEmpty()) }
    var isCritical by rememberSaveable(taskFormKey) { mutableStateOf(initialTask?.isCritical ?: false) }
    val vendorOptions = remember(state.vendors) { state.vendors.map { it.name }.sorted() }
    val vendorMap = remember(state.vendors) { state.vendors.associateBy { it.name } }
    val today = LocalDate.now()
    val dateDialog = remember {
        DatePickerDialog(context, { _, y, m, d ->
            dueDate = LocalDate.of(y, m + 1, d).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        }, today.year, today.monthValue - 1, today.dayOfMonth)
    }
    val filteredCategories = remember(category) {
        TASK_CATEGORY_OPTIONS.filter { option ->
            val query = category.trim()
            query.isBlank() ||
                option.startsWith(query, ignoreCase = true) ||
                option.split(" ").any { word -> word.startsWith(query, ignoreCase = true) }
        }
            .sortedWith(
                compareBy<String> {
                    val query = category.trim()
                    when {
                        query.isBlank() -> 2
                        it.startsWith(query, ignoreCase = true) -> 0
                        else -> 1
                    }
                }.thenBy { it.length }
            )
            .take(8)
    }

    val subtasks = remember(taskFormKey) {
        mutableStateListOf<SubTask>().apply {
            addAll(initialTask?.subtasks ?: emptyList())
        }
    }
    var newSubtaskTitle by rememberSaveable(taskFormKey) { mutableStateOf("") }

    Scaffold(
        topBar = {
            EventoTopBar(
                title = "EVENTO",
                onBack = onBack,
            )
        },
        containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = ui.t("Create New", "Tạo mới"),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Medium,
                        color = Color.Black
                    )
                    Text(
                        text = ui.t("Task", "Công việc"),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black,
                        color = RosePrimary
                    )
                }
                Text(
                    text = ui.t("Define the next milestone for your event.", "Xác định cột mốc tiếp theo cho sự kiện của bạn."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ModernTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = ui.t("TASK TITLE", "TÊN CÔNG VIỆC"),
                    placeholder = ui.t("Enter task title", "Nhập tên công việc")
                )

                SearchableDropdownField(
                    label = ui.t("CATEGORY", "DANH MỤC"),
                    value = category,
                    options = filteredCategories,
                    onValueChange = { category = it },
                    onOptionSelected = { category = it },
                    placeholder = ui.t("Search or type a category", "Tìm hoặc nhập danh mục"),
                )

                ModernDateField(
                    value = dueDate,
                    label = ui.t("DUE DATE", "HẠN HOÀN THÀNH"),
                    placeholder = ui.t("Select due date", "Chọn ngày đến hạn"),
                    onClick = { dateDialog.show() }
                )

                ModernTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = ui.t("NOTE", "GHI CHÚ"),
                    placeholder = ui.t("Enter task notes", "Nhập ghi chú công việc"),
                    singleLine = false,
                    modifier = Modifier.height(100.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(ui.t("TASK STATUS", "TRẠNG THÁI CÔNG VIỆC"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatusToggle(
                        label = ui.t("Pending", "Đang chờ"),
                        selected = status == ScheduleStatus.Pending,
                        onClick = { status = ScheduleStatus.Pending },
                        modifier = Modifier.weight(1f)
                    )
                    StatusToggle(
                        label = ui.t("Completed", "Hoàn thành"),
                        selected = status == ScheduleStatus.Done,
                        onClick = { status = ScheduleStatus.Done },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(ui.t("ASSIGNEE TYPE", "LOẠI NGƯỜI PHỤ TRÁCH"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color(0xFFF5F5F5),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Row {
                        PartyToggle(
                            label = ui.t("Person", "Cá nhân"),
                            selected = responsibleParty == "Person",
                            onClick = { responsibleParty = "Person" },
                            modifier = Modifier.weight(1f)
                        )
                        PartyToggle(
                            label = ui.t("Vendor", "Nhà cung cấp"),
                            selected = responsibleParty == "Vendor",
                            onClick = { responsibleParty = "Vendor" },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (responsibleParty == "Person") {
                    ModernTextField(
                        value = personName,
                        onValueChange = { personName = it },
                        label = ui.t("PERSON NAME", "TÊN NGƯỜI PHỤ TRÁCH"),
                        placeholder = ui.t("Enter assignee name", "Nhập tên người phụ trách"),
                        trailingIcon = Icons.Rounded.Person,
                    )
                } else {
                    ModernDropdownField(
                        label = ui.t("SELECT VENDOR", "CHỌN NHÀ CUNG CẤP"),
                        selectedOption = vendorMap.entries.firstOrNull { it.value.id == vendorId }?.key ?: "",
                        options = vendorOptions,
                        onOptionSelected = { selectedName ->
                            vendorId = vendorMap[selectedName]?.id.orEmpty()
                        }
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(ui.t("SUBTASKS", "CÔNG VIỆC PHỤ"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Surface(
                        modifier = Modifier.size(32.dp).clickable {
                            if (newSubtaskTitle.isNotBlank()) {
                                subtasks.add(SubTask(id = UUID.randomUUID().toString(), title = newSubtaskTitle))
                                newSubtaskTitle = ""
                            }
                        },
                        shape = CircleShape,
                        color = RosePrimary.copy(alpha = 0.1f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                TextField(
                    value = newSubtaskTitle,
                    onValueChange = { newSubtaskTitle = it },
                    placeholder = { Text(ui.t("Add a subtask...", "Thêm công việc phụ..."), style = MaterialTheme.typography.bodyMedium) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = RosePrimary
                    )
                )

                subtasks.forEachIndexed { index, sub ->
                    SubTaskItem(
                        sub = sub,
                        onToggle = { subtasks[index] = sub.copy(isCompleted = !sub.isCompleted) },
                        onDelete = { subtasks.removeAt(index) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            EventoGradientButton(
                text = ui.t("Save Task", "Lưu công việc"),
                onClick = {
                    val selectedVendor = state.vendors.firstOrNull { it.id == vendorId }
                    onSave(
                        ScheduleItem(
                            id = initialTask?.id ?: UUID.randomUUID().toString(),
                            time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
                            title = normalizeTitleCaseInput(title).trim(),
                            description = note,
                            owner = if (responsibleParty == "Vendor") {
                                selectedVendor?.name ?: "Vendor"
                            } else {
                                normalizeNameInput(personName).ifBlank { "Team member" }
                            },
                            status = status,
                            category = normalizeTitleCaseInput(category).trim(),
                            dueDate = dueDate.ifBlank { null },
                            note = note,
                            responsibleParty = responsibleParty,
                            vendorId = vendorId.ifBlank { null },
                            isCritical = isCritical,
                            subtasks = subtasks.toList()
                        )
                    )
                },
                enabled = title.isNotBlank() && category.isNotBlank() && dueDate.isNotBlank() && (
                    (responsibleParty == "Person" && personName.isNotBlank()) ||
                        (responsibleParty == "Vendor" && vendorId.isNotBlank())
                    ),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            )

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun SubTaskItem(
    sub: SubTask,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF9F9F9)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .border(2.dp, if (sub.isCompleted) RosePrimary else Color(0xFFE0E0E0), CircleShape)
                    .clickable { onToggle() }
                    .background(if (sub.isCompleted) RosePrimary else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                if (sub.isCompleted) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = sub.title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = if (sub.isCompleted) TextSecondary else TextPrimary,
                textDecoration = if (sub.isCompleted) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
            )
            IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Outlined.Delete, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ModernTextField(
    modifier: Modifier = Modifier,
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    singleLine: Boolean = true,
    trailingIcon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (label.isNotBlank()) {
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.Black)
        }
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFFFBFBFB),
            border = BorderStroke(1.dp, Color(0xFFF0F0F0)),
        ) {
            Box(modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier) {
                TextField(
                    value = value,
                    onValueChange = onValueChange,
                    placeholder = {
                        Text(
                            placeholder,
                            color = Color(0xFF9E9AA1),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = singleLine,
                    readOnly = onClick != null,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    trailingIcon = if (trailingIcon != null) { { Icon(trailingIcon, contentDescription = null, tint = TextSecondary) } } else null
                )
            }
        }
    }
}

@Composable
private fun ModernDateField(
    value: String,
    label: String,
    placeholder: String,
    onClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.Black)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFFFBFBFB),
            border = BorderStroke(1.dp, Color(0xFFF0F0F0)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = value.ifBlank { placeholder },
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (value.isBlank()) Color.LightGray else TextPrimary,
                )
                Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = Color.LightGray)
            }
        }
    }
}

@Composable
private fun StatusToggle(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(99.dp),
        color = if (selected) RosePrimary else Color(0xFFF5F5F5)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = if (selected) Color.White else Color.LightGray
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) Color.White else TextSecondary
                )
            }
        }
    }
}

@Composable
private fun PartyToggle(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(99.dp),
        color = if (selected) Color.White else Color.Transparent,
        shadowElevation = if (selected) 2.dp else 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                color = if (selected) TextPrimary else TextSecondary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModernDropdownField(
    label: String,
    selectedOption: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.Black)
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it }
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFFBFBFB),
                border = BorderStroke(1.dp, Color(0xFFF0F0F0)),
                modifier = Modifier.fillMaxWidth().menuAnchor()
            ) {
                TextField(
                    value = selectedOption,
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )
            }
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            onOptionSelected(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchableDropdownField(
    label: String,
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    onOptionSelected: (String) -> Unit,
    placeholder: String,
) {
    val focusManager = LocalFocusManager.current
    var fieldValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(value, TextRange(value.length)))
    }
    var hasFocus by remember { mutableStateOf(false) }

    LaunchedEffect(value, hasFocus) {
        if (!hasFocus && value != fieldValue.text) {
            fieldValue = TextFieldValue(value, TextRange(value.length))
        }
    }

    val showDropdown = hasFocus &&
        fieldValue.text.isNotBlank() &&
        options.isNotEmpty() &&
        !(options.size == 1 && options.first().equals(fieldValue.text.trim(), ignoreCase = true))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.Black)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFFFBFBFB),
            border = BorderStroke(1.dp, Color(0xFFF0F0F0)),
        ) {
            TextField(
                value = fieldValue,
                onValueChange = {
                    fieldValue = it
                    onValueChange(it.text)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { hasFocus = it.isFocused },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                ),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                keyboardActions = KeyboardActions(
                    onDone = {
                        hasFocus = false
                        focusManager.clearFocus()
                    }
                ),
                placeholder = {
                    Text(
                        placeholder,
                        color = Color(0xFF9E9AA1),
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    )
                },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                trailingIcon = {
                    Icon(
                        if (showDropdown) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = TextSecondary,
                    )
                },
            )
        }
        if (showDropdown) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFF0E2E8)),
                tonalElevation = 3.dp,
                shadowElevation = 6.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    options.take(6).forEach { option ->
                        TextButton(
                            onClick = {
                                fieldValue = TextFieldValue(option, TextRange(option.length))
                                onValueChange(option)
                                onOptionSelected(option)
                                hasFocus = false
                                focusManager.clearFocus()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text(
                                option,
                                modifier = Modifier.fillMaxWidth(),
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class CategoryPalette(val container: Color, val content: Color)

private fun taskCategoryColors(category: String): CategoryPalette = when (category.lowercase()) {
    "food & catering", "catering" -> CategoryPalette(Color(0xFFFCE4EC), Color(0xFFD81B60))
    "logistics" -> CategoryPalette(Color(0xFFF3E5F5), Color(0xFF8E24AA))
    "creative" -> CategoryPalette(Color(0xFFE3F2FD), Color(0xFF1E88E5))
    "guest management" -> CategoryPalette(Color(0xFFFFF3E0), Color(0xFFEF6C00))
    "venue" -> CategoryPalette(Color(0xFFE8F5E9), Color(0xFF2E7D32))
    "decor" -> CategoryPalette(Color(0xFFFCE4EC), Color(0xFFC2185B))
    "audio / lighting", "production" -> CategoryPalette(Color(0xFFEDE7F6), Color(0xFF5E35B1))
    "photography / video" -> CategoryPalette(Color(0xFFE1F5FE), Color(0xFF0277BD))
    "transportation" -> CategoryPalette(Color(0xFFE0F2F1), Color(0xFF00695C))
    "registration" -> CategoryPalette(Color(0xFFFFF8E1), Color(0xFFF9A825))
    "finance" -> CategoryPalette(Color(0xFFE8F5E9), Color(0xFF388E3C))
    "education", "academic affairs", "student experience", "admissions", "training", "curriculum" -> CategoryPalette(Color(0xFFE8F0FE), Color(0xFF3557D6))
    "marketing" -> CategoryPalette(Color(0xFFF3E5F5), Color(0xFF8E24AA))
    "urgent", "immediate" -> CategoryPalette(Color(0xFFFFEBEE), Color(0xFFE53935))
    else -> CategoryPalette(Color(0xFFF5F5F5), TextSecondary)
}

private fun parseAndFormatCountdown(dueDate: String, nowMillis: Long): String? {
    val date = parseTaskDate(dueDate) ?: return null
    val targetTime = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    
    val diff = targetTime - nowMillis
    if (diff <= 0) return "Overdue"
    
    val duration = Duration.ofMillis(diff)
    val days = duration.toDays()
    val hours = duration.toHours() % 24
    val minutes = duration.toMinutes() % 60
    
    return buildString {
        if (days > 0) append("${days}d, ")
        if (hours > 0) append("${hours}h, ")
        append("${minutes}m left")
    }.replace(Regex(",\\s$"), "")
}

private fun isPast(dueDate: String, nowMillis: Long): Boolean {
    val date = parseTaskDate(dueDate) ?: return false
    val targetTime = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    return targetTime < nowMillis
}

private fun parseTaskDate(value: String): LocalDate? {
    val patterns = listOf("dd/MM/yyyy", "dd MMM yyyy", "M/d/yyyy")
    return patterns.firstNotNullOfOrNull { pattern ->
        runCatching { LocalDate.parse(value, DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH)) }.getOrNull()
    }
}

private fun parseTaskTime(value: String): LocalTime {
    val normalized = value.trim()
    val patterns = listOf("HH:mm", "hh:mm a", "h:mm a")
    patterns.forEach { pattern ->
        runCatching {
            return LocalTime.parse(normalized, DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH))
        }
    }
    return LocalTime.MAX
}

private fun normalizeTitleCaseInput(input: String): String = input
    .trimStart()
    .split(Regex("\\s+"))
    .filter { it.isNotBlank() }
    .joinToString(" ") { token ->
        token.lowercase().replaceFirstChar { it.titlecase() }
    }

private fun normalizeNameInput(input: String): String = input
    .trimStart()
    .split(Regex("\\s+"))
    .filter { it.isNotBlank() }
    .joinToString(" ") { token ->
        token.lowercase().replaceFirstChar { it.titlecase() }
    }

@Composable
private fun rememberCurrentTimeMillis(intervalMillis: Long = 1000L): Long {
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(intervalMillis) {
        while (true) {
            currentTime = System.currentTimeMillis()
            delay(intervalMillis)
        }
    }
    return currentTime
}

@Composable
private fun ManagementTopBar(onBack: () -> Unit, user: User) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = RosePrimary)
            }
            Text("EVENTO", style = MaterialTheme.typography.titleLarge, color = RosePrimary, fontWeight = FontWeight.Black)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.LightGray)
            ProfileAvatar(user = user, modifier = Modifier.size(36.dp))
        }
    }
}
