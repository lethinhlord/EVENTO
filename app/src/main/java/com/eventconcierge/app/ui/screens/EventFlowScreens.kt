@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package com.eventconcierge.app.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.content.ContextCompat
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.eventconcierge.app.data.AppState
import com.eventconcierge.app.data.Event
import com.eventconcierge.app.data.EventDraft
import com.eventconcierge.app.data.EventStatus
import com.eventconcierge.app.data.GuestStatus
import com.eventconcierge.app.data.VenueLocation
import com.eventconcierge.app.data.palette
import com.eventconcierge.app.ui.components.BudgetProgress
import com.eventconcierge.app.ui.components.EmptyState
import com.eventconcierge.app.ui.components.PrimaryButton
import com.eventconcierge.app.ui.components.SearchBar
import com.eventconcierge.app.ui.components.SecondaryButton
import com.eventconcierge.app.ui.components.StatusBadge
import com.eventconcierge.app.ui.components.TimelineItemCard
import com.eventconcierge.app.ui.components.VendorCard
import com.eventconcierge.app.ui.localization.LocalAppLocale
import com.eventconcierge.app.ui.theme.CoralAccent
import com.eventconcierge.app.ui.theme.RosePrimary
import com.eventconcierge.app.ui.theme.TextPrimary
import com.eventconcierge.app.ui.theme.TextSecondary
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import java.io.File
import java.io.FileOutputStream
import java.text.Normalizer
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val EVENT_TYPE_OPTIONS = listOf(
    "Academic Conference",
    "Academic Workshop",
    "Anniversary",
    "Baby Shower",
    "Birthday",
    "Class Reunion",
    "Conference",
    "Corporate",
    "Curriculum Showcase",
    "Education Fair",
    "Engagement",
    "Festival",
    "Fundraiser",
    "Graduation",
    "Lecture",
    "Open Class",
    "Networking",
    "Orientation",
    "Open Day",
    "Product Launch",
    "Seminar",
    "Student Showcase",
    "Study Tour",
    "Training",
    "University Fair",
    "Wedding",
    "Workshop",
).distinct().sorted()

@Composable
fun CreateOrEditEventScreen(
    state: AppState,
    existingEvent: Event?,
    onBack: () -> Unit,
    onSearchVenue: (String) -> Unit,
    onRefreshDeviceLocation: () -> Unit,
    onSave: (EventDraft) -> Unit,
) {
    // Module Quản lý sự kiện: wizard gom thông tin cơ bản, ảnh bìa, ngày giờ và địa điểm trước khi lưu.
    val ui = LocalAppLocale.current
    val context = LocalContext.current
    val formKey = existingEvent?.id ?: "new-event"
    var title by rememberSaveable(formKey) { mutableStateOf(existingEvent?.title.orEmpty()) }
    var type by rememberSaveable(formKey) { mutableStateOf(existingEvent?.type.orEmpty()) }
    var description by rememberSaveable(formKey) { mutableStateOf(existingEvent?.description.orEmpty()) }
    var notes by rememberSaveable(formKey) { mutableStateOf(existingEvent?.notes.orEmpty()) }
    var budget by rememberSaveable(formKey) { mutableStateOf(existingEvent?.budgetGoal?.takeIf { it > 0.0 }?.toInt()?.toString().orEmpty()) }
    var dateText by rememberSaveable(formKey) { mutableStateOf(existingEvent?.dateLabel ?: LocalDate.now().plusDays(14).format(DateTimeFormatter.ofPattern("dd MMM yyyy"))) }
    var showTypeSuggestions by rememberSaveable(formKey) { mutableStateOf(false) }
    var startHour by rememberSaveable(formKey) { mutableStateOf("09") }
    var startMinute by rememberSaveable(formKey) { mutableStateOf("00") }
    var endHour by rememberSaveable(formKey) { mutableStateOf("05") }
    var endMinute by rememberSaveable(formKey) { mutableStateOf("00") }
    var startMeridiem by rememberSaveable(formKey) { mutableStateOf("AM") }
    var endMeridiem by rememberSaveable(formKey) { mutableStateOf("PM") }
    var venueQuery by rememberSaveable(formKey) { mutableStateOf(existingEvent?.location?.name.orEmpty()) }
    var selectedVenue by remember(formKey) { mutableStateOf(existingEvent?.location) }
    var customVenueLabel by rememberSaveable(formKey) { mutableStateOf(existingEvent?.location?.name.orEmpty()) }
    var zoom by rememberSaveable(formKey) { mutableIntStateOf(13) }
    var coverUri by rememberSaveable(formKey) { mutableStateOf(existingEvent?.coverUri) }
    var showPreciseVenuePicker by rememberSaveable(formKey) { mutableStateOf(false) }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true || grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            onRefreshDeviceLocation()
        }
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        coverUri = uri?.toString()
    }
    val suggestions: List<VenueLocation> = remember(venueQuery, state.venueSuggestions, selectedVenue) {
        buildVisibleVenueSuggestions(
            query = venueQuery,
            suggestions = state.venueSuggestions,
            selectedVenue = selectedVenue,
            limit = 8,
        )
    }
    val eventTypeSuggestions = remember(type) {
        EVENT_TYPE_OPTIONS.filter { option ->
            type.isBlank() || option.contains(type, ignoreCase = true)
        }.take(6)
    }
    val today = LocalDate.now()
    fun ensureLocationPermissionAndRefresh() {
        if (hasLocationPermission(context)) {
            onRefreshDeviceLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }
    }
    LaunchedEffect(Unit) {
        if (hasLocationPermission(context)) onRefreshDeviceLocation()
    }
    val dateDialog = remember {
        DatePickerDialog(context, { _, y, m, d ->
            dateText = LocalDate.of(y, m + 1, d).format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
        }, today.year, today.monthValue - 1, today.dayOfMonth)
    }

    if (showPreciseVenuePicker) {
        FullScreenVenuePickerDialog(
            initialVenue = selectedVenue,
            query = venueQuery,
            suggestions = suggestions,
            customLabel = customVenueLabel,
            onQueryChange = {
                venueQuery = it
                onSearchVenue(it)
            },
            onCustomLabelChange = { customVenueLabel = it },
            onDismiss = { showPreciseVenuePicker = false },
            onConfirm = { venue ->
                selectedVenue = ensureVenueDisplayData(venue, customVenueLabel)
                customVenueLabel = selectedVenue?.name.orEmpty()
                venueQuery = selectedVenue?.name.orEmpty()
                showPreciseVenuePicker = false
            },
        )
    }

    PinnedHeaderScrollScreen(
        title = ui.t(if (existingEvent == null) "Create Event" else "Edit Event", if (existingEvent == null) "Tạo sự kiện" else "Chỉnh sửa sự kiện"),
        subtitle = ui.t(
            "Set the essentials before guests, budget, and schedule.",
            "Hoàn thiện thông tin cốt lõi trước khi quản lý khách mời, ngân sách và lịch trình.",
        ),
        onBack = onBack,
    ) {
        EventStepsHeader(1)
        EventCoverCard(coverUri = coverUri, onSelectImage = { coverPicker.launch("image/*") })
        SectionCard(title = ui.t("Basic information", "Thông tin cơ bản")) {
            EventTextField(ui.t("Event title", "Tên sự kiện"), title, { title = it }, ui.t("Annual gala dinner", "Ví dụ: Tiệc sinh nhật Linh Hà"))
            EventTextField(
                ui.t("Event type", "Loại sự kiện"),
                type,
                {
                    type = it
                    showTypeSuggestions = true
                },
                ui.t("Start typing an event type", "Bắt đầu nhập loại sự kiện"),
                onFocused = { showTypeSuggestions = true },
            )
            if (showTypeSuggestions && eventTypeSuggestions.isNotEmpty()) {
                EventTypeSuggestionList(
                    suggestions = eventTypeSuggestions,
                    onSelect = { suggestion ->
                        type = suggestion
                        showTypeSuggestions = false
                    },
                )
            }
            EventTextField(
                ui.t("Event description", "Mô tả sự kiện"),
                description,
                { description = it },
                ui.t("Describe the atmosphere and key purpose.", "Viết mô tả ngắn để phân biệt sự kiện này."),
            )
            EventTextField(
                ui.t("Internal note", "Ghi chú nội bộ"),
                notes,
                { notes = it },
                ui.t("Add planning notes for your team.", "Thêm ghi chú điều phối cho đội ngũ."),
            )
            EventTextField(
                ui.t("Estimated budget", "Ngân sách dự kiến"),
                budget,
                { budget = it.filter(Char::isDigit) },
                "10000",
            )
        }
        SectionCard(title = ui.t("Date and time", "Ngày và giờ")) {
            EventPickerRow(ui.t("Date", "Ngày"), dateText, Icons.Outlined.CalendarMonth) { dateDialog.show() }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                TimeInputCard(
                    title = ui.t("Start time", "Giờ bắt đầu"),
                    hour = startHour,
                    minute = startMinute,
                    meridiem = startMeridiem,
                    onHourChange = { startHour = it.take(2).filter(Char::isDigit) },
                    onMinuteChange = { startMinute = it.take(2).filter(Char::isDigit) },
                    onMeridiemChange = { startMeridiem = it },
                    modifier = Modifier.weight(1f),
                )
                TimeInputCard(
                    title = ui.t("End time", "Giờ kết thúc"),
                    hour = endHour,
                    minute = endMinute,
                    meridiem = endMeridiem,
                    onHourChange = { endHour = it.take(2).filter(Char::isDigit) },
                    onMinuteChange = { endMinute = it.take(2).filter(Char::isDigit) },
                    onMeridiemChange = { endMeridiem = it },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        SectionCard(title = ui.t("Venue", "Địa điểm")) {
            EventTextField(
                ui.t("Search location", "Tìm địa điểm"),
                venueQuery,
                {
                    venueQuery = it
                    onSearchVenue(it)
                },
                ui.t("Search by venue or address", "Tìm theo tên địa điểm hoặc địa chỉ"),
                leading = { Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = RosePrimary) },
            )
            val showInlineSuggestions = suggestions.isNotEmpty() &&
                venueQuery.isNotBlank() &&
                (
                    selectedVenue == null ||
                        normalizedVenueText(venueQuery) != normalizedVenueText(selectedVenue?.name.orEmpty())
                    )
            if (showInlineSuggestions) {
                suggestions.forEach { venue: VenueLocation ->
                    VenueSearchResultRow(venue) {
                        selectedVenue = ensureVenueDisplayData(venue, customVenueLabel)
                        customVenueLabel = selectedVenue?.name.orEmpty()
                        venueQuery = selectedVenue?.name.orEmpty()
                    }
                }
            }
            SecondaryButton(
                text = ui.t("Choose exact position on map", "Chọn vị trí chính xác trên bản đồ"),
                onClick = { showPreciseVenuePicker = true },
                modifier = Modifier.fillMaxWidth(),
            )
            MiniVenueMapCard(
                venue = selectedVenue,
                zoom = zoom,
                onZoomIn = { zoom = (zoom + 1).coerceAtMost(19) },
                onZoomOut = { zoom = (zoom - 1).coerceAtLeast(10) },
                onOpenFullScreen = { showPreciseVenuePicker = true },
                onMapClick = { latitude, longitude ->
                    val pinnedVenue = (selectedVenue ?: VenueLocation("", "", "", latitude, longitude, "")).copy(
                        latitude = latitude,
                        longitude = longitude,
                        googleMapsUrl = "https://www.google.com/maps?q=$latitude,$longitude",
                    )
                    selectedVenue = ensureVenueDisplayData(pinnedVenue, customVenueLabel)
                },
            )
        }
        PrimaryButton(
            text = ui.t(if (existingEvent == null) "Save and continue" else "Save changes", if (existingEvent == null) "Lưu và tiếp tục" else "Lưu thay đổi"),
            enabled = title.isNotBlank() && type.isNotBlank() && dateText.isNotBlank() && selectedVenue != null,
            onClick = {
                onSave(
                    EventDraft(
                        title = title.ifBlank { ui.t("New Event", "Sự kiện mới") },
                        type = type,
                        dateLabel = dateText,
                        timeLabel = formatTimeRange(startHour, startMinute, startMeridiem, endHour, endMinute, endMeridiem),
                        description = description,
                        notes = notes,
                        budgetGoal = budget.toDoubleOrNull() ?: existingEvent?.budgetGoal ?: 0.0,
                        location = selectedVenue,
                        coverUri = coverUri,
                    )
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun EventStepsHeader(current: Int) {
    val ui = LocalAppLocale.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            1 to ui.t("Step 1 | Event", "Bước 1 | Sự kiện"),
            2 to ui.t("Step 2 | Guests", "Bước 2 | Khách mời"),
            3 to ui.t("Step 3 | Invitation", "Bước 3 | Lời mời"),
        ).forEach { (index, label) ->
            FilterChip(selected = current == index, onClick = {}, label = { Text(label) })
        }
    }
}

@Composable
private fun EventCoverCard(coverUri: String?, onSelectImage: () -> Unit) {
    val ui = LocalAppLocale.current
    SectionCard(title = ui.t("Event cover", "Ảnh bìa sự kiện")) {
        Box(modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(28.dp))) {
            if (!coverUri.isNullOrBlank()) {
                AsyncImage(
                    model = coverUri,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0xFFFFF2F4), Color(0xFFF7D9DF))))
                )
            }
            Surface(
                modifier = Modifier.align(Alignment.Center),
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.94f),
                onClick = onSelectImage,
            ) {
                Text(ui.t("Upload cover image", "Tải ảnh bìa"), modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = RosePrimary)
            }
        }
    }
}

