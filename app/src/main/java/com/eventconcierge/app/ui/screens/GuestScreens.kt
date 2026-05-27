package com.eventconcierge.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.eventconcierge.app.data.AppState
import com.eventconcierge.app.data.Event
import com.eventconcierge.app.data.Guest
import com.eventconcierge.app.data.GuestStatus
import com.eventconcierge.app.data.palette
import com.eventconcierge.app.ui.components.EmptyState
import com.eventconcierge.app.ui.components.PrimaryButton
import com.eventconcierge.app.ui.components.SearchBar
import com.eventconcierge.app.ui.components.SecondaryButton
import com.eventconcierge.app.ui.components.StatusBadge
import com.eventconcierge.app.ui.theme.RosePrimary
import com.eventconcierge.app.ui.theme.SurfaceLow
import com.eventconcierge.app.ui.theme.TextPrimary
import com.eventconcierge.app.ui.theme.TextSecondary
import com.eventconcierge.app.util.CsvImportError
import com.eventconcierge.app.util.CsvImportResult
import com.eventconcierge.app.util.copyAssetToUri
import com.eventconcierge.app.util.parseGuestWorkbook
import com.eventconcierge.app.util.parseCsv
import com.eventconcierge.app.util.readWorkbookSheetsFromUri
import com.eventconcierge.app.util.readTabularTextFromUri
import com.eventconcierge.app.util.resolveCsvHeaderMap
import com.eventconcierge.app.util.supportedImportMimeTypes
import com.eventconcierge.app.util.workbookTemplateMimeType
import java.text.Normalizer
import java.util.Locale
import java.util.UUID

private data class ContactImportCandidate(
    val contactId: Long,
    val name: String,
    val email: String,
    val phone: String,
)

private data class GuestDraft(
    val id: String? = null,
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val status: GuestStatus = GuestStatus.Pending,
)

