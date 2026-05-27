package com.eventconcierge.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.eventconcierge.app.data.BudgetItem
import com.eventconcierge.app.data.Event
import com.eventconcierge.app.data.Guest
import com.eventconcierge.app.data.GuestStatus
import com.eventconcierge.app.data.ScheduleItem
import com.eventconcierge.app.data.User
import com.eventconcierge.app.data.UserGender
import com.eventconcierge.app.data.Vendor
import com.eventconcierge.app.data.palette
import com.eventconcierge.app.ui.localization.LocalAppLocale
import com.eventconcierge.app.ui.theme.BerrySecondary
import com.eventconcierge.app.ui.theme.CoralAccent
import com.eventconcierge.app.ui.theme.RosePrimary
import com.eventconcierge.app.ui.theme.SuccessGreen
import com.eventconcierge.app.ui.theme.SurfaceLow
import com.eventconcierge.app.ui.theme.TextPrimary
import com.eventconcierge.app.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun ScreenTitle(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Black,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventoTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null,
    onProfile: (() -> Unit)? = null,
    isTransparent: Boolean = false,
    isCentered: Boolean = true,
) {
    if (isCentered) {
        CenterAlignedTopAppBar(
            title = { Text(text = title, fontWeight = FontWeight.Black, color = RosePrimary) },
            navigationIcon = {
                onBack?.let {
                    IconButton(onClick = it) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = RosePrimary) }
                } ?: onMenu?.let {
                    IconButton(onClick = it) { Icon(androidx.compose.material.icons.Icons.Rounded.Menu, null, tint = RosePrimary) }
                }
            },
            actions = {
                onSearch?.let {
                    IconButton(onClick = it) { Icon(androidx.compose.material.icons.Icons.Rounded.Search, null, tint = RosePrimary) }
                }
                onProfile?.let {
                    IconButton(onClick = it) { Icon(androidx.compose.material.icons.Icons.Rounded.AccountCircle, null, tint = RosePrimary) }
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = if (isTransparent) Color.Transparent else Color.White
            )
        )
    } else {
        TopAppBar(
            title = { Text(text = title, fontWeight = FontWeight.Black, color = RosePrimary) },
            navigationIcon = {
                onBack?.let {
                    IconButton(onClick = it) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = RosePrimary) }
                }
            },
            actions = {
                onSearch?.let {
                    IconButton(onClick = it) { Icon(androidx.compose.material.icons.Icons.Rounded.Search, null, tint = RosePrimary) }
                }
                onProfile?.let {
                    IconButton(onClick = it) { Icon(androidx.compose.material.icons.Icons.Rounded.AccountCircle, null, tint = RosePrimary) }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = if (isTransparent) Color.Transparent else Color.White
            )
        )
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(58.dp)
            .shadow(18.dp, RoundedCornerShape(28.dp), spotColor = RosePrimary.copy(alpha = 0.22f))
            .clip(RoundedCornerShape(28.dp)),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White,
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color(0xFFB92B56),
                            RosePrimary,
                            Color(0xFFFF6F86),
                        )
                    ),
                    shape = RoundedCornerShape(28.dp),
                )
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Black),
                color = Color.White,
            )
        }
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = SurfaceLow,
            contentColor = RosePrimary,
        ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold),
            color = RosePrimary,
        )
    }
}

@Composable
fun SearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(24.dp),
        textStyle = MaterialTheme.typography.titleMedium.copy(
            fontWeight = androidx.compose.ui.text.font.FontWeight.Black,
            color = TextPrimary,
        ),
        placeholder = {
            Text(
                placeholder,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                ),
                color = TextSecondary.copy(alpha = 0.74f),
            )
        },
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            focusedBorderColor = RosePrimary.copy(alpha = 0.45f),
            unfocusedBorderColor = SurfaceLow,
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            cursorColor = RosePrimary,
        ),
    )
}