@Composable
private fun EventTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leading: @Composable (() -> Unit)? = null,
    onFocused: (() -> Unit)? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = TextPrimary)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focusState ->
                    if (focusState.isFocused) onFocused?.invoke()
                },
            shape = RoundedCornerShape(22.dp),
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
            placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)) },
            leadingIcon = leading,
        )
    }
}

@Composable
private fun EventTypeSuggestionList(
    suggestions: List<String>,
    onSelect: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFFFFF7F8),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            suggestions.forEach { suggestion ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    onClick = { onSelect(suggestion) },
                ) {
                    Text(
                        text = suggestion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun EventPickerRow(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black))
        Surface(shape = RoundedCornerShape(22.dp), color = Color.White, onClick = onClick) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(value, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                Icon(icon, contentDescription = null, tint = RosePrimary)
            }
        }
    }
}

@Composable
private fun TimeInputCard(title: String, hour: String, minute: String, meridiem: String, onHourChange: (String) -> Unit, onMinuteChange: (String) -> Unit, onMeridiemChange: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black))
        Surface(shape = RoundedCornerShape(22.dp), color = Color.White) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TimeTextField(hour, onHourChange, "09", Modifier.weight(1f))
                    Text(":", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black))
                    TimeTextField(minute, onMinuteChange, "00", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("AM", "PM").forEach { option ->
                        FilterChip(selected = meridiem == option, onClick = { onMeridiemChange(option) }, label = { Text(option) })
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeTextField(value: String, onValueChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, textAlign = TextAlign.Center),
        placeholder = { Text(placeholder, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
    )
}

@Composable
fun EventDetailScreen(
    state: AppState,
    event: Event?,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onGuests: () -> Unit,
    onInvite: () -> Unit,
    onVenue: () -> Unit,
    onBudget: () -> Unit,
    onSchedule: () -> Unit,
    onFeedback: () -> Unit,
    onCompleteEvent: () -> Unit,
    onDeleteEvent: () -> Unit,
    onVendorClick: (String) -> Unit,
    onToggleVendor: (String) -> Unit,
) {
    // Module Chi tiết sự kiện: màn trung tâm để đi tới khách mời, lời mời, địa điểm, ngân sách và lịch trình.
    val ui = LocalAppLocale.current
    val context = LocalContext.current
    if (event == null) {
        PinnedHeaderScrollScreen(
            title = ui.t("Event detail", "Chi tiết sự kiện"),
            subtitle = ui.t("This event is no longer available.", "Sự kiện này không còn khả dụng."),
            onBack = onBack,
        ) {
            EmptyState(ui.t("Event not found", "Không tìm thấy sự kiện"), ui.t("Return to manage and choose another event.", "Hãy quay lại phần quản lý để chọn một sự kiện khác."))
        }
        return
    }
    val isLocked = event.status == EventStatus.Completed || event.status == EventStatus.Cancelled
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showVendorPicker by remember { mutableStateOf(false) }
    var pendingVendorIds by remember(event.id, event.vendors) { mutableStateOf(event.vendors.toSet()) }
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(ui.t("Delete event", "Xóa sự kiện")) },
            text = { Text(ui.t("This action removes the event and all related planning data.", "Thao tác này sẽ xóa sự kiện cùng toàn bộ dữ liệu liên quan.")) },
            confirmButton = { TextButton(onClick = { showDeleteConfirm = false; onDeleteEvent() }) { Text(ui.t("Delete", "Xóa")) } },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text(ui.t("Cancel", "Hủy")) } },
        )
    }
    if (showVendorPicker) {
        AlertDialog(
            onDismissRequest = { showVendorPicker = false },
            title = { Text(ui.t("Select existing vendors", "Chọn đối tác có sẵn")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.vendors.isEmpty()) {
                        Text(
                            text = ui.t(
                                "No vendors available yet. Add a vendor first, then return here to attach it.",
                                "Chưa có đối tác nào. Hãy thêm đối tác trước rồi quay lại để gắn vào sự kiện.",
                            ),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextSecondary,
                        )
                    } else {
                        Text(
                            text = ui.t(
                                "Pick the vendors you want to use for this event.",
                                "Chọn các đối tác bạn muốn dùng cho sự kiện này.",
                            ),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextSecondary,
                        )
                        state.vendors.forEach { vendor ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xFFFFF8F9),
                                onClick = {
                                    pendingVendorIds = if (vendor.id in pendingVendorIds) {
                                        pendingVendorIds - vendor.id
                                    } else {
                                        pendingVendorIds + vendor.id
                                    }
                                },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = vendor.id in pendingVendorIds,
                                        onCheckedChange = null,
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            vendor.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                        )
                                        Text(
                                            vendor.contact.ifBlank { vendor.phone.ifBlank { vendor.address } },
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = TextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val currentVendorIds = event.vendors.toSet()
                    val removedIds = currentVendorIds - pendingVendorIds
                    val addedIds = pendingVendorIds - currentVendorIds
                    (removedIds + addedIds).forEach(onToggleVendor)
                    showVendorPicker = false
                }) {
                    Text(ui.t("Done", "Xong"))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingVendorIds = event.vendors.toSet()
                    showVendorPicker = false
                }) {
                    Text(ui.t("Close", "Đóng"))
                }
            },
        )
    }
    PinnedHeaderScrollScreen(
        title = ui.t("Event overview", "Tổng quan sự kiện"),
        subtitle = event.type,
        onBack = onBack,
        trailing = if (isLocked) null else {
            {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Outlined.EditCalendar, contentDescription = null, tint = RosePrimary)
                }
            }
        },
    ) {
        EventHeroSummary(event)
        EventActionStrip(
            onGuests = onGuests,
            onInvite = onInvite,
            onVenue = onVenue,
            onBudget = onBudget,
            onSchedule = onSchedule,
            enabled = !isLocked,
        )
        SectionCard(title = ui.t("Planning notes", "Ghi chĂº")) {
            Text(event.notes.ifBlank { ui.t("No notes added yet.", "Chưa có ghi chú cho sự kiện này.") }, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = TextSecondary)
        }
        SectionCard(title = ui.t("Guest response snapshot", "Tóm tắt phản hồi khách mời")) {
            GuestStatusSummaryCard(event)
            if (!isLocked) {
                SecondaryButton(ui.t("Open guest list", "Mở danh sách khách mời"), onGuests, Modifier.fillMaxWidth())
            }
        }
        SectionCard(title = ui.t("Budget snapshot", "Tóm tắt ngân sách")) {
            val planned = event.budgetGoal.takeIf { it > 0.0 } ?: event.budgetItems.sumOf { it.amount }.coerceAtLeast(1.0)
            val actual = event.budgetItems.sumOf { it.amount }
            BudgetProgress(planned, actual, ui.t("Current spending", "Mức chi hiện tại"))
            if (!isLocked) {
                SecondaryButton(ui.t("Review budget", "Xem ngân sách"), onBudget, Modifier.fillMaxWidth())
            }
        }
        SectionCard(title = ui.t("Timeline", "Lịch trình")) {
            if (event.schedule.isEmpty()) EmptyState(ui.t("No tasks yet", "Chưa có công việc nào"), ui.t("Add your run-of-show and key milestones next.", "Hãy thêm các cột mốc và nhiệm vụ điều phối tiếp theo."))
            else event.schedule.take(3).forEach { TimelineItemCard(it) }
            if (!isLocked) {
                SecondaryButton(ui.t("Manage schedule", "Quản lý lịch trình"), onSchedule, Modifier.fillMaxWidth())
            }
        }
        SectionCard(title = ui.t("Vendors", "Đối tác")) {
            val assigned = state.vendors.filter { it.id in event.vendors }
            if (assigned.isEmpty()) EmptyState(ui.t("No vendors attached", "Chưa gắn đối tác"), ui.t("Select vendors for catering, decor, venue, or production.", "Hãy gắn các đối tác cho ẩm thực, trang trí, địa điểm hoặc sản xuất."))
            else assigned.forEach { vendor ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onVendorClick(vendor.id) },
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(vendor.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text(ui.vendorCategory(vendor.category), style = MaterialTheme.typography.labelLarge, color = RosePrimary, fontWeight = FontWeight.Bold)
                        Text(vendor.contact.ifBlank { vendor.phone }, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = TextSecondary)
                        Text(vendor.address, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = TextSecondary)
                    }
                }
            }
            if (!isLocked) {
                PrimaryButton(
                    text = ui.t("Select existing vendors", "Chọn đối tác có sẵn"),
                    onClick = {
                        pendingVendorIds = event.vendors.toSet()
                        showVendorPicker = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        SectionCard(title = ui.t("Close out", "Kết thúc sự kiện")) {
            if (!isLocked) {
                PrimaryButton(ui.t("Mark as completed", "Đánh dấu hoàn tất"), onCompleteEvent, Modifier.fillMaxWidth())
                SecondaryButton(ui.t("Delete event", "Xóa sự kiện"), { showDeleteConfirm = true }, Modifier.fillMaxWidth())
            } else {
                PrimaryButton(
                    ui.t("Export event report", "Xuất báo cáo sự kiện"),
                    {
                        exportEventReportPdf(
                            context = context,
                            event = event,
                            vendorNames = state.vendors.filter { it.id in event.vendors }.map { it.name },
                            organizerName = state.currentUser.name,
                            organizerEmail = state.currentUser.email,
                            ui = ui,
                        )
                    },
                    Modifier.fillMaxWidth(),
                )
            }
            SecondaryButton(ui.t("View feedback", "Xem phản hồi"), onFeedback, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun EventOverviewScreen(
    event: Event?,
    onBack: () -> Unit,
    onEditEvent: () -> Unit,
    onEditGuests: () -> Unit,
    onEditInvitations: () -> Unit,
    onSendZalo: () -> Unit,
    onSendEmail: () -> Unit,
) {
    val ui = LocalAppLocale.current
    if (event == null) return
    PinnedHeaderScrollScreen(
        title = ui.t("Invitation hub", "Trung tâm lời mời"),
        subtitle = event.title,
        onBack = onBack,
    ) {
        SectionCard(title = ui.t("Event information", "Thông tin sự kiện")) {
            Text("${event.dateLabel} • ${event.timeLabel}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black))
            Text(eventVenueLine(event, ui), color = TextSecondary)
            SecondaryButton(ui.t("Edit event basics", "Chỉnh sửa thông tin sự kiện"), onEditEvent, Modifier.fillMaxWidth())
        }
        SectionCard(title = ui.t("Guest preparation", "Chuẩn bị khách mời")) {
            GuestStatusSummaryCard(event)
            SecondaryButton(ui.t("Review guest list", "Xem danh sách khách mời"), onEditGuests, Modifier.fillMaxWidth())
        }
        SectionCard(title = ui.t("Delivery channels", "Kênh gửi")) {
            DeliveryChannelRow("Gmail", ui.t("Ready to send invitations from your connected account.", "Sẵn sàng gửi lời mời từ tài khoản đã kết nối."), onSendEmail)
            DeliveryChannelRow("Zalo", ui.t("Review the Zalo flow and send once the OA is approved.", "Xem trước luồng Zalo và gửi khi OA được duyệt."), onSendZalo)
            SecondaryButton(ui.t("Send invitation", "Gửi lời mời"), onEditInvitations, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun InvitePreviewScreen(
    event: Event?,
    onBack: () -> Unit,
    onUpdateMessage: (String) -> Unit,
    onSend: (Set<String>, List<String>) -> Unit,
) {
    // Module Lời mời/RSVP: cho phép xem nội dung thiệp, chọn khách, gửi Gmail/Zalo và theo dõi delivery.
    val ui = LocalAppLocale.current
    if (event == null) return
    val clipboardManager = LocalClipboardManager.current
    var tab by rememberSaveable(event.id) { mutableStateOf("preview") }
    var selectedGuests by rememberSaveable(event.id) { mutableStateOf(event.guests.map { it.id }.toSet()) }
    var invitationMessage by rememberSaveable(event.id, event.invitation.message) { mutableStateOf(event.invitation.message) }
    var showSendSuccess by rememberSaveable(event.id) { mutableStateOf(false) }
    var lastSendLabel by rememberSaveable(event.id) { mutableStateOf("Gmail") }
    LaunchedEffect(event.id, event.guests) {
        if (selectedGuests.isEmpty() && event.guests.isNotEmpty()) {
            selectedGuests = event.guests.map { it.id }.toSet()
        } else if (selectedGuests.isNotEmpty()) {
            selectedGuests = selectedGuests.intersect(event.guests.map { it.id }.toSet())
                .ifEmpty { event.guests.map { it.id }.toSet() }
        }
    }
    PinnedHeaderScrollScreen(
        title = ui.t("Send invitation", "Gửi lời mời"),
        subtitle = ui.t(
            "Preview, delivery status, and follow-up in one place.",
            "Xem trước, theo dõi trạng thái gửi và gửi thêm trong cùng một luồng.",
        ),
        onBack = onBack,
    ) {
        if (showSendSuccess) {
            SectionCard(title = ui.t("Invitation sent", "Đã gửi lời mời")) {
                Text(
                    ui.t(
                        "Your invitation was sent successfully via $lastSendLabel. You can return to manage the event or send more invitations right away.",
                        "Lời mời đã được gửi thành công qua $lastSendLabel. Bạn có thể quay lại quản lý sự kiện hoặc gửi thêm lời mời ngay bây giờ.",
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(12.dp))
                PrimaryButton(
                    ui.t("Back to manage", "Quay lại quản lý"),
                    onClick = onBack,
                    Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                SecondaryButton(
                    ui.t("Send more", "Gửi thêm"),
                    onClick = {
                        showSendSuccess = false
                        tab = "more"
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        SectionCard(title = event.title) {
            Text("${event.dateLabel} • ${event.timeLabel}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black))
            Text(eventVenueLine(event, ui), color = TextSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "preview" to ui.t("Preview", "Xem trước"),
                    "status" to ui.t("Delivery", "Trạng thái gửi"),
                    "more" to ui.t("Send more", "Gửi thêm"),
                ).forEach { (value, label) ->
                    FilterChip(selected = tab == value, onClick = { tab = value }, label = { Text(label) })
                }
            }
        }
        when (tab) {
            "preview" -> {
                Card(shape = RoundedCornerShape(30.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(ui.t("Invitation preview", "Xem trước lời mời"), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black))
                        EventTextField(
                            label = ui.t("Invitation message", "Nội dung lời mời"),
                            value = invitationMessage,
                            onValueChange = { invitationMessage = it },
                            placeholder = ui.t(
                                "Write a warm invitation for your guests.",
                                "Viết lời mời thân thiện để gửi tới khách mời.",
                            ),
                        )
                        InvitationInfoRow(
                            label = ui.t("Date", "Ngày"),
                            value = event.dateLabel,
                        )
                        InvitationInfoRow(
                            label = ui.t("Time", "Giờ"),
                            value = event.timeLabel,
                        )
                        InvitationInfoRow(
                            label = ui.t("Venue", "Địa điểm"),
                            value = eventVenueLine(event, ui),
                        )
                        event.location?.googleMapsUrl?.takeIf { it.isNotBlank() }?.let { mapsLink ->
                            InvitationInfoRow(
                    label = ui.t("Google Maps", "Google Maps"),
                                value = mapsLink,
                                highlight = true,
                            )
                        }
                        SecondaryButton(
                            text = ui.t("Copy invitation", "Sao chép lời mời"),
                            onClick = {
                                clipboardManager.setText(
                                    AnnotatedString(
                                        buildInvitationShareText(
                                            event = event,
                                            invitationMessage = invitationMessage.trim(),
                                            ui = ui,
                                        )
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        PrimaryButton(
                            ui.t("Save & continue", "Lưu và tiếp tục"),
                            {
                                onUpdateMessage(invitationMessage.trim())
                                tab = "more"
                            },
                            Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            "status" -> {
                val sentGuests = event.guests.filter { it.inviteChannels.isNotEmpty() }
                SectionCard(title = ui.t("Delivery summary", "Tóm tắt trạng thái gửi")) {
                    DeliveryMetricRow(
                        sentGuests.count { it.status == GuestStatus.Pending || it.status == GuestStatus.ReminderSent },
                        sentGuests.count(),
                        sentGuests.count { it.status == GuestStatus.Accepted },
                    )
                }
                SectionCard(title = ui.t("Recipients", "Người nhận")) {
                    if (event.guests.isEmpty()) EmptyState(ui.t("No guests yet", "Chưa có khách mời"), ui.t("Add guests before sending invitations.", "Hãy thêm khách mời trước khi gửi lời mời."))
                    else event.guests.forEach { GuestDeliveryRow(it) }
                }
            }
            else -> {
                SectionCard(title = ui.t("Choose guests", "Chọn khách mời")) {
                    if (event.guests.isEmpty()) EmptyState(ui.t("No recipients available", "Chưa có người nhận"), ui.t("Add guests before sending invitations.", "Hãy thêm khách mời trước khi gửi lời mời."))
                    else event.guests.forEach { guest ->
                        SelectableGuestRow(guest, guest.id in selectedGuests) {
                            selectedGuests = if (guest.id in selectedGuests) selectedGuests - guest.id else selectedGuests + guest.id
                        }
                    }
                }
                PrimaryButton(
                    ui.t("Send via Gmail", "Gửi qua Gmail"),
                    {
                        onUpdateMessage(invitationMessage.trim())
                        onSend(selectedGuests, listOf("Gmail"))
                        lastSendLabel = "Gmail"
                        showSendSuccess = true
                        tab = "status"
                    },
                    Modifier.fillMaxWidth(),
                )
                SecondaryButton(
                    ui.t("Send via Zalo", "Gửi qua Zalo"),
                    {
                        onUpdateMessage(invitationMessage.trim())
                        onSend(selectedGuests, listOf("Zalo"))
                        lastSendLabel = "Zalo"
                        showSendSuccess = true
                        tab = "status"
                    },
                    Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun VenuePickerScreen(
    suggestions: List<VenueLocation>,
    event: Event?,
    onBack: () -> Unit,
    onSearchVenue: (String) -> Unit,
    onRefreshDeviceLocation: () -> Unit,
    onSelectVenue: (VenueLocation) -> Unit,
) {
    // Module Địa điểm/Bản đồ: tìm kiếm gợi ý, xác nhận pin và trả về VenueLocation có Google Maps URL.
    val ui = LocalAppLocale.current
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf(event?.location?.name.orEmpty()) }
    var customLabel by rememberSaveable { mutableStateOf(event?.location?.name.orEmpty()) }
    var zoom by rememberSaveable { mutableIntStateOf(14) }
    var selectedVenue by remember { mutableStateOf(event?.location) }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true || grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            onRefreshDeviceLocation()
        }
    }
    val venues: List<VenueLocation> = remember(query, suggestions) {
        suggestions
            .filter { query.isBlank() || it.name.contains(query, true) || it.address.contains(query, true) }
            .filterNot { venue ->
                selectedVenue?.let { current -> venueSuggestionKey(current) == venueSuggestionKey(venue) } == true
            }
            .distinctBy { venueSuggestionKey(it) }
    }
    fun ensureLocationPermissionAndRefresh() {
        if (hasLocationPermission(context)) {
            onRefreshDeviceLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }
    }
    LaunchedEffect(Unit) {
        if (hasLocationPermission(context)) onRefreshDeviceLocation()
    }
    PinnedHeaderScrollScreen(
        title = ui.t("Select venue", "Chọn địa điểm"),
        subtitle = ui.t(
            "Use search suggestions and confirm the exact pin on the map.",
            "Dùng gợi ý tìm kiếm và xác nhận vị trí chính xác trên bản đồ.",
        ),
        onBack = onBack,
    ) {
        VenueSelectionPanel(
            query = query,
            suggestions = venues,
            customLabel = customLabel,
            selectedVenue = selectedVenue,
            zoom = zoom,
            onQueryChange = {
                query = it
                onSearchVenue(it)
            },
            onCustomLabelChange = { customLabel = it },
            onVenueSelected = { venue ->
                selectedVenue = ensureVenueDisplayData(venue, customLabel)
                customLabel = selectedVenue?.name.orEmpty()
                query = selectedVenue?.name.orEmpty()
            },
            onMapPointSelected = { latitude, longitude ->
                val pinnedVenue = (selectedVenue ?: VenueLocation("", "", "", latitude, longitude, "")).copy(
                    latitude = latitude,
                    longitude = longitude,
                    googleMapsUrl = "https://www.google.com/maps?q=$latitude,$longitude",
                )
                selectedVenue = ensureVenueDisplayData(pinnedVenue, customLabel)
            },
            onZoomIn = { zoom = (zoom + 1).coerceAtMost(19) },
            onZoomOut = { zoom = (zoom - 1).coerceAtLeast(10) },
        )
        selectedVenue?.let {
            PrimaryButton(ui.t("Confirm venue", "Xác nhận địa điểm"), { onSelectVenue(it) }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun FullScreenVenuePickerDialog(
    initialVenue: VenueLocation?,
    query: String,
    suggestions: List<VenueLocation>,
    customLabel: String,
    onQueryChange: (String) -> Unit,
    onCustomLabelChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (VenueLocation) -> Unit,
) {
    val ui = LocalAppLocale.current
    var selectedVenue by remember(initialVenue, customLabel) { mutableStateOf(initialVenue?.let { ensureVenueDisplayData(it, customLabel) }) }
    var zoom by rememberSaveable { mutableIntStateOf(15) }
    val dedupedSuggestions: List<VenueLocation> = remember(query, suggestions, selectedVenue) {
        buildVisibleVenueSuggestions(
            query = query,
            suggestions = suggestions,
            selectedVenue = selectedVenue,
            limit = 8,
        )
    }
    val center = LatLng(selectedVenue?.latitude ?: 10.7756, selectedVenue?.longitude ?: 106.7004)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(center, zoom.toFloat())
    }
    cameraPositionState.position = CameraPosition.fromLatLngZoom(center, zoom.toFloat())

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF9F6F7)) {
            Box(modifier = Modifier.fillMaxSize()) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    properties = MapProperties(isMyLocationEnabled = false),
                    onMapClick = { latLng ->
                        val pinnedVenue = (selectedVenue ?: VenueLocation("", "", "", latLng.latitude, latLng.longitude, "")).copy(
                            latitude = latLng.latitude,
                            longitude = latLng.longitude,
                            googleMapsUrl = "https://www.google.com/maps?q=${latLng.latitude},${latLng.longitude}",
                        )
                        selectedVenue = ensureVenueDisplayData(pinnedVenue, customLabel)
                    },
                ) {
                    Marker(
                        state = MarkerState(position = center),
                        title = selectedVenue?.name ?: ui.t("Pinned location", "Vị trí đã ghim"),
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = ScreenOuterPadding, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = RosePrimary)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = ui.t("Choose location", "Chọn vị trí"),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                                color = TextPrimary,
                            )
                            Text(
                                text = ui.t(
                                    "Search first, then refine the exact pin on the full-screen map.",
                                    "Tìm kiếm trước, sau đó tinh chỉnh ghim vị trí trên bản đồ toàn màn hình.",
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = TextSecondary,
                            )
                        }
                    }
                    SearchBar(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = ui.t("Search for a location", "Tìm địa điểm chính xác"),
                    )
                    val showSuggestions = dedupedSuggestions.isNotEmpty() &&
                        query.isNotBlank() &&
                        (
                            selectedVenue == null ||
                                query.trim().lowercase(Locale.ENGLISH) != selectedVenue?.name?.trim()?.lowercase(Locale.ENGLISH)
                            )
                    if (showSuggestions) {
                        Surface(shape = RoundedCornerShape(24.dp), color = Color.White.copy(alpha = 0.96f)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                dedupedSuggestions.take(8).forEach { venue: VenueLocation ->
                                    VenueSearchResultRow(venue) {
                                        selectedVenue = ensureVenueDisplayData(venue, customLabel)
                                        onCustomLabelChange(selectedVenue?.name.orEmpty())
                                        onQueryChange(selectedVenue?.name.orEmpty())
                                    }
                                }
                            }
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MiniCircleButton(Icons.Rounded.Add, onClick = { zoom = (zoom + 1).coerceAtMost(19) })
                    MiniCircleButton(Icons.Rounded.Remove, onClick = { zoom = (zoom - 1).coerceAtLeast(10) })
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = ScreenOuterPadding, vertical = 20.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = Color.White.copy(alpha = 0.98f),
                    tonalElevation = 4.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = selectedVenue?.name?.ifBlank { ui.t("Pinned location", "Vị trí đã ghim") }
                                ?: ui.t("Tap or search to pin a venue", "Hãy chạm bản đồ hoặc tìm kiếm để ghim vị trí"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = TextPrimary,
                        )
                        Text(
                            text = selectedVenue?.let { venue ->
                                venue.address
                                    .takeIf { it.isNotBlank() && !isDuplicateVenueLine(venue.name, it) }
                                    ?: ui.t("Search suggestions update as you type.", "Gợi ý sẽ thay đổi theo từng ký tự nhập vào.")
                            } ?: ui.t("Search suggestions update as you type.", "Gợi ý sẽ thay đổi theo từng ký tự nhập vào."),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = TextSecondary,
                        )
                        if (selectedVenue != null) {
                            OutlinedTextField(
                                value = customLabel,
                                onValueChange = onCustomLabelChange,
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(20.dp),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                                placeholder = {
                                    Text(
                                        ui.t("Add an exact venue label if needed", "Thêm tên chính xác cho vị trí nếu cần"),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = TextSecondary.copy(alpha = 0.82f),
                                    )
                                },
                            )
                        }
                        PrimaryButton(
                            text = ui.t("Confirm exact location", "Xác nhận vị trí chính xác"),
                            onClick = { selectedVenue?.let(onConfirm) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = selectedVenue != null,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VenueSelectionPanel(
    query: String,
    suggestions: List<VenueLocation>,
    customLabel: String,
    selectedVenue: VenueLocation?,
    zoom: Int,
    onQueryChange: (String) -> Unit,
    onCustomLabelChange: (String) -> Unit,
    onVenueSelected: (VenueLocation) -> Unit,
    onMapPointSelected: (Double, Double) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
) {
    val ui = LocalAppLocale.current
    SearchBar(
        value = query,
        onValueChange = onQueryChange,
        placeholder = ui.t("Search for a location", "Tìm địa điểm chính xác"),
    )
    val visibleSuggestions: List<VenueLocation> = buildVisibleVenueSuggestions(
            query = query,
            suggestions = suggestions,
            selectedVenue = selectedVenue,
            limit = 8,
        )
    SectionCard(title = ui.t("Suggested places", "Gợi ý địa điểm")) {
        if (visibleSuggestions.isEmpty()) {
            EmptyState(
                ui.t("No places found", "Chưa có gợi ý phù hợp"),
                ui.t("Enter a more specific keyword to get venue suggestions across Vietnam.", "Hãy nhập từ khóa cụ thể hơn để nhận gợi ý địa điểm trên toàn Việt Nam."),
            )
        } else {
            visibleSuggestions.forEach { venue: VenueLocation ->
                VenueSearchResultRow(venue) { onVenueSelected(venue) }
            }
        }
    }
    SectionCard(title = ui.t("Map", "Bản đồ")) {
        MiniVenueMapCard(
            venue = selectedVenue,
            zoom = zoom,
            onZoomIn = onZoomIn,
            onZoomOut = onZoomOut,
            onMapClick = onMapPointSelected,
        )
    }
    if (selectedVenue != null) {
        SectionCard(title = ui.t("Pinned venue label", "Tên hiển thị cho vị trí")) {
            EventTextField(
                label = ui.t("Venue name", "Tên địa điểm"),
                value = customLabel,
                onValueChange = onCustomLabelChange,
                placeholder = ui.t("Example: Riverside Campus Hall", "Ví dụ: Hội trường Cơ sở Riverside"),
            )
            Text(
                text = ui.t(
                    "If an exact place name is unavailable, we will keep the map coordinates and use this label.",
                    "Nếu chưa có tên địa điểm chính xác, ứng dụng sẽ giữ tọa độ bản đồ và dùng tên hiển thị này.",
                ),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = TextSecondary,
            )
        }
    }
}

@Composable
fun FeedbackResultsScreen(event: Event?, onBack: () -> Unit) {
    // Module Phản hồi sau sự kiện: chỉ hiển thị thống kê tổng hợp và phản hồi ẩn danh theo từng tiêu chí.
    val ui = LocalAppLocale.current
    if (event == null) return
    PinnedHeaderScrollScreen(
        title = ui.t("Feedback insights", "Bảng phản hồi"),
        subtitle = event.title,
        onBack = onBack,
    ) {
        if (event.feedbackMetrics.isEmpty()) {
            EmptyState(ui.t("No feedback yet", "Chưa có phản hồi nào"), ui.t("Feedback will appear here once guests submit their responses.", "Phản hồi sẽ xuất hiện tại đây khi khách mời gửi khảo sát."))
        } else {
            SectionCard(title = ui.t("Survey results", "Kết quả khảo sát")) {
                event.feedbackMetrics.forEach { metric ->
                    FeedbackMetricRow(metric.label, metric.average)
                }
            }
            if (event.feedbackResponses.isNotEmpty()) {
                SectionCard(title = ui.t("Anonymous responses", "Phản hồi ẩn danh")) {
                    event.feedbackResponses.forEachIndexed { index, response ->
                        AnonymousFeedbackResponseCard(index + 1, response.submittedAtLabel, response.overallAverage, response.answers)
                    }
                }
            }
        }
    }
}

@Composable
private fun InvitationInfoRow(
    label: String,
    value: String,
    highlight: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
            color = TextPrimary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = if (highlight) RosePrimary else TextSecondary,
        )
    }
}

private fun buildInvitationShareText(
    event: Event,
    invitationMessage: String,
    ui: com.eventconcierge.app.ui.localization.AppLocaleContext,
): String {
    val venueLine = listOfNotNull(
        event.location?.name?.takeIf { it.isNotBlank() },
        event.location?.address?.takeIf { it.isNotBlank() },
    ).joinToString(", ").ifBlank {
        ui.t("Venue pending", "Địa điểm đang chờ cập nhật")
    }
    return buildString {
        appendLine(event.title)
        appendLine()
        if (invitationMessage.isNotBlank()) {
            appendLine(invitationMessage)
            appendLine()
        }
        appendLine("${ui.t("Date", "Ngày")}: ${event.dateLabel}")
        appendLine("${ui.t("Time", "Giờ")}: ${event.timeLabel}")
        appendLine("${ui.t("Venue", "Địa điểm")}: $venueLine")
        event.location?.googleMapsUrl?.takeIf { it.isNotBlank() }?.let { mapsLink ->
        appendLine("${ui.t("Google Maps", "Google Maps")}: $mapsLink")
        }
    }.trim()
}

@Composable
private fun EventHeroSummary(event: Event) {
    val ui = LocalAppLocale.current
    Card(shape = RoundedCornerShape(34.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(28.dp))) {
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
                            .background(Brush.verticalGradient(listOf(Color(0xFFFFEDF1), Color(0xFFF7D7DE), RosePrimary.copy(alpha = 0.55f))))
                    )
                }
                Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA2A1620)))))
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusBadge(ui.eventStatus(event.status), Color.White.copy(alpha = 0.9f), RosePrimary)
                    Text(event.title, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black), color = Color.White)
                        Text("${event.dateLabel} - ${event.timeLabel}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = Color.White.copy(alpha = 0.92f))
                }
            }
        }
    }
}

@Composable
private fun EventActionStrip(
    onGuests: () -> Unit,
    onInvite: () -> Unit,
    onVenue: () -> Unit,
    onBudget: () -> Unit,
    onSchedule: () -> Unit,
    enabled: Boolean,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        EventModuleCard(Icons.Outlined.Groups, "Guests", "Khách mời", onGuests, enabled)
        EventModuleCard(Icons.AutoMirrored.Outlined.Send, "Invites", "Lời mời", onInvite, enabled)
        EventModuleCard(Icons.Outlined.Map, "Venue", "Địa điểm", onVenue, enabled)
        EventModuleCard(Icons.Outlined.Payments, "Budget", "Ngân sách", onBudget, enabled)
        EventModuleCard(Icons.Outlined.Schedule, "Timeline", "Lịch trình", onSchedule, enabled)
    }
}

@Composable
private fun EventModuleCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    en: String,
    vi: String,
    onClick: () -> Unit,
    enabled: Boolean,
) {
    val ui = LocalAppLocale.current
    Surface(
        modifier = Modifier
            .width(162.dp)
            .alpha(if (enabled) 1f else 0.55f),
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        onClick = { if (enabled) onClick() },
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(CoralAccent.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = RosePrimary)
            }
            Text(ui.t(en, vi), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black))
        }
    }
}

@Composable private fun GuestStatusSummaryCard(event: Event) {
    val ui = LocalAppLocale.current
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        SummaryStatCard(event.guests.count { it.status == GuestStatus.Accepted }.toString(), ui.t("Accepted", "Đã nhận lời"), Modifier.weight(1f))
        SummaryStatCard(event.guests.count { it.status == GuestStatus.Pending || it.status == GuestStatus.ReminderSent }.toString(), ui.t("Pending", "Chờ phản hồi"), Modifier.weight(1f))
        SummaryStatCard(event.guests.count { it.status == GuestStatus.Denied }.toString(), ui.t("Denied", "Từ chối"), Modifier.weight(1f))
    }
}

@Composable private fun SummaryStatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(20.dp), color = Color(0xFFFFF7F8)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black), color = RosePrimary)
            Text(label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = TextSecondary, textAlign = TextAlign.Center)
        }
    }
}

@Composable private fun DeliveryChannelRow(label: String, description: String, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(22.dp), color = Color(0xFFFFF7F8), onClick = onClick) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Icon(if (label.equals("Zalo", true)) Icons.Outlined.Storefront else Icons.Outlined.Email, contentDescription = null, tint = RosePrimary)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black))
                Text(description, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = TextSecondary)
            }
        }
    }
}

