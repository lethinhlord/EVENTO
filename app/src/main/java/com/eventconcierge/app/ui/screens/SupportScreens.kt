@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package com.eventconcierge.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.eventconcierge.app.data.AppNotification
import com.eventconcierge.app.data.AppState
import com.eventconcierge.app.data.Event
import com.eventconcierge.app.data.User
import com.eventconcierge.app.data.UserGender
import com.eventconcierge.app.data.Vendor
import com.eventconcierge.app.data.VendorCategory
import com.eventconcierge.app.ui.components.MockupAssetImage
import com.eventconcierge.app.ui.components.PrimaryButton
import com.eventconcierge.app.ui.components.ProfileAvatar
import com.eventconcierge.app.ui.components.SearchBar
import com.eventconcierge.app.ui.components.SecondaryButton
import com.eventconcierge.app.ui.components.StatusBadge
import com.eventconcierge.app.ui.localization.AppLanguage
import com.eventconcierge.app.ui.localization.CurrencyUnit
import com.eventconcierge.app.ui.localization.LocalAppLocale
import com.eventconcierge.app.ui.theme.CoralAccent
import com.eventconcierge.app.ui.theme.RosePrimary
import com.eventconcierge.app.ui.theme.TextPrimary
import com.eventconcierge.app.ui.theme.TextSecondary
import java.util.UUID

