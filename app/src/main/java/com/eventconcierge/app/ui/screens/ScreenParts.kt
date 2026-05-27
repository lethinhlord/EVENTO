package com.eventconcierge.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.eventconcierge.app.ui.components.ScreenTitle
import com.eventconcierge.app.ui.theme.CoralAccent
import com.eventconcierge.app.ui.theme.RosePrimary
import com.eventconcierge.app.ui.theme.TextSecondary
import com.eventconcierge.app.ui.theme.WarmSurface

internal val ScreenOuterPadding = 20.dp
internal val ScreenHeaderSpacing = 6.dp
internal val ScreenContentSpacing = 10.dp
internal val ScreenBottomSafePadding = 62.dp

@Composable
internal fun FixedScreenFrame(
    title: String? = null,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable (androidx.compose.foundation.layout.RowScope.() -> Unit)? = null,
    footer: @Composable (() -> Unit)? = null,
    header: @Composable (() -> Unit)? = null,
    body: @Composable () -> Unit,
) {
    androidx.compose.material3.Scaffold(
        topBar = {
            if (header != null) {
                header()
            } else if (title != null) {
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = ScreenOuterPadding, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.foundation.layout.Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (onBack != null) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = RosePrimary)
                            }
                        }
                        com.eventconcierge.app.ui.components.ScreenTitle(
                            title = title,
                            subtitle = subtitle.orEmpty(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (actions != null) {
                        androidx.compose.foundation.layout.Row(
                            verticalAlignment = Alignment.CenterVertically,
                            content = actions
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (footer != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, WarmSurface.copy(alpha = 0.95f)),
                                startY = 0f,
                                endY = 50f
                            )
                        )
                ) {
                    footer()
                }
            }
        },
        containerColor = WarmSurface,
        content = { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = if (header == null && title == null) paddingValues.calculateTopPadding() else paddingValues.calculateTopPadding(),
                        bottom = if (footer == null) 0.dp else paddingValues.calculateBottomPadding()
                    )
                    .padding(horizontal = ScreenOuterPadding)
            ) {
                body()
            }
        }
    )
}

@Composable
internal fun PinnedHeaderLazyScreen(
    title: String,
    subtitle: String,
    onBack: (() -> Unit)? = null,
    trailing: @Composable (androidx.compose.foundation.layout.RowScope.() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(bottom = ScreenBottomSafePadding),
    content: LazyListScope.() -> Unit,
) {
    FixedScreenFrame(
        title = title,
        subtitle = subtitle,
        onBack = onBack,
        actions = trailing,
        body = {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(ScreenContentSpacing),
                content = content,
            )
        },
    )
}

@Composable
internal fun PinnedHeaderScrollScreen(
    title: String,
    subtitle: String,
    onBack: (() -> Unit)? = null,
    trailing: @Composable (androidx.compose.foundation.layout.RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    FixedScreenFrame(
        title = title,
        subtitle = subtitle,
        onBack = onBack,
        actions = trailing,
        body = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = ScreenBottomSafePadding),
                verticalArrangement = Arrangement.spacedBy(ScreenContentSpacing),
                content = content,
            )
        },
    )
}

@Composable
internal fun ScreenHeader(
    title: String,
    subtitle: String,
    onBack: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                }
            }
            ScreenTitle(title = title, subtitle = subtitle, modifier = Modifier.weight(1f))
        }
        trailing?.invoke()
    }
}

@Composable
internal fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
internal fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) CoralAccent.copy(alpha = 0.18f) else Color.White,
        onClick = onClick,
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) RosePrimary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FlowFeatureTags(items: List<String>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            Surface(shape = RoundedCornerShape(999.dp), color = Color.White.copy(alpha = 0.88f)) {
                Text(
                    item,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
internal fun DashboardStatCard(title: String, value: String, subtitle: String) {
    Card(
        modifier = Modifier.width(220.dp),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(value, style = MaterialTheme.typography.displayMedium)
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun OnboardingFeatureCard(title: String, description: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(description, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun HeroPanel(title: String, subtitle: String, tags: List<String>, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(40.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White,
                            Color(0xFFFFF5F3),
                            Color(0xFFFFEBF0),
                            Color.White,
                        )
                    )
                )
                .padding(26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(shape = RoundedCornerShape(999.dp), color = CoralAccent.copy(alpha = 0.15f)) {
                Text(
                    "Event Concierge",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    color = RosePrimary,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Text(title, style = MaterialTheme.typography.displaySmall)
            Text(subtitle, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
            FlowFeatureTags(tags)
        }
    }
}

data class ActionItem(val label: String, val icon: ImageVector, val onClick: () -> Unit)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActionGrid(actions: List<ActionItem>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        actions.forEach { action ->
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                shadowElevation = 0.5.dp,
                onClick = action.onClick,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(action.icon, contentDescription = null, tint = RosePrimary)
                    Text(action.label, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
internal fun SoftSectionHeading(
    eyebrow: String,
    title: String,
    subtitle: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(eyebrow.uppercase(), color = RosePrimary, style = MaterialTheme.typography.labelMedium)
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text(subtitle, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
    }
}