@Composable private fun DeliveryMetricRow(pending: Int, reminded: Int, accepted: Int) {
    val ui = LocalAppLocale.current
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        SummaryStatCard(pending.toString(), ui.t("Waiting", "Chờ phản hồi"), Modifier.weight(1f))
        SummaryStatCard(reminded.toString(), ui.t("Sent", "Đã gửi"), Modifier.weight(1f))
        SummaryStatCard(accepted.toString(), ui.t("Accepted", "Đã nhận lời"), Modifier.weight(1f))
    }
}

@Composable private fun GuestDeliveryRow(guest: com.eventconcierge.app.data.Guest) {
    val ui = LocalAppLocale.current
    val (label, container, content) = when {
        guest.inviteChannels.isEmpty() -> Triple(ui.t("Not sent", "Chưa gửi"), Color(0xFFF2F3F3), TextSecondary)
        guest.status == GuestStatus.ReminderSent -> Triple(ui.t("Reminder sent", "Đã gửi nhắc lại"), RosePrimary.copy(alpha = 0.16f), RosePrimary)
        guest.status == GuestStatus.Accepted -> Triple(ui.t("Accepted", "Đã nhận lời"), guest.status.palette().container, guest.status.palette().content)
        guest.status == GuestStatus.Denied -> Triple(ui.t("Denied", "Từ chối"), guest.status.palette().container, guest.status.palette().content)
        else -> Triple(ui.t("Pending reply", "Chờ phản hồi"), GuestStatus.Pending.palette().container, GuestStatus.Pending.palette().content)
    }
    Surface(shape = RoundedCornerShape(22.dp), color = Color.White) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(CoralAccent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Email, contentDescription = null, tint = RosePrimary)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(guest.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black))
                Text(guest.email.ifBlank { guest.phone }, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            StatusBadge(label, container, content)
        }
    }
}