@Composable
fun VendorListScreen(
    state: AppState,
    onBack: (() -> Unit)? = null,
    onOpenVendor: (String) -> Unit,
    onCreateVendor: (Vendor) -> Unit,
) {
    // Module Nhà cung cấp: danh sách dạng card, tìm kiếm/lọc theo category và tạo vendor dùng lại cho nhiều sự kiện.
    val ui = LocalAppLocale.current
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<VendorCategory?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filteredVendors = state.vendors.filter { vendor ->
        val matchesQuery = query.isBlank() ||
            vendor.name.contains(query, true) ||
            vendor.description.contains(query, true) ||
            vendor.contact.contains(query, true) ||
            vendor.address.contains(query, true)
        val matchesCategory = selectedCategory == null || vendor.category == selectedCategory
        matchesQuery && matchesCategory
    }

    if (showCreateDialog) {
        VendorEditorDialog(
            vendor = null,
            existingVendors = state.vendors,
            onDismiss = { showCreateDialog = false },
            onSave = {
                onCreateVendor(it)
                showCreateDialog = false
            },
        )
    }

    PinnedHeaderLazyScreen(
        title = ui.t("Vendors", "Äá»‘i tĂ¡c"),
        subtitle = ui.t(
            "Shortlist services, compare pricing, and keep every partner in sync.",
            "RĂºt gá»n danh sĂ¡ch nhĂ  cung cáº¥p, so sĂ¡nh chi phĂ­ vĂ  giá»¯ má»i Ä‘á»‘i tĂ¡c Ä‘á»“ng bá»™."
        ),
        onBack = onBack,
        contentPadding = PaddingValues(bottom = ScreenBottomSafePadding),
    ) {
        item {
            SearchBar(
                value = query,
                onValueChange = { query = it },
                placeholder = ui.t("Search vendors", "TĂ¬m Ä‘á»‘i tĂ¡c"),
            )
        }
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text(ui.t("All", "Tất cả")) },
                )
                VendorCategory.entries.forEach { option ->
                    FilterChip(
                        selected = selectedCategory == option,
                        onClick = { selectedCategory = option },
                        label = { Text(ui.vendorCategory(option)) },
                    )
                }
            }
        }
        item {
            PrimaryButton(
                text = ui.t("Add vendor", "Thêm đối tác"),
                onClick = { showCreateDialog = true },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (filteredVendors.isEmpty()) {
            item {
                SectionCard(title = ui.t("No vendors yet", "Chưa có đối tác")) {
                    Text(
                        text = ui.t(
                            "Create your first partner entry to start attaching vendors to events.",
                            "Tạo đối tác đầu tiên để bắt đầu gắn nhà cung cấp cho sự kiện."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }
        } else {
            items(filteredVendors, key = { it.id }) { vendor ->
                VendorListItemCard(vendor = vendor, onClick = { onOpenVendor(vendor.id) })
            }
        }
    }
}

@Composable
fun VendorDetailScreen(
    vendor: Vendor?,
    existingVendors: List<Vendor>,
    onBack: () -> Unit,
    onUpdateVendor: (Vendor) -> Unit,
    onSaveDraft: (Vendor) -> Unit,
    onDiscardDraft: (String) -> Unit,
) {
    // Tính năng Chi tiết nhà cung cấp: quản lý thông tin liên hệ, chi phí, ghi chú và trạng thái xác nhận.
    val ui = LocalAppLocale.current
    if (vendor == null) {
        PinnedHeaderScrollScreen(
            title = ui.t("Vendor Detail", "Chi tiết đối tác"),
            subtitle = ui.t("Vendor not found", "Không tìm thấy đối tác"),
            onBack = onBack,
        ) {
            SectionCard(title = ui.t("Unavailable vendor", "Đối tác không tồn tại")) {
                Text(ui.t("This vendor entry is no longer available.", "Mục đối tác này hiện không còn tồn tại."), color = TextSecondary)
            }
        }
        return
    }

    var showEditDialog by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    if (showEditDialog) {
        VendorEditorDialog(
            vendor = vendor,
            existingVendors = existingVendors,
            onDismiss = { showEditDialog = false },
            onSave = {
                onSaveDraft(it)
                onUpdateVendor(it)
                showEditDialog = false
            },
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(ui.t("Discard changes", "Hủy thay đổi")) },
            text = { Text(ui.t("Restore the last saved vendor information and remove the current draft?", "Khôi phục thông tin đối tác đã lưu gần nhất và xóa bản nháp hiện tại?")) },
            confirmButton = {
                TextButton(onClick = {
                    onDiscardDraft(vendor.id)
                    showDiscardDialog = false
                }) { Text(ui.t("Discard", "Hủy bản nháp")) }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text(ui.t("Cancel", "ÄĂ³ng")) }
            },
        )
    }

    PinnedHeaderScrollScreen(
        title = vendor.name,
        subtitle = ui.vendorCategory(vendor.category),
        onBack = onBack,
        trailing = {
            IconButton(onClick = { showEditDialog = true }) {
                Icon(Icons.Outlined.Edit, contentDescription = null, tint = RosePrimary)
            }
        },
    ) {
        Card(
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatusBadge(
                        label = ui.vendorCategory(vendor.category),
                        container = RosePrimary.copy(alpha = 0.12f),
                        content = RosePrimary,
                    )
                    Text(
                        text = vendor.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = vendor.tagline.ifBlank { vendor.description.ifBlank { ui.t("Trusted event partner", "Đối tác đáng tin cậy cho sự kiện") } },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                VendorInfoRow(
                    ui.t("Service estimate", "Khoảng giá dịch vụ"),
                    vendor.priceEstimate.ifBlank { ui.t("Contact vendor for pricing", "Liên hệ đối tác để nhận báo giá") },
                )
            }
        }

        SectionCard(title = ui.t("Contact details", "Thông tin liên hệ")) {
            VendorInfoRow(ui.t("Primary contact", "Người liên hệ"), vendor.contact.ifBlank { ui.t("Not provided", "Chưa cung cấp") })
            VendorInfoRow(ui.t("Phone number", "Số điện thoại"), vendor.phone.ifBlank { ui.t("Not provided", "Chưa cung cấp") })
            VendorInfoRow(ui.t("Email", "Email"), vendor.email.ifBlank { ui.t("Not provided", "Chưa cung cấp") })
            VendorInfoRow(ui.t("Website", "Trang web"), vendor.websiteUrl.ifBlank { ui.t("Not provided", "Chưa cung cấp") })
        }

        SectionCard(title = ui.t("Logistics", "Thông tin hậu cần")) {
            VendorInfoRow(ui.t("Studio address", "Địa chỉ"), vendor.studioAddress.ifBlank { vendor.address.ifBlank { ui.t("Not provided", "Chưa cung cấp") } })
            VendorInfoRow(ui.t("Negotiation status", "Trạng thái làm việc"), ui.t(vendor.negotiationStatus.label, vendor.negotiationStatus.label))
        }

        if (vendor.coordinatorNotes.isNotBlank() || vendor.note.isNotBlank()) {
            SectionCard(title = ui.t("Coordinator notes", "Ghi chú điều phối")) {
                Text(vendor.coordinatorNotes.ifBlank { vendor.note }, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }

        PrimaryButton(
            text = ui.t("Update vendor", "Cáº­p nháº­t Ä‘á»‘i tĂ¡c"),
            onClick = { showEditDialog = true },
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryButton(
            text = ui.t("Discard draft", "Hủy bản nháp"),
            onClick = { showDiscardDialog = true },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun NotificationCenterScreen(
    state: AppState,
    onBack: (() -> Unit)?,
    onMarkRead: (String) -> Unit,
) {
    val ui = LocalAppLocale.current
    val unread = state.notifications.count { !it.read }

    PinnedHeaderLazyScreen(
        title = ui.t("Messages", "Tin nhắn"),
        subtitle = ui.t(
            "Track invitation delivery, reminders, and guest responses.",
            "Theo dõi trạng thái gửi lời mời, lời nhắc và phản hồi của khách mời."
        ),
        onBack = onBack,
        contentPadding = PaddingValues(bottom = ScreenBottomSafePadding),
    ) {
        item { MessageHeroCard(total = state.notifications.size, unread = unread) }
        if (state.notifications.isEmpty()) {
            item {
                SectionCard(title = ui.t("Inbox is clear", "Hộp thư đang trống")) {
                    Text(
                        text = ui.t(
                            "New RSVP changes and invitation updates will appear here.",
                            "Các thay đổi RSVP và cập nhật gửi lời mời sẽ xuất hiện tại đây."
                        ),
                        color = TextSecondary,
                    )
                }
            }
        } else {
            items(state.notifications, key = { it.id }) { notification ->
                NotificationCard(notification = notification, onMarkRead = { onMarkRead(notification.id) })
            }
        }
    }
}

@Composable
fun ProfileSettingsScreen(
    state: AppState,
    language: AppLanguage,
    currencyUnit: CurrencyUnit,
    onBack: () -> Unit,
    onRunSync: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenVendors: () -> Unit,
    onLogout: () -> Unit,
    onChangeLanguage: (AppLanguage) -> Unit,
    onChangeCurrency: (CurrencyUnit) -> Unit,
    onUpdateProfile: (String, String, String, UserGender, String, String) -> Unit,
    onChangePassword: (String, String) -> String,
) {
    val ui = LocalAppLocale.current
    val user = state.currentUser
    var showEditDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var passwordMessage by rememberSaveable { mutableStateOf<String?>(null) }

    if (showEditDialog) {
        ProfileEditorDialog(
            user = user,
            onDismiss = { showEditDialog = false },
            onSave = { name, role, gender, dob, phone ->
                onUpdateProfile(name, user.email, role, gender, dob, phone)
                showEditDialog = false
            },
        )
    }

    if (showPasswordDialog) {
        PasswordEditorDialog(
            onDismiss = { showPasswordDialog = false },
            onSave = { currentPassword, newPassword ->
                passwordMessage = onChangePassword(currentPassword, newPassword)
                showPasswordDialog = false
            },
        )
    }

    PinnedHeaderScrollScreen(
        title = ui.t("Profile", "Hồ sơ"),
        subtitle = "",
        onBack = onBack,
        trailing = {
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Outlined.Settings, contentDescription = null, tint = RosePrimary)
            }
        },
    ) {
        Card(shape = RoundedCornerShape(32.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Box(
                        modifier = Modifier
                            .size(130.dp)
                            .clip(CircleShape)
                            .background(Color(0x33FF7387))
                            .padding(4.dp),
                    ) {
                        ProfileAvatar(user = user, modifier = Modifier.fillMaxSize())
                    }
                    Surface(
                        modifier = Modifier.size(36.dp),
                        shape = CircleShape,
                        color = RosePrimary,
                        onClick = { showEditDialog = true },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Text(user.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                Text(
                    user.role.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary,
                )
            }
        }

        Text(
            text = ui.t("Personal Information", "Thông tin cá nhân"),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(top = 8.dp),
        )
        ProfileInfoCard(ui.t("Full name", "Họ và tên"), user.name) { showEditDialog = true }
        ProfileInfoCard(ui.t("Email", "Email"), user.email) { showEditDialog = true }
        ProfileInfoCard(ui.t("Date of birth", "Ngày sinh"), user.dob) { showEditDialog = true }
        ProfileInfoCard(ui.t("Phone number", "Số điện thoại"), user.phoneNumber) { showEditDialog = true }

        Text(
            text = ui.t("App Settings", "Cài đặt ứng dụng"),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(top = 6.dp),
        )
        LanguageCard(language = language, onChangeLanguage = onChangeLanguage)
        CurrencyCard(currencyUnit = currencyUnit, onChangeCurrency = onChangeCurrency)

        Text(
            text = ui.t("Account", "Tài khoản"),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(top = 6.dp),
        )
        AccountActionCard(
            title = ui.t("Change Password", "Đổi mật khẩu"),
            icon = Icons.Outlined.Lock,
            onClick = { showPasswordDialog = true },
        )
        AccountActionCard(
            title = ui.t("Notification Settings", "Cài đặt thông báo"),
            icon = Icons.Outlined.NotificationsNone,
            onClick = onOpenSettings,
        )

        passwordMessage?.let {
            Text(text = it, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(999.dp),
            color = Color(0xFFE4E7E7),
            onClick = onLogout,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = Color(0xFFB31B25))
                Text(
                    text = ui.t("Logout", "Đăng xuất"),
                    modifier = Modifier.padding(start = 8.dp),
                    color = Color(0xFFB31B25),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}

@Composable
fun SettingsScreen(
    state: AppState,
    language: AppLanguage,
    currencyUnit: CurrencyUnit,
    onBack: () -> Unit,
    onRunSync: () -> Unit,
    onChangeLanguage: (AppLanguage) -> Unit,
    onChangeCurrency: (CurrencyUnit) -> Unit,
) {
    val ui = LocalAppLocale.current
    val unresolvedConflicts = state.syncOverview.conflicts.filter { !it.resolved }
    val budgetWarnings = state.events.filter { event ->
        val spent = event.budgetItems.sumOf { it.amount }
        event.budgetGoal > 0.0 && spent > event.budgetGoal
    }

    PinnedHeaderScrollScreen(
        title = ui.t("Settings", "Cài đặt"),
        subtitle = ui.t("Language, sync, and workspace controls.", "Ngôn ngữ, đồng bộ và điều khiển không gian làm việc."),
        onBack = onBack,
    ) {
        SectionCard(title = ui.t("Language", "Ngôn ngữ")) {
            LanguageCard(language = language, onChangeLanguage = onChangeLanguage)
        }
        SectionCard(title = ui.t("Currency", "Tiền tệ")) {
            CurrencyCard(currencyUnit = currencyUnit, onChangeCurrency = onChangeCurrency)
        }
        SectionCard(title = ui.t("Sync Engine", "Bộ máy đồng bộ")) {
            SettingsMetricRow(ui.t("Device", "Thiết bị"), state.syncOverview.deviceId)
            SettingsMetricRow(ui.t("Last sync", "Lần đồng bộ cuối"), state.syncOverview.lastSyncAt)
            SettingsMetricRow(ui.t("Pending actions", "Tác vụ chờ"), state.syncOverview.pendingActions.size.toString())
            PrimaryButton(
                text = ui.t("Run sync now", "Đồng bộ ngay"),
                onClick = onRunSync,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        SectionCard(title = ui.t("Attention needed", "Cần chú ý")) {
            if (unresolvedConflicts.isEmpty() && budgetWarnings.isEmpty()) {
                Text(ui.t("Everything looks healthy right now.", "Hiện chưa có cảnh báo nào cần xử lý."), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    budgetWarnings.forEach { event ->
                        Text(ui.t("Budget exceeded: ${event.title}", "Vượt ngân sách: ${event.title}"), style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                    unresolvedConflicts.forEach { conflict ->
                        Text(ui.t("Sync conflict: ${conflict.entityId}", "Xung đột đồng bộ: ${conflict.entityId}"), style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun VendorHeroSummary(vendorCount: Int) {
    val ui = LocalAppLocale.current
    Card(shape = RoundedCornerShape(32.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                text = ui.t("Vendor workspace", "Không gian đối tác"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary,
            )
            Text(
                text = ui.t("Choose vendors to reuse or add new partners for each event.", "Chọn đối tác có sẵn để dùng lại hoặc thêm mới cho từng sự kiện."),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = TextSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                VendorSummaryMetric(vendorCount.toString(), ui.t("Available", "Sẵn có"))
                VendorSummaryMetric(VendorCategory.entries.size.toString(), ui.t("Categories", "Danh mục"))
            }
        }
    }
}

@Composable
private fun VendorSummaryMetric(value: String, label: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
        Text(label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = TextSecondary)
    }
}

@Composable
private fun VendorListItemCard(vendor: Vendor, onClick: () -> Unit) {
    val ui = LocalAppLocale.current
    Card(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusBadge(
                        label = ui.vendorCategory(vendor.category),
                        container = RosePrimary.copy(alpha = 0.12f),
                        content = RosePrimary,
                    )
                    Text(
                        text = vendor.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                    )
                }
            }
            VendorInfoRow(ui.t("Contact", "Liên hệ"), vendor.contact.ifBlank { ui.t("Not provided", "Chưa cung cấp") })
            VendorInfoRow(ui.t("Address", "Địa chỉ"), vendor.address.ifBlank { ui.t("Not provided", "Chưa cung cấp") })
            VendorInfoRow(ui.t("Phone", "Điện thoại"), vendor.phone.ifBlank { ui.t("Not provided", "Chưa cung cấp") })
            if (vendor.description.isNotBlank()) {
                Text(
                    vendor.description,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = ui.t("Details >", "Chi tiết >"),
                style = MaterialTheme.typography.labelLarge,
                color = RosePrimary,
            )
        }
    }
}

@Composable
private fun VendorMetricRow(title: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
    }
}

@Composable
private fun VendorInfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = TextSecondary,
        )
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = TextPrimary)
    }
}

@Composable
private fun MessageHeroCard(total: Int, unread: Int) {
    val ui = LocalAppLocale.current
    Card(shape = RoundedCornerShape(32.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                MockupAssetImage(
                    baseName = "messages_header",
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC28141F)))),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(ui.t("Delivery inbox", "Hộp thư giao nhận"), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.86f))
                    Text(
                        text = ui.t("$unread unread message updates", "$unread cập nhật chưa đọc"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                MessageMetricCard(ui.t("Total", "Tổng"), total.toString(), Modifier.weight(1f))
                MessageMetricCard(ui.t("Unread", "Chưa đọc"), unread.toString(), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MessageMetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF5F7))) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = RosePrimary)
        }
    }
}

@Composable
private fun NotificationCard(notification: AppNotification, onMarkRead: () -> Unit) {
    val ui = LocalAppLocale.current
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = if (notification.read) Color.White else Color(0xFFFFF5F7)),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(notification.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                Text(notification.timeLabel, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Text(notification.body, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            if (!notification.read) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(
                        label = ui.t("Unread", "Chưa đọc"),
                        container = CoralAccent.copy(alpha = 0.18f),
                        content = RosePrimary,
                    )
                    Text(
                        text = ui.t("Mark as read", "Đánh dấu đã đọc"),
                        modifier = Modifier.clickable(onClick = onMarkRead),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = RosePrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileInfoCard(label: String, value: String, onClick: () -> Unit) {
    Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFF2F3F3))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = TextSecondary)
                Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = TextPrimary)
            }
            IconButton(onClick = onClick) {
                Icon(Icons.Outlined.Edit, contentDescription = null, tint = CoralAccent)
            }
        }
    }
}

@Composable
private fun LanguageCard(language: AppLanguage, onChangeLanguage: (AppLanguage) -> Unit) {
    val ui = LocalAppLocale.current
    Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFF2F3F3))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(Icons.Outlined.Language, contentDescription = null, tint = RosePrimary)
            Text(ui.t("Language", "Ngôn ngữ"), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Surface(shape = RoundedCornerShape(999.dp), color = Color(0xFFDADDDD)) {
                Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    LanguagePill("English", language == AppLanguage.English) { onChangeLanguage(AppLanguage.English) }
                    LanguagePill("Tiếng Việt", language == AppLanguage.Vietnamese) { onChangeLanguage(AppLanguage.Vietnamese) }
                }
            }
        }
    }
}

@Composable
private fun CurrencyCard(currencyUnit: CurrencyUnit, onChangeCurrency: (CurrencyUnit) -> Unit) {
    val ui = LocalAppLocale.current
    Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFF2F3F3))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(Icons.Outlined.Inventory2, contentDescription = null, tint = RosePrimary)
            Text(
                ui.t("Currency", "Tiền tệ"),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Surface(shape = RoundedCornerShape(999.dp), color = Color(0xFFDADDDD)) {
                Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    LanguagePill("USD", currencyUnit == CurrencyUnit.USD) { onChangeCurrency(CurrencyUnit.USD) }
                    LanguagePill("VND", currencyUnit == CurrencyUnit.VND) { onChangeCurrency(CurrencyUnit.VND) }
                }
            }
        }
    }
}