@Composable
fun ProfileAvatar(
    user: User,
    modifier: Modifier = Modifier,
) {
    val ui = LocalAppLocale.current
    val gradient = when (user.gender) {
        UserGender.Female -> Brush.linearGradient(listOf(Color(0xFFFFD7E2), Color(0xFFF26A93)))
        UserGender.Male -> Brush.linearGradient(listOf(Color(0xFFDDE7FF), Color(0xFF6F8BFF)))
        UserGender.NonBinary -> Brush.linearGradient(listOf(Color(0xFFEEDBFF), Color(0xFFB971FF)))
    }
    val symbol = when (user.gender) {
        UserGender.Female -> "Ná»¯"
        UserGender.Male -> "Nam"
        UserGender.NonBinary -> "Khác"
    }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(gradient),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = user.name.take(2).uppercase(),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = ui.genderLabel(user.gender.name),
                color = Color.White.copy(alpha = 0.92f),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
fun StatusBadge(label: String, container: Color, content: Color) {
    Surface(
        color = container,
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelMedium,
            color = content,
        )
    }
}

@Composable
fun EventCard(
    event: Event,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui = LocalAppLocale.current
    val palette = event.status.palette()
    val planned = event.budgetGoal.takeIf { it > 0.0 } ?: event.budgetItems.sumOf { it.amount }
    val actual = event.budgetItems.sumOf { it.amount }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(34.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.98f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(28.dp))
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
                                    listOf(
                                        Color(0xFFFFEEF2),
                                        Color(0xFFF6D4DC),
                                        RosePrimary.copy(alpha = 0.65f),
                                    )
                                )
                            )
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    palette.content.copy(alpha = 0.18f),
                                    palette.container.copy(alpha = 0.32f),
                                    Color(0xB31D0F15),
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusBadge(ui.eventStatus(event.status), Color.White.copy(alpha = 0.85f), palette.content)
                    Text(
                        text = ui.eventType(event.type).uppercase(),
                        color = Color.White.copy(alpha = 0.92f),
                        style = MaterialTheme.typography.labelMedium,
                        fontStyle = FontStyle.Italic,
                    )
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = ui.eventType(event.type),
                        color = Color.White.copy(alpha = 0.84f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = RosePrimary)
                Text(
                    text = "${event.dateLabel} • ${event.timeLabel}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = RosePrimary)
                Text(
                    text = event.location?.name ?: ui.t("Venue not selected yet", "Chưa chọn địa điểm"),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.PersonOutline, contentDescription = null, tint = RosePrimary)
                Text(
                    text = "${event.guests.size} ${ui.t("guests", "khách")} • ${event.guests.count { it.status == GuestStatus.Accepted }} ${ui.t("accepted", "đã nhận lời")}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            BudgetProgress(
                planned = planned,
                actual = actual,
                progressLabel = ui.t("Budget", "Ngân sách"),
            )
        }
    }
}

