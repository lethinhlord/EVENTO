@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package com.eventconcierge.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.eventconcierge.app.data.AppState
import com.eventconcierge.app.data.Event
import com.eventconcierge.app.data.EventStatus
import com.eventconcierge.app.ui.components.EventCard
import com.eventconcierge.app.ui.components.PrimaryButton
import com.eventconcierge.app.ui.components.SearchBar
import com.eventconcierge.app.ui.components.SecondaryButton
import com.eventconcierge.app.ui.components.StatusBadge
import com.eventconcierge.app.ui.localization.LocalAppLocale
import com.eventconcierge.app.ui.theme.CoralAccent
import com.eventconcierge.app.ui.theme.RosePrimary
import com.eventconcierge.app.ui.theme.TextPrimary
import com.eventconcierge.app.ui.theme.TextSecondary
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

private const val MANAGE_ACTION_GUESTS = "guests"
private const val MANAGE_ACTION_VENDORS = "vendors"
private const val MANAGE_ACTION_BUDGET = "budget"
private const val MANAGE_ACTION_TASKS = "tasks"

private val HOME_CATEGORIES = listOf(
    "Anniversary",
    "Baby Shower",
    "Birthday",
    "Conference",
    "Corporate",
    "Curriculum Showcase",
    "Education Fair",
    "Engagement",
    "Festival",
    "Fundraiser",
    "Graduation",
    "Lecture",
    "Networking",
    "Open Class",
    "Orientation",
    "Product Launch",
    "Seminar",
    "Study Tour",
    "Student Showcase",
    "Training",
    "University Fair",
    "Wedding",
    "Workshop",
).sorted()

@Composable
fun HomeScreen(
    state: AppState,
    onOpenEvents: () -> Unit,
    onOpenEvent: (String) -> Unit,
    onCreateEvent: () -> Unit,
    onImportEvent: () -> Unit,
    onDownloadTemplate: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenManageAction: (String) -> Unit,
) {
    val ui = LocalAppLocale.current
    var selectedCategories by rememberSaveable { mutableStateOf(setOf<String>()) }
    var showAllCategories by rememberSaveable { mutableStateOf(false) }
    val nextEvent = state.events
        .filter { it.status != EventStatus.Completed && it.status != EventStatus.Cancelled }
        .minByOrNull { eventStartMillis(it) ?: Long.MAX_VALUE }
    val filteredByCategory = remember(selectedCategories, state.events) {
        val visibleEvents = state.events.filter { it.status != EventStatus.Cancelled }
        val base = if (selectedCategories.isEmpty()) visibleEvents else visibleEvents.filter { it.type in selectedCategories }
        base.sortedWith(compareBy<Event> { it.type }.thenBy { eventStartMillis(it) ?: Long.MAX_VALUE })
    }

    if (showAllCategories) {
        CategoryFilterDialog(
            selected = selectedCategories,
            onDismiss = { showAllCategories = false },
            onConfirm = {
                selectedCategories = it
                showAllCategories = false
            },
        )
    }

    FixedScreenFrame(
        title = ui.t("Home", "Trang chủ"),
        subtitle = "",
        actions = { ProfileCircle(state.currentUser.name) },
        body = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = ui.t("Welcome back,", "Chào mừng trở lại,"),
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black),
                    color = TextPrimary,
                )
                Text(
                    text = state.currentUser.name,
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black),
                    color = RosePrimary,
                )
                Text(
                    text = ui.t(
                        "Keep every celebration aligned in one place.",
                        "Giữ toàn bộ kế hoạch sự kiện đồng bộ trong một nơi."
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextSecondary,
                )

                if (nextEvent != null) {
                    NextEventHero(nextEvent, onClick = { onOpenEvent(nextEvent.id) })
                } else {
                    EmptyPlannerHero()
                }

                PrimaryButton(
                    text = ui.t("Create Event", "Tạo sự kiện"),
                    onClick = onCreateEvent,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SecondaryButton(
                        text = ui.t("Import Event", "Nháº­p sá»± kiá»‡n"),
                        onClick = onImportEvent,
                        modifier = Modifier.weight(1f),
                    )
                    SecondaryButton(
                    text = ui.t("Download Template", "Tải mẫu"),
                        onClick = onDownloadTemplate,
                        modifier = Modifier.weight(1f),
                    )
                }

                SectionHeader(
                    title = ui.t("Browse by category", "Duyệt theo danh mục"),
                    action = ui.t("View all categories", "Xem tất cả danh mục"),
                    onAction = { showAllCategories = true },
                )
                CategoryScroller(
                    selectedCategories = selectedCategories,
                    onCategoryClick = { category ->
                        selectedCategories = if (category in selectedCategories) {
                            emptySet()
                        } else {
                            setOf(category)
                        }
                    },
                )

                SectionHeader(
                    title = ui.t("Category results", "Kết quả theo danh mục"),
                    action = ui.t("Open events", "Mở sự kiện"),
                    onAction = onOpenEvents,
                )
                CategoryEventResults(events = filteredByCategory, onOpenEvent = onOpenEvent)

                SectionHeader(
                    title = ui.t("Manage your event", "Quản lý sự kiện"),
                    action = ui.t("View all", "Xem tất cả"),
                    onAction = onOpenEvents,
                )
                HomeManageQuickActions(
                    onGuests = { onOpenManageAction(MANAGE_ACTION_GUESTS) },
                    onVendors = { onOpenManageAction(MANAGE_ACTION_VENDORS) },
                    onBudget = { onOpenManageAction(MANAGE_ACTION_BUDGET) },
                    onTasks = { onOpenManageAction(MANAGE_ACTION_TASKS) },
                )
            }
        },
    )
}