@Composable private fun SelectableGuestRow(guest: com.eventconcierge.app.data.Guest, selected: Boolean, onToggle: () -> Unit) {
    Surface(shape = RoundedCornerShape(22.dp), color = if (selected) CoralAccent.copy(alpha = 0.12f) else Color.White, onClick = onToggle) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(if (selected) RosePrimary else CoralAccent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.Email, contentDescription = null, tint = if (selected) Color.White else RosePrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(guest.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black))
                Text(guest.email.ifBlank { guest.phone }, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable private fun VenueSearchResultRow(venue: VenueLocation, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(22.dp), color = Color.White, onClick = onClick) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(CoralAccent.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Place, contentDescription = null, tint = RosePrimary)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(venue.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black))
                Text(venue.address, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = TextSecondary)
            }
        }
    }
}

@Composable private fun MiniVenueMapCard(
    venue: VenueLocation?,
    zoom: Int,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onMapClick: (Double, Double) -> Unit,
    onOpenFullScreen: (() -> Unit)? = null,
) {
    val ui = LocalAppLocale.current
    val center = LatLng(venue?.latitude ?: 10.7756, venue?.longitude ?: 106.7004)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(center, zoom.toFloat())
    }
    cameraPositionState.position = CameraPosition.fromLatLngZoom(center, zoom.toFloat())
    Box(modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(28.dp)).background(Brush.verticalGradient(listOf(Color(0xFFFCE7E9), Color(0xFFFFF6F7))))) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(isMyLocationEnabled = false),
            onMapClick = { latLng -> onMapClick(latLng.latitude, latLng.longitude) },
        ) {
            Marker(
                state = MarkerState(position = center),
                title = venue?.name ?: ui.t("Selected location", "Vị trí đã chọn"),
            )
        }
        Column(modifier = Modifier.align(Alignment.CenterEnd).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniCircleButton(Icons.Rounded.Add, onZoomIn)
            MiniCircleButton(Icons.Rounded.Remove, onZoomOut)
        }
        onOpenFullScreen?.let { openFullScreen ->
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(16.dp),
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.96f),
                onClick = openFullScreen,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Map, contentDescription = null, tint = RosePrimary)
                    Text(
                        text = ui.t("Open full map", "Mở bản đồ toàn màn hình"),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = RosePrimary,
                    )
                }
            }
        }
        venue?.let {
            Surface(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp), shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.95f)) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(it.name.ifBlank { ui.t("Pinned location", "Vị trí đã ghim") }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black))
                    Text(
                        buildString {
                            val detail = it.address.takeIf { address -> address.isNotBlank() && !isDuplicateVenueLine(it.name, address) }
                            append(detail ?: coordinateLabel(it.latitude, it.longitude))
                            append(" • Zoom $zoom")
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = TextSecondary,
                    )
                }
            }
        }
    }
}

