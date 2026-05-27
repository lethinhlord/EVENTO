package com.eventconcierge.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.eventconcierge.app.ui.localization.LocalAppLocale
import com.eventconcierge.app.ui.theme.CoralAccent
import com.eventconcierge.app.ui.theme.RosePrimary
import com.eventconcierge.app.ui.theme.TextSecondary

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun FileImportAccessSheet(
    title: String,
    description: String,
    onDismiss: () -> Unit,
    onChooseFile: () -> Unit,
    onDownloadTemplate: () -> Unit,
) {
    val ui = LocalAppLocale.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Card(
                shape = RoundedCornerShape(30.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFFFFF1F4),
                                    Color(0xFFFFE7EB),
                                    Color(0xFFFFF7F8),
                                ),
                            ),
                        ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FolderOpen,
                        contentDescription = null,
                        tint = RosePrimary,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .background(
                                color = Color.White.copy(alpha = 0.86f),
                                shape = RoundedCornerShape(22.dp),
                            )
                            .padding(18.dp),
                    )
                }
            }
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(description, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = ui.t(
                    "Supports CSV, Excel (.xlsx), read-only picker access, and no broad storage permission.",
                    "Hỗ trợ CSV, Excel (.xlsx), quyền chọn tệp chỉ đọc và không cần cấp quyền bộ nhớ rộng."
                ),
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall,
            )
            PrimaryButton(
                text = ui.t("Choose file from device", "Chọn tệp từ thiết bị"),
                onClick = onChooseFile,
                modifier = Modifier.fillMaxWidth(),
            )
            SecondaryButton(
                text = ui.t("Download import template", "Tải mẫu nhập liệu"),
                onClick = onDownloadTemplate,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(ui.t("Maybe later", "Để sau"), color = CoralAccent)
            }
        }
    }
}
