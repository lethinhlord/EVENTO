@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.eventconcierge.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eventconcierge.app.data.AppState
import com.eventconcierge.app.data.Event
import com.eventconcierge.app.data.Guest
import com.eventconcierge.app.ui.components.PrimaryButton
import com.eventconcierge.app.ui.localization.LocalAppLocale
import com.eventconcierge.app.ui.theme.CoralAccent
import com.eventconcierge.app.ui.theme.RosePrimary
import com.eventconcierge.app.ui.theme.TextSecondary

@Composable
fun MessageHubScreen(
    state: AppState,
    onOpenEventMessages: (String) -> Unit,
) {
    val ui = LocalAppLocale.current
    PinnedHeaderLazyScreen(
        title = ui.t("Messages", "Tin nhắn"),
        subtitle = ui.t(
            "Track invitation delivery, reminders, and RSVP updates.",
            "Theo dõi trạng thái gửi lời mời, lời nhắc và phản hồi RSVP.",
        ),
        contentPadding = PaddingValues(bottom = ScreenBottomSafePadding),
    ) {
        if (state.events.isEmpty()) {
            item {
                SectionCard(title = ui.t("No messages yet", "Chưa có tin nhắn")) {
                    Text(
                        ui.t(
                            "Create an event first to unlock invitation tracking and guest updates.",
                            "Hãy tạo sự kiện trước để bắt đầu theo dõi lời mời và cập nhật khách mời.",
                        ),
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        } else {
            items(state.events, key = { it.id }) { event ->
                MessageHubEventCard(event = event, onClick = { onOpenEventMessages(event.id) })
            }
        }
    }
}

@Composable
fun EventMessageManagementScreen(
    event: Event?,
    onBack: () -> Unit,
    onPreviewContent: (String) -> Unit,
) {
    if (event == null) return

    val ui = LocalAppLocale.current
    var selectedChannel by rememberSaveable { mutableStateOf("gmail") }
    val recipients = event.guests.filter { guest ->
        if (selectedChannel == "zalo") {
            guest.inviteChannels.any { it.equals("zalo", true) }
        } else {
            guest.inviteChannels.any { it.equals("gmail", true) || it.equals("email", true) }
        }
    }

    PinnedHeaderLazyScreen(
        title = ui.t("Message", "Tin nhắn"),
        subtitle = event.title,
        onBack = onBack,
        contentPadding = PaddingValues(bottom = ScreenBottomSafePadding),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        ui.t("Delivery channel", "Kênh gửi"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MessageChannelChip(
                            label = ui.t("Gmail", "Gmail"),
                            selected = selectedChannel == "gmail",
                            onClick = { selectedChannel = "gmail" },
                        )
                        MessageChannelChip(
                            label = ui.t("Zalo", "Zalo"),
                            selected = selectedChannel == "zalo",
                            onClick = { selectedChannel = "zalo" },
                        )
                    }
                    PrimaryButton(
                        text = ui.t("Preview invitation", "Xem trước lời mời"),
                        onClick = { onPreviewContent(selectedChannel) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        if (recipients.isEmpty()) {
            item {
                SectionCard(title = ui.t("No recipients on this channel", "Không có người nhận ở kênh này")) {
                    Text(
                        ui.t(
                            "Add Gmail or Zalo channels to guests, or switch to another delivery channel.",
                            "Hãy thêm Gmail hoặc Zalo cho khách mời, hoặc chuyển sang kênh gửi khác.",
                        ),
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        } else {
            items(recipients, key = { it.id }) { guest ->
                MessageGuestRow(guest = guest)
            }
        }
    }
}

@Composable
fun MessagePreviewScreen(
    event: Event?,
    channel: String,
    onBack: () -> Unit,
) {
    if (event == null) return

    val ui = LocalAppLocale.current
    val locationSummary = listOfNotNull(
        event.location?.name?.takeIf { it.isNotBlank() },
        event.location?.address?.takeIf { it.isNotBlank() },
    ).distinct().joinToString(" • ").ifBlank {
        ui.t("Location to be confirmed", "Địa điểm sẽ được xác nhận sau")
    }

    PinnedHeaderScrollScreen(
        title = ui.t("Invitation preview", "Xem trước lời mời"),
        subtitle = "${channel.replaceFirstChar { it.uppercase() }} • ${event.title}",
        onBack = onBack,
    ) {
        Card(
            shape = RoundedCornerShape(30.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = ui.t("Invitation content", "Nội dung lời mời"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = event.invitation.message.ifBlank {
                        ui.t(
                            "You are invited to join this event. Please review the date, time, and location below.",
                            "Bạn được mời tham gia sự kiện này. Vui lòng xem ngày, giờ và địa điểm bên dưới.",
                        )
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                )
                MessageInfoRow(
                    label = ui.t("Event", "Sự kiện"),
                    value = event.title,
                    icon = Icons.Outlined.MarkEmailRead,
                )
                MessageInfoRow(
                    label = ui.t("Date", "Ngày"),
                    value = event.dateLabel,
                    icon = Icons.Outlined.Schedule,
                )
                MessageInfoRow(
                    label = ui.t("Time", "Giờ"),
                    value = event.timeLabel,
                    icon = Icons.Outlined.Schedule,
                )
                MessageInfoRow(
                    label = ui.t("Venue", "Địa điểm"),
                    value = locationSummary,
                    icon = Icons.Outlined.Place,
                )
                event.location?.googleMapsUrl?.takeIf { it.isNotBlank() }?.let { url ->
                    MessageInfoRow(
                        label = ui.t("Google Maps", "Google Maps"),
                        value = url,
                        icon = Icons.Outlined.Link,
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageHubEventCard(
    event: Event,
    onClick: () -> Unit,
) {
    val ui = LocalAppLocale.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                event.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                "${event.guests.size} ${ui.t("guests", "khách")} • ${event.guests.count { it.status.label == "Accepted" }} ${ui.t("accepted", "đã nhận lời")}",
                color = TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
            )
            event.location?.name?.takeIf { it.isNotBlank() }?.let { venueName ->
                Text(
                    venueName,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = CoralAccent.copy(alpha = 0.14f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.Send,
                        contentDescription = null,
                        tint = RosePrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        ui.t("Open message center", "Mở trung tâm tin nhắn"),
                        color = RosePrimary,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageChannelChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) RosePrimary.copy(alpha = 0.12f) else Color.White,
        onClick = onClick,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            color = if (selected) RosePrimary else TextSecondary,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
private fun MessageGuestRow(guest: Guest) {
    val ui = LocalAppLocale.current
    Surface(shape = RoundedCornerShape(22.dp), color = Color.White) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = CoralAccent.copy(alpha = 0.16f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (guest.inviteChannels.any { it.equals("zalo", true) }) Icons.Outlined.Sms else Icons.Outlined.Email,
                        contentDescription = null,
                        tint = RosePrimary,
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(guest.name, fontWeight = FontWeight.ExtraBold)
                Text(
                    guest.email.ifBlank { guest.phone },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Surface(shape = RoundedCornerShape(999.dp), color = CoralAccent.copy(alpha = 0.12f)) {
                Text(
                    text = ui.guestStatus(guest.status),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    color = RosePrimary,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun MessageInfoRow(
    label: String,
    value: String,
    icon: ImageVector,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            modifier = Modifier.size(38.dp),
            shape = CircleShape,
            color = CoralAccent.copy(alpha = 0.14f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = RosePrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = RosePrimary,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = TextSecondary,
            )
        }
    }
}