private fun ensureVenueDisplayData(venue: VenueLocation, customLabel: String): VenueLocation {
    val normalizedCustomLabel = customLabel.trim()
    val fallbackName = normalizedCustomLabel.ifBlank {
        venue.name.takeIf { it.isNotBlank() && !looksLikeCoordinateLabel(it) } ?: "Pinned location"
    }
    val fallbackAddress = when {
        normalizedCustomLabel.isNotBlank() && (venue.address.isBlank() || looksLikeCoordinateLabel(venue.address)) -> ""
        venue.address.isBlank() -> ""
        else -> venue.address
    }
    return venue.copy(
        name = normalizedCustomLabel.ifBlank {
            venue.name.takeIf { it.isNotBlank() && !looksLikeCoordinateLabel(it) } ?: fallbackName
        },
        address = fallbackAddress,
        googleMapsUrl = venue.googleMapsUrl.ifBlank { "https://www.google.com/maps?q=${venue.latitude},${venue.longitude}" },
    )
}

private fun coordinateLabel(latitude: Double, longitude: Double): String =
    "Lat ${"%.5f".format(Locale.ENGLISH, latitude)}, Lng ${"%.5f".format(Locale.ENGLISH, longitude)}"

private fun looksLikeCoordinateLabel(value: String): Boolean =
    value.startsWith("Lat ", ignoreCase = true) || value.contains("Lng ", ignoreCase = true)