@Composable
fun GuestManagementScreen(
    state: AppState,
    event: Event,
    onBack: () -> Unit,
    onEditEvent: () -> Unit,
    onAddGuest: (Guest) -> Unit,
    onEditGuest: (Guest) -> Unit,
    onDeleteGuest: (String) -> Unit,
    onSendReminder: (Guest) -> Unit,
    onContinueToInvitations: () -> Unit,
) {
    val ui = com.eventconcierge.app.ui.localization.LocalAppLocale.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var selectedStatus by rememberSaveable { mutableStateOf("All") }
    var editorDraft by remember { mutableStateOf<GuestDraft?>(null) }
    var contactCandidates by remember { mutableStateOf<List<ContactImportCandidate>>(emptyList()) }
    var showContactPicker by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    val selectedGuestIds = remember { mutableStateListOf<String>() }
    val selectionMode = selectedGuestIds.isNotEmpty()
    val listState = rememberLazyListState()

    val excelImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            importGuestsFromWorkbook(
                context = context,
                uri = uri,
                existingGuests = event.guests,
                onAddGuest = onAddGuest,
            )
        }
    }

    val templateDownloadLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(workbookTemplateMimeType()),
    ) { uri ->
        if (uri != null) {
            val copied = copyAssetToUri(context, "templates/guest-import-template.xlsx", uri)
            Toast.makeText(
                context,
                if (copied) "Guest template downloaded." else "Unable to create guest template.",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            contactCandidates = loadGuestContactCandidates(context, event.guests)
            showContactPicker = true
        } else {
            Toast.makeText(context, "Contacts permission is required to import guests.", Toast.LENGTH_SHORT).show()
        }
    }

    val filteredGuests = remember(event.guests, query, selectedStatus) {
        event.guests
            .sortedBy { normalizeGuestLookup(it.name) }
            .filter { guest ->
                val matchesStatus = when (selectedStatus) {
                    "All" -> true
                    else -> guest.status.label == selectedStatus
                }
                val normalizedQuery = normalizeGuestLookup(query)
                val matchesQuery = normalizedQuery.isBlank() ||
                    normalizeGuestLookup(guest.name).contains(normalizedQuery) ||
                    normalizeGuestLookup(guest.email).contains(normalizedQuery) ||
                    normalizeGuestLookup(guest.phone).contains(normalizedQuery)
                matchesStatus && matchesQuery
            }
    }

    if (editorDraft != null) {
        GuestEditorDialog(
            initial = editorDraft!!,
            existingGuests = event.guests,
            onDismiss = { editorDraft = null },
            onSave = { draft ->
                val guest = draft.toGuest()
                if (draft.id == null) onAddGuest(guest) else onEditGuest(guest)
                editorDraft = null
            },
        )
    }

    if (showContactPicker) {
        GuestContactPickerDialog(
            candidates = contactCandidates,
            onDismiss = { showContactPicker = false },
            onImport = { selected ->
                importSelectedGuestContacts(
                    selected = selected,
                    existingGuests = event.guests,
                    onAddGuest = onAddGuest,
                )
                showContactPicker = false
                Toast.makeText(context, "Selected contacts imported.", Toast.LENGTH_SHORT).show()
            },
        )
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text(ui.t("Delete selected guests", "Xóa các khách mời đã chọn")) },
            text = { Text(ui.t("This will remove ${selectedGuestIds.size} guest(s) from the event.", "Thao tác này sẽ xóa ${selectedGuestIds.size} khách mời khỏi sự kiện.")) },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedGuestIds.toList().forEach(onDeleteGuest)
                        selectedGuestIds.clear()
                        showDeleteConfirmation = false
                    },
                ) { Text(ui.t("Delete", "Xóa"), color = RosePrimary, fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) { Text(ui.t("Cancel", "Hủy")) }
            },
        )
    }

    PinnedHeaderLazyScreen(
        title = ui.t("Guest List", "Danh sách khách mời"),
        subtitle = event.title,
        onBack = onBack,
        trailing = {
            if (selectionMode) {
                IconButton(onClick = { showDeleteConfirmation = true }) {
                    Icon(Icons.Rounded.Delete, contentDescription = ui.t("Delete selected guests", "Xóa các khách mời đã chọn"), tint = RosePrimary)
                }
            }
            IconButton(onClick = { editorDraft = GuestDraft() }) {
                Icon(Icons.Rounded.Add, contentDescription = ui.t("Add guest", "Thêm khách mời"), tint = RosePrimary)
            }
        },
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = ScreenBottomSafePadding + 80.dp),
    ) {
        item {
            SearchBar(
                value = query,
                onValueChange = { query = it },
                placeholder = ui.t("Search guest name, email, or phone", "Tìm tên, email hoặc số điện thoại khách mời"),
            )
        }
        item {
            CategoryFilterRow(
                selectedStatus = selectedStatus,
                onSelect = { selectedStatus = it },
            )
        }
        item {
            SectionCard(title = "Import guests") {
                Text(
                    text = ui.t(
                        "Add guests manually, import from Excel, or select people from phone contacts.",
                        "Thêm khách mời thủ công, nhập từ Excel hoặc chọn người từ danh bạ điện thoại."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    SecondaryButton(
                        text = ui.t("Import Excel", "Nhập từ Excel"),
                        onClick = { excelImportLauncher.launch(supportedImportMimeTypes()) },
                        modifier = Modifier.weight(1f),
                    )
                    SecondaryButton(
                        text = ui.t("Import contacts", "Nhập từ danh bạ"),
                        onClick = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                                PackageManager.PERMISSION_GRANTED
                            ) {
                                contactCandidates = loadGuestContactCandidates(context, event.guests)
                                showContactPicker = true
                            } else {
                                contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                    SecondaryButton(
                    text = ui.t("Download Excel template", "Tải mẫu Excel"),
                    onClick = { templateDownloadLauncher.launch("guest-import-template.xlsx") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (filteredGuests.isEmpty()) {
            item {
                EmptyState(
                    title = ui.t("No guests found", "Không tìm thấy khách mời"),
                    message = ui.t("Adjust your search or add guests to continue.", "Hãy điều chỉnh tìm kiếm hoặc thêm khách mời để tiếp tục."),
                )
            }
        } else {
            items(items = filteredGuests, key = { it.id }) { guest ->
                GuestRowCard(
                    guest = guest,
                    selected = guest.id in selectedGuestIds,
                    selectionMode = selectionMode,
                    onClick = {
                        if (selectionMode) {
                            toggleGuestSelection(selectedGuestIds, guest.id)
                        } else {
                            editorDraft = guest.toDraft()
                        }
                    },
                    onLongPress = {
                        if (guest.id !in selectedGuestIds) selectedGuestIds += guest.id
                    },
                    onSendReminder = { onSendReminder(guest) },
                )
            }
        }
        item {
            PrimaryButton(
                text = ui.t("Continue to invitations", "Tiếp tục đến lời mời"),
                onClick = onContinueToInvitations,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    LaunchedEffect(selectionMode) {
        if (!selectionMode) listState.scrollToItem(0)
    }
}

@Composable
private fun CategoryFilterRow(
    selectedStatus: String,
    onSelect: (String) -> Unit,
) {
    val ui = com.eventconcierge.app.ui.localization.LocalAppLocale.current
    val filters = listOf("All", "Pending", "Accepted", "Denied", "Reminder Sent")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        filters.forEach { filter ->
            FilterPill(
                label = when (filter) {
                    "All" -> ui.t("All", "Tất cả")
                    "Reminder Sent" -> ui.t("Reminder Sent", "Đã nhắc lại")
                    else -> ui.guestStatus(
                        when (filter) {
                            "Pending" -> GuestStatus.Pending
                            "Accepted" -> GuestStatus.Accepted
                            "Denied" -> GuestStatus.Denied
                            else -> GuestStatus.Pending
                        }
                    )
                },
                selected = selectedStatus == filter,
                onClick = { onSelect(filter) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GuestRowCard(
    guest: Guest,
    selected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onSendReminder: () -> Unit,
) {
    val ui = com.eventconcierge.app.ui.localization.LocalAppLocale.current
    val palette = guest.status.palette()
    Surface(
        modifier = Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = onLongPress,
        ),
        shape = RoundedCornerShape(30.dp),
        color = Color.White,
        tonalElevation = if (selected) 2.dp else 0.dp,
        shadowElevation = if (selected) 3.dp else 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selectionMode) {
                    Checkbox(checked = selected, onCheckedChange = { onClick() })
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(SurfaceLow, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = guest.name.take(2).uppercase(Locale.ENGLISH),
                            fontWeight = FontWeight.Black,
                            color = RosePrimary,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = guest.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (guest.email.isNotBlank()) Text(guest.email, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    if (guest.phone.isNotBlank()) Text(guest.phone, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                StatusBadge(
                    label = ui.guestStatus(guest.status),
                    container = palette.container,
                    content = palette.content,
                )
            }
            if (guest.status == GuestStatus.Pending || guest.status == GuestStatus.ReminderSent) {
                SecondaryButton(
                    text = if (guest.status == GuestStatus.ReminderSent) ui.t("Send again", "Gửi lại") else ui.t("Send reminder", "Gửi nhắc lại"),
                    onClick = onSendReminder,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun GuestEditorDialog(
    initial: GuestDraft,
    existingGuests: List<Guest>,
    onDismiss: () -> Unit,
    onSave: (GuestDraft) -> Unit,
) {
    val ui = com.eventconcierge.app.ui.localization.LocalAppLocale.current
    val focusManager = LocalFocusManager.current
    val draftKey = remember(initial) {
        listOf(
            initial.id.orEmpty(),
            initial.fullName,
            initial.email,
            initial.phone,
            initial.status.name,
        ).joinToString("|")
    }
    var fullNameField by remember(draftKey) {
        mutableStateOf(TextFieldValue(initial.fullName, TextRange(initial.fullName.length)))
    }
    var emailField by remember(draftKey) {
        mutableStateOf(TextFieldValue(initial.email, TextRange(initial.email.length)))
    }
    var phoneField by remember(draftKey) {
        mutableStateOf(TextFieldValue(initial.phone, TextRange(initial.phone.length)))
    }
    var status by remember(draftKey) { mutableStateOf(initial.status) }

    val normalizedDraft = GuestDraft(
        id = initial.id,
        fullName = normalizeGuestNameForSave(fullNameField.text),
        email = normalizeEmailForSave(emailField.text),
        phone = normalizePhoneForSave(phoneField.text),
        status = status,
    )
    val duplicateMessage = guestConflictMessage(normalizedDraft, existingGuests)
    val isValid = normalizedDraft.fullName.isNotBlank() &&
        (normalizedDraft.email.isNotBlank() || normalizedDraft.phone.isNotBlank()) &&
        duplicateMessage == null &&
        (normalizedDraft.email.isBlank() || isValidEmail(normalizedDraft.email)) &&
        (normalizedDraft.phone.isBlank() || isValidPhone(normalizedDraft.phone))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == null) ui.t("Add guest", "Thêm khách mời") else ui.t("Edit guest", "Chỉnh sửa khách mời"), fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = fullNameField,
                    onValueChange = { fullNameField = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(ui.t("Full name", "Họ và tên")) },
                    placeholder = { Text(ui.t("Enter full name", "Nhập họ và tên")) },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down) }
                    ),
                )
                OutlinedTextField(
                    value = emailField,
                    onValueChange = { emailField = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(ui.t("Email", "Email")) },
                    placeholder = { Text("name@example.com") },
                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down) }
                    ),
                )
                OutlinedTextField(
                    value = phoneField,
                    onValueChange = { phoneField = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(ui.t("Phone", "Số điện thoại")) },
                    placeholder = { Text("+84 912 345 678") },
                    leadingIcon = { Icon(Icons.Rounded.Call, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
                    ),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(GuestStatus.Pending, GuestStatus.Accepted, GuestStatus.Denied).forEach { candidate ->
                        FilterPill(
                            label = ui.guestStatus(candidate),
                            selected = status == candidate,
                            onClick = { status = candidate },
                        )
                    }
                }
                duplicateMessage?.let {
                    Text(it, color = RosePrimary, style = MaterialTheme.typography.bodySmall)
                }
                if (normalizedDraft.email.isNotBlank() && !isValidEmail(normalizedDraft.email)) {
                    Text(ui.t("Enter a valid email address.", "Hãy nhập địa chỉ email hợp lệ."), color = RosePrimary, style = MaterialTheme.typography.bodySmall)
                }
                if (normalizedDraft.phone.isNotBlank() && !isValidPhone(normalizedDraft.phone)) {
                    Text(ui.t("Enter a valid phone number.", "Hãy nhập số điện thoại hợp lệ."), color = RosePrimary, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(normalizedDraft) }, enabled = isValid) {
                Text(ui.t("Save", "Lưu"), color = RosePrimary, fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(ui.t("Cancel", "Hủy")) }
        },
    )
}

@Composable
private fun GuestContactPickerDialog(
    candidates: List<ContactImportCandidate>,
    onDismiss: () -> Unit,
    onImport: (List<ContactImportCandidate>) -> Unit,
) {
    val ui = com.eventconcierge.app.ui.localization.LocalAppLocale.current
    val selectedIds = remember { mutableStateListOf<Long>() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(ui.t("Import from contacts", "Nhập từ danh bạ"), fontWeight = FontWeight.Black) },
        text = {
            if (candidates.isEmpty()) {
                Text(ui.t("No importable contacts found.", "Không tìm thấy liên hệ nào có thể nhập."))
            } else {
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(candidates, key = { it.contactId }) { candidate ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = Color.White,
                            shape = RoundedCornerShape(20.dp),
                            onClick = {
                                if (candidate.contactId in selectedIds) selectedIds.remove(candidate.contactId)
                                else selectedIds.add(candidate.contactId)
                            },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = candidate.contactId in selectedIds,
                                    onCheckedChange = {
                                        if (candidate.contactId in selectedIds) selectedIds.remove(candidate.contactId)
                                        else selectedIds.add(candidate.contactId)
                                    },
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(candidate.name, fontWeight = FontWeight.Black)
                                    if (candidate.email.isNotBlank()) Text(candidate.email, color = TextSecondary)
                                    if (candidate.phone.isNotBlank()) Text(candidate.phone, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onImport(candidates.filter { it.contactId in selectedIds }) },
                enabled = selectedIds.isNotEmpty(),
            ) { Text(ui.t("Import", "Nhập"), color = RosePrimary, fontWeight = FontWeight.Black) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(ui.t("Cancel", "Hủy")) }
        },
    )
}

private fun importGuestsFromWorkbook(
    context: Context,
    uri: android.net.Uri,
    existingGuests: List<Guest>,
    onAddGuest: (Guest) -> Unit,
) {
    val workbookResult = readWorkbookSheetsFromUri(context, uri)
        .mapCatching(::parseGuestWorkbook)
        .mapCatching { it.getOrThrow() }
    val result = workbookResult.fold(
        onSuccess = { guests -> validateImportedGuests(guests, existingGuests) },
        onFailure = {
            readTabularTextFromUri(context, uri).fold(
                onSuccess = { source -> parseGuestsFromTabularText(source.text, existingGuests) },
                onFailure = { error -> CsvImportResult(emptyList(), listOf(CsvImportError(0, error.message ?: "Import failed."))) },
            )
        },
    )
    result.items.forEach(onAddGuest)
    showGuestImportToast(context, result)
}

private fun importSelectedGuestContacts(
    selected: List<ContactImportCandidate>,
    existingGuests: List<Guest>,
    onAddGuest: (Guest) -> Unit,
) {
    val seenKeys = existingGuests.flatMap(::guestLookupKeys).toMutableSet()
    selected.forEach { candidate ->
        val draft = GuestDraft(
            fullName = normalizeGuestNameForSave(candidate.name),
            email = normalizeEmailForSave(candidate.email),
            phone = normalizePhoneForSave(candidate.phone),
            status = GuestStatus.Pending,
        )
        val guest = draft.toGuest()
        if (guestLookupKeys(guest).any { it in seenKeys }) return@forEach
        onAddGuest(guest)
        seenKeys += guestLookupKeys(guest)
    }
}

private fun parseGuestsFromTabularText(
    text: String,
    existingGuests: List<Guest>,
): CsvImportResult<Guest> {
    val rows = parseCsv(text)
    if (rows.isEmpty()) return CsvImportResult(emptyList(), listOf(CsvImportError(0, "The selected file is empty.")))
    val aliases = mapOf(
        "name" to setOf("fullname", "full_name", "name"),
        "email" to setOf("email", "emailaddress"),
        "phone" to setOf("phone", "phonenumber", "mobile"),
        "status" to setOf("status", "rsvp", "gueststatus"),
    )
    val headerMap = resolveCsvHeaderMap(rows.first(), aliases)
    val dataRows = if (headerMap != null) rows.drop(1) else rows
    val errors = mutableListOf<CsvImportError>()
    val imported = mutableListOf<Guest>()
    val seen = existingGuests.flatMap(::guestLookupKeys).toMutableSet()

    dataRows.forEachIndexed { index, row ->
        val lineNumber = index + if (headerMap != null) 2 else 1
        val draft = GuestDraft(
            fullName = normalizeGuestNameForSave(row.valueAt(headerMap?.get("name") ?: 0)),
            email = normalizeEmailForSave(row.valueAt(headerMap?.get("email") ?: 1)),
            phone = normalizePhoneForSave(row.valueAt(headerMap?.get("phone") ?: 2)),
            status = parseGuestStatus(row.valueAt(headerMap?.get("status") ?: 3)),
        )
        if (draft.fullName.isBlank()) {
            errors += CsvImportError(lineNumber, "Full name is required.")
            return@forEachIndexed
        }
        if (draft.email.isBlank() && draft.phone.isBlank()) {
            errors += CsvImportError(lineNumber, "Email or phone is required.")
            return@forEachIndexed
        }
        if (draft.email.isNotBlank() && !isValidEmail(draft.email)) {
            errors += CsvImportError(lineNumber, "Invalid email format.")
            return@forEachIndexed
        }
        if (draft.phone.isNotBlank() && !isValidPhone(draft.phone)) {
            errors += CsvImportError(lineNumber, "Invalid phone format.")
            return@forEachIndexed
        }
        val guest = draft.toGuest()
        val lookupKeys = guestLookupKeys(guest)
        if (lookupKeys.any { it in seen }) {
            errors += CsvImportError(lineNumber, "Guest already exists.")
            return@forEachIndexed
        }
        imported += guest
        seen += lookupKeys
    }

    return CsvImportResult(imported, errors)
}

private fun validateImportedGuests(
    guests: List<Guest>,
    existingGuests: List<Guest>,
): CsvImportResult<Guest> {
    val errors = mutableListOf<CsvImportError>()
    val imported = mutableListOf<Guest>()
    val seen = existingGuests.flatMap(::guestLookupKeys).toMutableSet()

    guests.forEachIndexed { index, guest ->
        val lineNumber = index + 2
        if (guest.name.isBlank()) {
            errors += CsvImportError(lineNumber, "Full name is required.")
            return@forEachIndexed
        }
        if (guest.email.isBlank() && guest.phone.isBlank()) {
            errors += CsvImportError(lineNumber, "Email or phone is required.")
            return@forEachIndexed
        }
        if (guest.email.isNotBlank() && !isValidEmail(guest.email)) {
            errors += CsvImportError(lineNumber, "Invalid email format.")
            return@forEachIndexed
        }
        if (guest.phone.isNotBlank() && !isValidPhone(guest.phone)) {
            errors += CsvImportError(lineNumber, "Invalid phone format.")
            return@forEachIndexed
        }
        val lookupKeys = guestLookupKeys(guest)
        if (lookupKeys.any { it in seen }) {
            errors += CsvImportError(lineNumber, "Guest already exists.")
            return@forEachIndexed
        }
        imported += guest
        seen += lookupKeys
    }

    return CsvImportResult(imported, errors)
}

private fun showGuestImportToast(context: Context, result: CsvImportResult<Guest>) {
    val message = when {
        result.items.isNotEmpty() && result.errors.isEmpty() -> "Imported ${result.items.size} guest(s)."
        result.items.isNotEmpty() -> "Imported ${result.items.size} guest(s). ${result.errors.size} row(s) skipped."
        result.errors.isNotEmpty() -> result.errors.first().message
        else -> "No guests were imported."
    }
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}

private fun loadGuestContactCandidates(
    context: Context,
    existingGuests: List<Guest>,
): List<ContactImportCandidate> {
    data class Builder(
        val id: Long,
        var name: String = "",
        var email: String = "",
        var phone: String = "",
    )

    val builders = linkedMapOf<Long, Builder>()
    val seen = existingGuests.flatMap(::guestLookupKeys).toSet()

    context.contentResolver.query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
        ),
        null,
        null,
        "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
    )?.use { cursor ->
        while (cursor.moveToNext()) {
            val id = cursor.getLong(0)
            val builder = builders.getOrPut(id) { Builder(id) }
            builder.name = cursor.getString(1).orEmpty()
            if (builder.phone.isBlank()) builder.phone = normalizePhoneForSave(cursor.getString(2).orEmpty())
        }
    }

    context.contentResolver.query(
        ContactsContract.CommonDataKinds.Email.CONTENT_URI,
        arrayOf(
            ContactsContract.CommonDataKinds.Email.CONTACT_ID,
            ContactsContract.CommonDataKinds.Email.ADDRESS,
        ),
        null,
        null,
        null,
    )?.use { cursor ->
        while (cursor.moveToNext()) {
            val id = cursor.getLong(0)
            val builder = builders.getOrPut(id) { Builder(id) }
            if (builder.email.isBlank()) builder.email = normalizeEmailForSave(cursor.getString(1).orEmpty())
        }
    }

    return builders.values
        .mapNotNull { builder ->
            val candidate = ContactImportCandidate(
                contactId = builder.id,
                name = normalizeGuestNameForSave(builder.name),
                email = builder.email,
                phone = builder.phone,
            )
            candidate.takeIf { candidate.name.isNotBlank() && guestLookupKeys(candidate.toGuest()).none { it in seen } }
        }
        .sortedBy { normalizeGuestLookup(it.name) }
}

private fun ContactImportCandidate.toGuest(): Guest =
    GuestDraft(
        fullName = name,
        email = email,
        phone = phone,
        status = GuestStatus.Pending,
    ).toGuest()

private fun GuestDraft.toGuest(): Guest =
    Guest(
        id = id ?: UUID.randomUUID().toString(),
        name = fullName,
        email = email,
        phone = phone,
        zaloId = null,
        status = status,
        inviteChannels = emptyList(),
        category = "Guest",
    )

private fun Guest.toDraft(): GuestDraft =
    GuestDraft(
        id = id,
        fullName = name,
        email = email,
        phone = phone,
        status = status,
    )

private fun guestConflictMessage(draft: GuestDraft, existingGuests: List<Guest>): String? {
    val currentId = draft.id
    return existingGuests
        .firstOrNull { guest ->
            guest.id != currentId && guestLookupKeys(guest).intersect(guestLookupKeys(draft.toGuest()).toSet()).isNotEmpty()
        }
        ?.let { existing ->
            "A guest with the same name, email, or phone already exists: ${existing.name}"
        }
}

private fun guestLookupKeys(guest: Guest): List<String> = buildList {
    if (guest.name.isNotBlank()) add("name:${normalizeGuestLookup(guest.name)}")
    if (guest.email.isNotBlank()) add("email:${normalizeGuestLookup(guest.email)}")
    if (guest.phone.isNotBlank()) add("phone:${normalizeGuestLookup(guest.phone)}")
}

private fun normalizeGuestLookup(value: String): String =
    Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace("đ", "d")
        .replace("Đ", "D")
        .lowercase(Locale.ENGLISH)

private fun normalizeGuestNameForSave(value: String): String =
    value.trim()
        .replace(Regex("\\s+"), " ")
        .split(' ')
        .filter { it.isNotBlank() }
        .joinToString(" ") { token ->
            token.lowercase(Locale.getDefault()).replaceFirstChar { character ->
                if (character.isLowerCase()) character.titlecase(Locale.getDefault()) else character.toString()
            }
        }

private fun normalizeEmailForSave(value: String): String =
    value.trim().lowercase(Locale.ENGLISH)

private fun normalizePhoneForSave(value: String): String {
    val trimmed = value.trim()
    val startsWithPlus = trimmed.startsWith("+")
    val digits = trimmed.filter { it.isDigit() }
    return buildString {
        if (startsWithPlus) append('+')
        append(digits)
    }
}

private fun isValidEmail(value: String): Boolean =
    android.util.Patterns.EMAIL_ADDRESS.matcher(value).matches()

private fun isValidPhone(value: String): Boolean =
    value.length in 9..15 && value.count { it.isDigit() } >= 9

private fun parseGuestStatus(value: String): GuestStatus = when (value.trim().lowercase(Locale.ENGLISH)) {
    "accepted" -> GuestStatus.Accepted
    "denied" -> GuestStatus.Denied
    "reminder sent", "remindersent" -> GuestStatus.ReminderSent
    else -> GuestStatus.Pending
}

private fun List<String>.valueAt(index: Int): String = getOrElse(index) { "" }.trim()

private fun toggleGuestSelection(selectedGuestIds: MutableList<String>, guestId: String) {
    if (guestId in selectedGuestIds) selectedGuestIds.remove(guestId) else selectedGuestIds.add(guestId)
}
