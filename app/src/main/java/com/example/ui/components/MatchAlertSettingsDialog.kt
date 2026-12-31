package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.MatchAlertPrefs
import com.example.ui.theme.LiveCoral

@Composable
fun MatchAlertSettingsDialog(
    matchTitle: String,
    initialPrefs: MatchAlertPrefs,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (MatchAlertPrefs) -> Unit
) {
    var kickoff15m by remember(initialPrefs) { mutableStateOf(initialPrefs.kickoff15m) }
    var goals by remember(initialPrefs) { mutableStateOf(initialPrefs.goals) }
    var redCards by remember(initialPrefs) { mutableStateOf(initialPrefs.redCards) }
    var fullTime by remember(initialPrefs) { mutableStateOf(initialPrefs.fullTime) }
    val isAr = language == AppLanguage.AR

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isAr) "إعدادات تنبيهات المباراة" else "Match Alert Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = matchTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MatchAlertToggleRow(
                    icon = Icons.Rounded.Alarm,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = if (isAr) "قبل البداية بـ 15 دقيقة" else "15 min before kickoff",
                    subtitle = if (isAr) "تذكير سريع قبل صافرة البداية" else "Quick reminder before kickoff",
                    checked = kickoff15m,
                    onCheckedChange = { kickoff15m = it },
                    testTag = "match_alert_toggle_kickoff15m"
                )
                MatchAlertToggleRow(
                    icon = Icons.Rounded.SportsSoccer,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = if (isAr) "الأهداف" else "Goals",
                    subtitle = if (isAr) "إشعار فوري عند تغيّر النتيجة" else "Instant alert on every goal",
                    checked = goals,
                    onCheckedChange = { goals = it },
                    testTag = "match_alert_toggle_goals"
                )
                MatchAlertToggleRow(
                    icon = Icons.Rounded.Style,
                    iconTint = LiveCoral,
                    title = if (isAr) "البطاقات الحمراء" else "Red Cards",
                    subtitle = if (isAr) "تنبيه عند حالات الطرد في اللقاء" else "Notify on any sending off",
                    checked = redCards,
                    onCheckedChange = { redCards = it },
                    testTag = "match_alert_toggle_red_cards"
                )
                MatchAlertToggleRow(
                    icon = Icons.Rounded.Flag,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    title = if (isAr) "نهاية المباراة" else "Full Time",
                    subtitle = if (isAr) "إشعار بالنتيجة النهائية عند الصافرة" else "Final score at the whistle",
                    checked = fullTime,
                    onCheckedChange = { fullTime = it },
                    testTag = "match_alert_toggle_full_time"
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("match_alert_cancel_button")
            ) {
                Text(if (isAr) "إلغاء" else "Cancel")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        MatchAlertPrefs(
                            kickoff15m = kickoff15m,
                            goals = goals,
                            redCards = redCards,
                            fullTime = fullTime
                        )
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("match_alert_save_button")
            ) {
                Text(
                    text = if (isAr) "حفظ الإعدادات" else "Save",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
private fun MatchAlertToggleRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(6.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