private fun hasLocationPermission(context: android.content.Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

private fun venueSuggestionKey(venue: VenueLocation): String {
    val normalizedName = normalizedVenueText(venue.name)
    val normalizedAddress = normalizedVenueText(venue.address)
    val primaryLabel = when {
        normalizedAddress.isBlank() -> normalizedName
        normalizedName.isBlank() -> normalizedAddress
        normalizedAddress.contains(normalizedName) -> normalizedAddress
        normalizedName.contains(normalizedAddress) -> normalizedName
        else -> "$normalizedName#$normalizedAddress"
    }
    return listOf(
        primaryLabel,
        "%.3f".format(Locale.ENGLISH, venue.latitude),
        "%.3f".format(Locale.ENGLISH, venue.longitude),
    ).joinToString("#")
}

private fun isDuplicateVenueLine(name: String, address: String): Boolean {
    val normalizedName = normalizedVenueText(name)
    val normalizedAddress = normalizedVenueText(address)
    return normalizedName.isNotBlank() &&
        normalizedAddress.isNotBlank() &&
        (normalizedName == normalizedAddress || normalizedAddress.contains(normalizedName))
}

private fun venueMatchesQuery(venue: VenueLocation, query: String): Boolean {
    val normalizedQuery = normalizedVenueText(query)
    if (normalizedQuery.isBlank()) return false
    val queryTokens = normalizedQuery.split(" ").filter { it.isNotBlank() }
    val name = normalizedVenueText(venue.name)
    val address = normalizedVenueText(venue.address)
    val words = (name.split(" ") + address.split(" ")).filter { it.isNotBlank() }
    if (name.startsWith(normalizedQuery) || address.startsWith(normalizedQuery)) return true
    if (queryTokens.isEmpty()) return false
    return queryTokens.all { queryToken ->
        words.any { word -> word.startsWith(queryToken) }
    }
}

private fun buildVisibleVenueSuggestions(
    query: String,
    suggestions: List<VenueLocation>,
    selectedVenue: VenueLocation?,
    limit: Int,
): List<VenueLocation> {
    val normalizedQuery = normalizedVenueText(query)
    if (normalizedQuery.isBlank()) return emptyList()

    return suggestions
        .asSequence()
        .filter { venue -> venueMatchesQuery(venue, normalizedQuery) }
        .filterNot { venue ->
            selectedVenue?.let { current ->
                venueSuggestionKey(current) == venueSuggestionKey(venue)
            } == true
        }
        .distinctBy { venue -> venueSuggestionKey(venue) }
        .sortedWith(
            compareBy<VenueLocation> { venue ->
                val normalizedName = normalizedVenueText(venue.name)
                val normalizedAddress = normalizedVenueText(venue.address)
                when {
                    normalizedName.startsWith(normalizedQuery) -> 0
                    normalizedAddress.startsWith(normalizedQuery) -> 1
                    venueMatchesQuery(venue, normalizedQuery) -> 2
                    else -> 4
                }
            }.thenBy { venue ->
                val normalizedName = normalizedVenueText(venue.name)
                if (normalizedName.isBlank()) Int.MAX_VALUE else normalizedName.length
            }
        )
        .take(limit)
        .toList()
}

private fun normalizedVenueText(value: String): String =
    Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
        .replace("đ", "d")
        .replace("Đ", "D")
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase(Locale.ENGLISH)

private fun eventVenueLine(
    event: Event,
    ui: com.eventconcierge.app.ui.localization.AppLocaleContext,
): String {
    val location = event.location ?: return ui.t("Venue pending", "Địa điểm đang chờ cập nhật")
    val address = location.address.takeIf { it.isNotBlank() && !isDuplicateVenueLine(location.name, it) }
    return listOfNotNull(
        location.name.takeIf { it.isNotBlank() },
        address,
    ).joinToString(", ").ifBlank {
        ui.t("Venue pending", "Địa điểm đang chờ cập nhật")
    }
}

@Composable private fun MiniCircleButton(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.95f), onClick = onClick, shadowElevation = 2.dp) {
        Box(modifier = Modifier.size(42.dp), contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = RosePrimary) }
    }
}