@Composable
fun EventListScreen(
    state: AppState,
    onOpenEvent: (String) -> Unit,
    onOpenGuests: (String) -> Unit,
    onOpenVendors: () -> Unit,
    onOpenBudget: (String) -> Unit,
    onOpenInvitation: (String) -> Unit,
    onOpenSchedule: (String) -> Unit,
    onCreateEvent: () -> Unit,
    pendingAction: String? = null,
) {
    val ui = LocalAppLocale.current
    var selectedEventId by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    val selectedEvent = state.events.firstOrNull { it.id == selectedEventId }

    fun openManageAction(eventId: String) {
        when (pendingAction) {
            MANAGE_ACTION_GUESTS -> onOpenGuests(eventId)
            MANAGE_ACTION_VENDORS -> onOpenVendors()
            MANAGE_ACTION_BUDGET -> onOpenBudget(eventId)
            MANAGE_ACTION_TASKS -> onOpenSchedule(eventId)
            else -> selectedEventId = eventId
        }
    }

    if (selectedEvent != null && pendingAction == null) {
        PinnedHeaderScrollScreen(
            title = ui.t("Manage", "Quản lý"),
            subtitle = selectedEvent.title,
            onBack = { selectedEventId = null },
        ) {
            ManageHero(event = selectedEvent)
            ManageActionGrid(
                onGuests = { onOpenGuests(selectedEvent.id) },
                onVendors = onOpenVendors,
                onBudget = { onOpenBudget(selectedEvent.id) },
                onTasks = { onOpenSchedule(selectedEvent.id) },
            )
        }
        return
    }

    val filteredEvents = remember(query, state.events) {
        state.events.filter {
            query.isBlank() || it.title.contains(query, true) || it.type.contains(query, true)
        }
    }

    PinnedHeaderLazyScreen(
        title = if (pendingAction == null) {
            ui.t("Select Event", "Chọn sự kiện")
        } else {
            ui.t("Choose event to manage", "Chọn sự kiện để quản lý")
        },
        subtitle = if (pendingAction == null) {
            ui.t(
                "Pick an event to open its management dashboard.",
                "Chọn một sự kiện để mở bảng quản lý tương ứng."
            )
        } else {
            ui.t(
                "Choose the event you want to manage next.",
                "Chọn sự kiện mà bạn muốn tiếp tục quản lý."
            )
        },
        contentPadding = PaddingValues(bottom = 20.dp),
    ) {
        item {
            SearchBar(
                value = query,
                onValueChange = { query = it },
                placeholder = ui.t("Search events...", "Tìm sự kiện..."),
            )
        }
        if (filteredEvents.isEmpty()) {
            item {
                SectionCard(title = ui.t("No events yet", "Chưa có sự kiện")) {
                    Text(
                        text = ui.t(
                            "Create your first event to unlock guests, budgets, invitations, and vendors.",
                            "Tạo sự kiện đầu tiên để bắt đầu quản lý khách mời, ngân sách, lời mời và nhà cung cấp."
                        ),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextSecondary,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    PrimaryButton(
                        text = ui.t("Create new event", "Tạo sự kiện mới"),
                        onClick = onCreateEvent,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            items(filteredEvents, key = { it.id }) { event ->
                EventCard(event = event, onClick = { openManageAction(event.id) })
            }
        }
        item {
            CreateEventTile(onClick = onCreateEvent)
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    action: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
            color = TextPrimary,
        )
        Text(
            text = action,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = RosePrimary,
            modifier = Modifier.clickable(onClick = onAction),
        )
    }
}

@Composable
private fun ProfileCircle(name: String) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(CoralAccent.copy(alpha = 0.2f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name.take(2).uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
            color = RosePrimary,
        )
    }
}

@Composable
private fun NextEventHero(event: Event, onClick: () -> Unit) {
    val ui = LocalAppLocale.current
    val countdown = rememberCountdown(event)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF7F8)),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(186.dp)
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)),
            ) {
                if (!event.coverUri.isNullOrBlank()) {
                    AsyncImage(
                        model = event.coverUri,
                        contentDescription = event.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFFFFEDF1), Color(0xFFF7D7DE), RosePrimary.copy(alpha = 0.55f))
                                )
                            ),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA3D1228)))),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StatusBadge(
                        label = ui.eventStatus(event.status),
                        container = Color.White.copy(alpha = 0.9f),
                        content = RosePrimary,
                    )
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                        color = Color.White,
                    )
                    Text(
                        text = "${event.dateLabel} • ${event.timeLabel}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
            }
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CountdownBlock(ui.t("Days", "Ngày"), countdown.days, Modifier.weight(1f))
                CountdownBlock(ui.t("Hours", "Giờ"), countdown.hours, Modifier.weight(1f))
                CountdownBlock(ui.t("Minutes", "Phút"), countdown.minutes, Modifier.weight(1f))
                CountdownBlock(ui.t("Seconds", "Giây"), countdown.seconds, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

@Composable
private fun EmptyPlannerHero() {
    val ui = LocalAppLocale.current
    SectionCard(title = ui.t("No upcoming event", "Chưa có sự kiện sắp tới")) {
        Text(
            text = ui.t(
                "Create an event to start planning guests, budgets, invitations, and vendors.",
                "Tạo một sự kiện để bắt đầu quản lý khách mời, ngân sách, lời mời và nhà cung cấp."
            ),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = TextSecondary,
        )
    }
}

@Composable
private fun CategoryScroller(
    selectedCategories: Set<String>,
    onCategoryClick: (String) -> Unit,
) {
    val scrollState = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HOME_CATEGORIES.forEach { category ->
            FilterChip(
                selected = category in selectedCategories,
                onClick = { onCategoryClick(category) },
                label = {
                    Text(
                        text = category,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                },
            )
        }
    }
}

@Composable
private fun CategoryEventResults(
    events: List<Event>,
    onOpenEvent: (String) -> Unit,
) {
    val ui = LocalAppLocale.current
    if (events.isEmpty()) {
        SectionCard(title = ui.t("No events match", "Không có sự kiện phù hợp")) {
            Text(
                text = ui.t(
                    "Choose one or more categories to browse matching events.",
                    "Hãy chọn một hoặc nhiều danh mục để xem các sự kiện phù hợp."
                ),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = TextSecondary,
            )
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        events.groupBy { it.type }.toSortedMap().forEach { (category, groupedEvents) ->
            SectionCard(title = category) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    groupedEvents.forEach { event ->
                        CompactCategoryEventRow(
                            event = event,
                            onClick = { onOpenEvent(event.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactCategoryEventRow(
    event: Event,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFFFF7F8),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${event.dateLabel} • ${event.timeLabel}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CategoryFilterDialog(
    selected: Set<String>,
    onDismiss: () -> Unit,
    onConfirm: (Set<String>) -> Unit,
) {
    val ui = LocalAppLocale.current
    var workingSelection by remember(selected) { mutableStateOf(selected) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(ui.t("Choose categories", "Chọn danh mục")) },
        text = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HOME_CATEGORIES.forEach { category ->
                    FilterChip(
                        selected = category in workingSelection,
                        onClick = {
                            workingSelection =
                                if (category in workingSelection) workingSelection - category
                                else workingSelection + category
                        },
                        label = { Text(category) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(workingSelection) }) {
                Text(ui.t("Confirm", "Xác nhận"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(ui.t("Cancel", "Hủy"))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeManageQuickActions(
    onGuests: () -> Unit,
    onVendors: () -> Unit,
    onBudget: () -> Unit,
    onTasks: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ManageActionCard("Guests", "Review RSVPs", Icons.Outlined.Groups, onGuests)
        ManageActionCard("Vendors", "Open suppliers", Icons.Outlined.Storefront, onVendors)
        ManageActionCard("Budget", "Track expenses", Icons.Outlined.Payments, onBudget)
        ManageActionCard("Tasks", "View timeline", Icons.Outlined.Inventory2, onTasks)
    }
}

@Composable
private fun ManageHero(event: Event) {
    val ui = LocalAppLocale.current
    val countdown = rememberCountdown(event)
    Card(shape = RoundedCornerShape(30.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp)
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                if (!event.coverUri.isNullOrBlank()) {
                    AsyncImage(
                        model = event.coverUri,
                        contentDescription = event.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFFFFEDF1), Color(0xFFF7D7DE), RosePrimary.copy(alpha = 0.55f))
                                )
                            ),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA3D1228)))),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StatusBadge(
                        label = ui.eventStatus(event.status),
                        container = Color.White.copy(alpha = 0.9f),
                        content = RosePrimary,
                    )
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                        color = Color.White,
                    )
                    Text(
                        text = event.location?.name?.ifBlank { event.location?.address } ?: ui.t("Venue pending", "Địa điểm đang chờ cập nhật"),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CountdownBlock(ui.t("Days", "Ngày"), countdown.days, Modifier.weight(1f))
                CountdownBlock(ui.t("Hours", "Giờ"), countdown.hours, Modifier.weight(1f))
                CountdownBlock(ui.t("Minutes", "Phút"), countdown.minutes, Modifier.weight(1f))
                CountdownBlock(ui.t("Seconds", "Giây"), countdown.seconds, Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManageActionGrid(
    onGuests: () -> Unit,
    onVendors: () -> Unit,
    onBudget: () -> Unit,
    onTasks: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ManageActionCard("Guests", "Guest list and RSVP", Icons.Outlined.Groups, onGuests)
        ManageActionCard("Vendors", "Partner coordination", Icons.Outlined.Storefront, onVendors)
        ManageActionCard("Budget", "Budget and expenses", Icons.Outlined.Payments, onBudget)
        ManageActionCard("Tasks", "Schedule and timeline", Icons.Outlined.Inventory2, onTasks)
    }
}

@Composable
private fun ManageActionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .width(164.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier.size(42.dp),
                shape = CircleShape,
                color = CoralAccent.copy(alpha = 0.18f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = RosePrimary)
                }
            }
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = TextSecondary)
        }
    }
}

@Composable
private fun SecondaryManageLinks(
    onDetail: () -> Unit,
    onInvitation: () -> Unit,
    onCreate: () -> Unit,
) {
    val ui = LocalAppLocale.current
    SectionCard(title = ui.t("More actions", "Tác vụ khác")) {
        SecondaryButton(
            text = ui.t("Open event details", "Mở chi tiết sự kiện"),
            onClick = onDetail,
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryButton(
            text = ui.t("Open invitation flow", "Mở luồng lời mời"),
            onClick = onInvitation,
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryButton(
            text = ui.t("Open close out and report", "Mở close out và báo cáo"),
            onClick = onDetail,
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryButton(
            text = ui.t("Create another event", "Tạo thêm sự kiện"),
            onClick = onCreate,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CreateEventTile(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(CoralAccent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "+",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                    color = RosePrimary,
                )
            }
            Text(
                text = "Create New Event",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = TextPrimary,
            )
            Text(
                text = "Bring a new event idea to life.",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun CountdownBlock(label: String, value: Long, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF5F7)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value.toString().padStart(2, '0'),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                color = RosePrimary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TextSecondary,
            )
        }
    }
}

private data class CountdownDisplay(
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long,
)

@Composable
private fun rememberCountdown(event: Event): CountdownDisplay {
    val now = rememberCurrentTimeMillis()
    val startMillis = eventStartMillis(event)
    val duration = (startMillis ?: now).let { target ->
        Duration.ofMillis((target - now).coerceAtLeast(0))
    }
    return CountdownDisplay(
        days = duration.toDays(),
        hours = duration.minusDays(duration.toDays()).toHours(),
        minutes = duration.minusDays(duration.toDays()).minusHours(duration.minusDays(duration.toDays()).toHours()).toMinutes(),
        seconds = duration.seconds % 60,
    )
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

private fun eventStartMillis(event: Event): Long? {
    return runCatching {
        val date = parseEventDateLabel(event.dateLabel) ?: return null
        val startPart = event.timeLabel.substringBefore("-").trim()
        val time = parseEventStartTime(startPart) ?: LocalTime.MIDNIGHT
        LocalDateTime.of(date, time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }.getOrNull()
}

private fun parseEventDateLabel(value: String): LocalDate? {
    val normalized = value.trim()
    val patterns = listOf(
        "dd MMM yyyy",
        "d MMM yyyy",
        "dd/MM/yyyy",
        "d/M/yyyy",
        "yyyy-MM-dd",
        "dd 'thg' M yyyy",
        "d 'thg' M yyyy",
    )
    return patterns.firstNotNullOfOrNull { pattern ->
        runCatching {
            LocalDate.parse(normalized, DateTimeFormatter.ofPattern(pattern, if ("thg" in pattern) Locale("vi") else Locale.ENGLISH))
        }.getOrNull()
    }
}

private fun parseEventStartTime(value: String): LocalTime? {
    val patterns = listOf("hh:mm a", "h:mm a", "HH:mm", "H:mm")
    return patterns.firstNotNullOfOrNull { pattern ->
        runCatching { LocalTime.parse(value, DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH)) }.getOrNull()
    }
}