@Composable
private fun LanguagePill(label: String, active: Boolean, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(999.dp), color = if (active) CoralAccent else Color.Transparent, onClick = onClick) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = if (active) Color.White else TextSecondary,
        )
    }
}

@Composable
private fun AccountActionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFF2F3F3))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = RosePrimary)
            Text(
                title,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
            )
            Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun SettingsMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
    }
}

@Composable
private fun VendorEditorDialog(
    vendor: Vendor?,
    existingVendors: List<Vendor>,
    onDismiss: () -> Unit,
    onSave: (Vendor) -> Unit,
) {
    val ui = LocalAppLocale.current
    val vendorFormKey = vendor?.id ?: "new-vendor"
    var name by rememberSaveable(vendorFormKey) { mutableStateOf(vendor?.name.orEmpty()) }
    var description by rememberSaveable(vendorFormKey) { mutableStateOf(vendor?.description.orEmpty()) }
    var contact by rememberSaveable(vendorFormKey) { mutableStateOf(vendor?.contact.orEmpty()) }
    var address by rememberSaveable(vendorFormKey) { mutableStateOf(vendor?.address.orEmpty()) }
    var email by rememberSaveable(vendorFormKey) { mutableStateOf(vendor?.email.orEmpty()) }
    var phone by rememberSaveable(vendorFormKey) { mutableStateOf(vendor?.phone.orEmpty()) }
    var website by rememberSaveable(vendorFormKey) { mutableStateOf(vendor?.websiteUrl.orEmpty()) }
    var price by rememberSaveable(vendorFormKey) { mutableStateOf(vendor?.priceEstimate.orEmpty()) }
    var category by rememberSaveable(vendorFormKey) { mutableStateOf(vendor?.category ?: VendorCategory.Other) }
    val normalizedName = normalizeVendorName(name)
    val normalizedContact = normalizeVendorName(contact)
    val normalizedEmail = email.trim().lowercase()
    val normalizedPhone = phone.filterIndexed { index, char -> char.isDigit() || (char == '+' && index == 0) }
    val duplicateVendor = remember(existingVendors, vendor?.id, normalizedName, normalizedEmail, normalizedPhone) {
        existingVendors.firstOrNull { existing ->
            existing.id != vendor?.id && (
                (normalizedName.isNotBlank() && existing.name.equals(normalizedName, ignoreCase = true)) ||
                    (normalizedEmail.isNotBlank() && existing.email.equals(normalizedEmail, ignoreCase = true)) ||
                    (normalizedPhone.isNotBlank() && existing.phone == normalizedPhone)
                )
        }
    }
    val canSave = normalizedName.isNotBlank() && duplicateVendor == null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (vendor == null) ui.t("Add vendor", "Thêm đối tác") else ui.t("Edit vendor", "Chỉnh sửa đối tác")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SearchBar(value = name, onValueChange = { name = normalizeVendorName(it) }, placeholder = ui.t("Vendor name", "Tên đối tác"))
                SearchBar(value = description, onValueChange = { description = it }, placeholder = ui.t("Description", "Mô tả"))
                SearchBar(value = contact, onValueChange = { contact = normalizeVendorName(it) }, placeholder = ui.t("Contact person", "Người liên hệ"))
                SearchBar(value = address, onValueChange = { address = it }, placeholder = ui.t("Address", "Địa chỉ"))
                SearchBar(value = email, onValueChange = { email = it.trim().lowercase() }, placeholder = ui.t("Email", "Email"))
                SearchBar(value = phone, onValueChange = { phone = it.filterIndexed { index, char -> char.isDigit() || (char == '+' && index == 0) } }, placeholder = ui.t("Phone number", "Số điện thoại"))
                SearchBar(value = website, onValueChange = { website = it }, placeholder = ui.t("Website", "Trang web"))
                SearchBar(value = price, onValueChange = { price = it }, placeholder = ui.t("Price estimate", "Mức giá dự kiến"))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VendorCategory.entries.forEach { option ->
                        FilterChip(
                            selected = category == option,
                            onClick = { category = option },
                            label = { Text(ui.vendorCategory(option)) },
                        )
                    }
                }
                duplicateVendor?.let {
                    Text(
                        text = ui.t(
                            "A vendor with the same name, email, or phone already exists.",
                            "Đã tồn tại nhà cung cấp có cùng tên, email hoặc số điện thoại.",
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = RosePrimary,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    onSave(
                        (vendor ?: Vendor(
                            id = UUID.randomUUID().toString(),
                            name = "",
                            category = category,
                            description = "",
                            priceEstimate = "",
                            address = "",
                            contact = "",
                            imageLabel = "",
                            note = "",
                        )).copy(
                            name = normalizedName.ifBlank { ui.t("Vendor", "Đối tác") },
                            category = category,
                            description = description,
                            contact = normalizedContact,
                            address = address,
                            email = normalizedEmail,
                            phone = normalizedPhone,
                            websiteUrl = website,
                            priceEstimate = price,
                            tagline = description,
                        )
                    )
                }
            ) { Text(ui.t("Save", "Lưu")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(ui.t("Cancel", "Hủy")) }
        },
    )
}