@Composable
fun VendorCard(
    vendor: Vendor,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui = LocalAppLocale.current
    val accent = if (vendor.selected) RosePrimary else CoralAccent
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .clip(RoundedCornerShape(26.dp)),
            ) {
                MockupAssetImage(
                    baseName = mockupVendorAssetName(vendor.name, vendor.category.name),
                    contentDescription = vendor.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    accent.copy(alpha = 0.18f),
                                    accent.copy(alpha = 0.34f),
                                    Color(0xB3211117),
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusBadge(
                        label = ui.vendorCategory(vendor.category),
                        container = Color.White.copy(alpha = 0.88f),
                        content = accent,
                    )
                    if (vendor.selected) {
                        StatusBadge(
                            label = ui.t("Confirmed", "Đã chốt"),
                            container = Color(0xFFEAF6EE),
                            content = SuccessGreen,
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (vendor.imageLabel.isNotBlank()) {
                        Text(
                            vendor.imageLabel,
                            color = Color.White.copy(alpha = 0.92f),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        vendor.name,
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        ui.t("Crafted for your event vision", "Phù hợp với concept sự kiện"),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextSecondary,
                    )
                    Text(vendor.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                }
                Text(
                    ui.formatPriceEstimate(vendor.priceEstimate),
                    color = RosePrimary,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            Text(
                vendor.description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                vendor.address,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(vendor.contact, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Text(
                    ui.t("Details >", "Chi tiết >"),
                    style = MaterialTheme.typography.labelLarge,
                    color = RosePrimary,
                )
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun GuestRow(
    guest: Guest,
    onStatusClick: (GuestStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui = LocalAppLocale.current
    val palette = guest.status.palette()
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(CoralAccent.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        guest.name.take(2).uppercase(),
                        color = RosePrimary,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(guest.name, style = MaterialTheme.typography.titleMedium)
                    Text(guest.phone, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text(guest.email, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusBadge(ui.guestStatus(guest.status), palette.container, palette.content)
                    val channelIcon = when {
                        guest.inviteChannels.any { it.equals("zalo", true) } -> Icons.Outlined.ChatBubbleOutline
                        guest.inviteChannels.any { it.equals("gmail", true) || it.equals("email", true) } -> Icons.Outlined.Email
                        else -> Icons.Outlined.AlternateEmail
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(SurfaceLow),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(channelIcon, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(GuestStatus.Pending, GuestStatus.Accepted, GuestStatus.Denied, GuestStatus.Maybe).forEach { option ->
                    FilterChip(
                        selected = guest.status == option,
                        onClick = { onStatusClick(option) },
                        label = { Text(ui.guestStatus(option)) },
                    )
                }
            }
        }
    }
}

@Composable
fun BudgetProgress(
    planned: Double,
    actual: Double,
    progressLabel: String,
    modifier: Modifier = Modifier,
) {
    val ui = LocalAppLocale.current
    val ratio = if (planned == 0.0) 0f else (actual / planned).toFloat().coerceIn(0f, 1.2f)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(progressLabel, style = MaterialTheme.typography.titleMedium)
            Text("${ui.formatMoneyUsd(actual)} / ${ui.formatMoneyUsd(planned)}", color = TextSecondary)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(SurfaceLow)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio.coerceAtMost(1f))
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(CoralAccent, RosePrimary)))
            )
        }
    }
}

@Composable
fun TimelineItemCard(item: ScheduleItem, modifier: Modifier = Modifier) {
    val ui = LocalAppLocale.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(item.time, color = RosePrimary, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .size(10.dp)
                        .background(CoralAccent, CircleShape)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium)
                Text(item.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Text("${ui.t("Owner", "Phụ trách")}: ${item.owner} • ${ui.scheduleStatus(item.status)}", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun EmptyState(title: String, message: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

@Composable
fun BudgetLineItem(item: BudgetItem) {
    val ui = LocalAppLocale.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(RosePrimary.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        item.category.take(1).uppercase(),
                        color = RosePrimary,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(item.category, style = MaterialTheme.typography.titleMedium)
                    Text("${ui.t("Date", "Ngày")} ${item.date}", color = TextSecondary)
                    Text("${ui.t("Note", "Ghi chú")} ${item.note.ifBlank { ui.t("None", "Không có") }}", color = TextSecondary)
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    ui.formatMoneyUsd(item.amount),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                )
                StatusBadge(
                    label = if (item.status.label.equals("Paid", ignoreCase = true)) ui.t("Paid", "Đã trả") else ui.t("Pending", "Chờ xử lý"),
                    container = if (item.status.label.equals("Paid", ignoreCase = true)) Color(0xFFE6F4EC) else Color(0xFFFCE3E8),
                    content = if (item.status.label.equals("Paid", ignoreCase = true)) SuccessGreen else RosePrimary,
                )
            }
        }
    }
}

@Composable
fun QuickStatChip(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = SurfaceLow,
    ) {
        Text(
            text = "$label: $value",
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelMedium,
            color = RosePrimary,
        )
    }
}

@Composable
fun MetricBubble(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.height(88.dp),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = RosePrimary)
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

@Composable
fun EventoGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .shadow(12.dp, RoundedCornerShape(20.dp), spotColor = RosePrimary.copy(alpha = 0.25f))
            .clip(RoundedCornerShape(20.dp)),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFFB92B56), RosePrimary)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