@Composable private fun FeedbackMetricRow(label: String, average: Double) {
    Surface(shape = RoundedCornerShape(22.dp), color = Color(0xFFFFF7F8)) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
            Text(String.format(Locale.ENGLISH, "%.1f / 5", average), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = RosePrimary)
        }
    }
}

@Composable
private fun AnonymousFeedbackResponseCard(
    index: Int,
    submittedAtLabel: String,
    overallAverage: Double,
    answers: List<com.eventconcierge.app.data.FeedbackMetric>,
) {
    val ui = LocalAppLocale.current
    Surface(shape = RoundedCornerShape(22.dp), color = Color.White) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = ui.t("Anonymous guest", "Khách ẩn danh") + " #$index",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                )
                Text(
                    text = String.format(Locale.ENGLISH, "%.1f / 5", overallAverage),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = RosePrimary,
                )
            }
            if (submittedAtLabel.isNotBlank()) {
                Text(
                    text = submittedAtLabel,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = TextSecondary,
                )
            }
            answers.forEach { answer ->
                FeedbackMetricRow(answer.label, answer.average)
            }
        }
    }
}

private fun formatTimeRange(startHour: String, startMinute: String, startMeridiem: String, endHour: String, endMinute: String, endMeridiem: String): String {
    fun normalize(hour: String, minute: String, meridiem: String): String {
        val safeHour = hour.ifBlank { "09" }.padStart(2, '0')
        val safeMinute = minute.ifBlank { "00" }.padStart(2, '0')
        return "$safeHour:$safeMinute $meridiem"
    }
    return "${normalize(startHour, startMinute, startMeridiem)} - ${normalize(endHour, endMinute, endMeridiem)}"
}