private fun normalizeVendorName(input: String): String = input
    .trimStart()
    .split(Regex("\\s+"))
    .filter { it.isNotBlank() }
    .joinToString(" ") { token ->
        token.lowercase().replaceFirstChar { it.titlecase() }
    }

@Composable
private fun ProfileEditorDialog(
    user: User,
    onDismiss: () -> Unit,
    onSave: (String, String, UserGender, String, String) -> Unit,
) {
    val ui = LocalAppLocale.current
    var name by rememberSaveable { mutableStateOf(user.name) }
    var role by rememberSaveable { mutableStateOf(user.role) }
    var gender by rememberSaveable { mutableStateOf(user.gender) }
    var dob by rememberSaveable { mutableStateOf(user.dob) }
    var phone by rememberSaveable { mutableStateOf(user.phoneNumber) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(ui.t("Edit profile", "Chỉnh sửa hồ sơ")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SearchBar(value = name, onValueChange = { name = it }, placeholder = ui.t("Full name", "Họ và tên"))
                SearchBar(value = role, onValueChange = { role = it }, placeholder = ui.t("Role", "Vai trò"))
                SearchBar(value = dob, onValueChange = { dob = it }, placeholder = ui.t("Date of birth", "Ngày sinh"))
                SearchBar(value = phone, onValueChange = { phone = it }, placeholder = ui.t("Phone number", "Số điện thoại"))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UserGender.entries.forEach { option ->
                        FilterChip(
                            selected = gender == option,
                            onClick = { gender = option },
                            label = {
                                Text(
                                    when (option) {
                                        UserGender.Female -> ui.t("Female", "Nữ")
                                        UserGender.Male -> ui.t("Male", "Nam")
                                        UserGender.NonBinary -> ui.t("Non-binary", "Khác")
                                    }
                                )
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, role, gender, dob, phone) }) { Text(ui.t("Save", "Lưu")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(ui.t("Cancel", "Hủy")) }
        },
    )
}

@Composable
private fun PasswordEditorDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    val ui = LocalAppLocale.current
    var currentPassword by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(ui.t("Change password", "Đổi mật khẩu")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SearchBar(value = currentPassword, onValueChange = { currentPassword = it }, placeholder = ui.t("Current password", "Mật khẩu hiện tại"))
                SearchBar(value = newPassword, onValueChange = { newPassword = it }, placeholder = ui.t("New password", "Mật khẩu mới"))
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(currentPassword, newPassword) }) { Text(ui.t("Update", "Cập nhật")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(ui.t("Cancel", "Hủy")) }
        },
    )
}