private fun exportEventReportPdf(
    context: android.content.Context,
    event: Event,
    vendorNames: List<String>,
    organizerName: String,
    organizerEmail: String,
    ui: com.eventconcierge.app.ui.localization.AppLocaleContext,
) {
    val document = PdfDocument()
    val titlePaint = Paint().apply {
        isAntiAlias = true
        textSize = 22f
        isFakeBoldText = true
    }
    val headingPaint = Paint().apply {
        isAntiAlias = true
        textSize = 15f
        isFakeBoldText = true
    }
    val bodyPaint = Paint().apply {
        isAntiAlias = true
        textSize = 11f
    }

    val pageWidth = 595
    val pageHeight = 842
    val margin = 40f
    val lineHeight = 18f
    var pageNumber = 1
    var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
    var canvas = page.canvas
    var y = margin

    fun newPage() {
        document.finishPage(page)
        pageNumber += 1
        page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        canvas = page.canvas
        y = margin
    }

    fun ensureSpace(lines: Int = 1) {
        if (y + (lineHeight * lines) > pageHeight - margin) newPage()
    }

    fun drawLine(text: String, paint: Paint = bodyPaint) {
        ensureSpace()
        canvas.drawText(text, margin, y, paint)
        y += lineHeight
    }

    fun drawParagraph(label: String, value: String) {
        ensureSpace(2)
        canvas.drawText(label, margin, y, headingPaint)
        y += lineHeight
        value.lines().forEach { line ->
            drawLine(line.ifBlank { "-" })
        }
        y += 6f
    }

    canvas.drawText(event.title, margin, y, titlePaint)
    y += 30f
    drawLine("${ui.t("Organizer", "Người tổ chức")}: ${organizerName.ifBlank { "Evento" }}")
    if (organizerEmail.isNotBlank()) {
        drawLine("${ui.t("Email", "Email")}: $organizerEmail")
    }
    drawLine("${ui.t("Status", "Trạng thái")}: ${event.status.name}")
    drawLine("${ui.t("Type", "Loại")}: ${event.type}")
    drawLine("${ui.t("Date", "Ngày")}: ${event.dateLabel}")
    drawLine("${ui.t("Time", "Giờ")}: ${event.timeLabel}")
    drawLine(
        "${ui.t("Venue", "Địa điểm")}: " +
            listOfNotNull(
                event.location?.name?.takeIf { it.isNotBlank() },
                event.location?.address?.takeIf { it.isNotBlank() },
            ).joinToString(", ").ifBlank { ui.t("Not set", "Chưa thiết lập") }
    )
    event.location?.googleMapsUrl?.takeIf { it.isNotBlank() }?.let {
        drawLine("Google Maps: $it")
    }
    y += 8f

    drawParagraph(ui.t("Description", "Mô tả"), event.description.ifBlank { ui.t("No description", "Không có mô tả") })
    drawParagraph(ui.t("Notes", "Ghi chú"), event.notes.ifBlank { ui.t("No notes", "Không có ghi chú") })

    drawParagraph(
        ui.t("Budget items", "Khoản chi"),
        if (event.budgetItems.isEmpty()) ui.t("No expenses recorded.", "Chưa có khoản chi nào.")
        else event.budgetItems.joinToString("\n") { item -> "- ${item.title}: ${ui.formatMoneyUsd(item.amount)}" },
    )

    drawParagraph(
        ui.t("Guests", "Khách mời"),
        if (event.guests.isEmpty()) ui.t("No guests added.", "Chưa có khách mời.")
        else event.guests.joinToString("\n") { guest -> "- ${guest.name} (${guest.status.name})" },
    )

    drawParagraph(
        ui.t("Timeline", "Lịch trình"),
        if (event.schedule.isEmpty()) ui.t("No tasks added.", "Chưa có công việc nào.")
        else event.schedule.joinToString("\n") { item -> "- ${item.time} • ${item.title}" },
    )

    drawParagraph(
        ui.t("Vendors", "Đối tác"),
        if (vendorNames.isEmpty()) ui.t("No vendors attached.", "Chưa gắn đối tác.")
        else vendorNames.joinToString("\n") { "- $it" },
    )

    document.finishPage(page)

    try {
        val directory = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            ?: File(context.filesDir, "documents").also { it.mkdirs() }
        if (!directory.exists()) directory.mkdirs()
        val safeName = Normalizer.normalize(event.title, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.ENGLISH)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
        val safeDate = runCatching {
            LocalDate.parse(event.dateLabel, DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH))
                .format(DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ENGLISH))
        }.getOrElse {
            event.dateLabel.replace("/", "-").replace(" ", "-")
        }
        val file = File(directory, "${safeName.ifBlank { "event-report" }}-$safeDate.pdf")
        FileOutputStream(file).use { output -> document.writeTo(output) }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${event.title} report")
            putExtra(Intent.EXTRA_TEXT, ui.t("Sharing the event report PDF.", "Đang chia sẻ tệp PDF báo cáo sự kiện."))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, ui.t("Share event report", "Chia sẻ báo cáo sự kiện"))
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    } catch (_: Exception) {
        Toast.makeText(
            context,
            ui.t("Could not export event report.", "Không thể xuất báo cáo sự kiện."),
            Toast.LENGTH_LONG,
        ).show()
    } finally {
        document.close()
    }
}
