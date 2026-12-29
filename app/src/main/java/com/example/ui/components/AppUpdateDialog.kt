package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppUpdateChecker
import com.example.data.UpdateCheckResult
import com.example.ui.theme.DisplayLatinFontFamily
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.WinGreen
import kotlinx.coroutines.launch

@Composable
fun AppUpdatePromptDialog(
    update: UpdateCheckResult.UpdateAvailable,
    isAr: Boolean,
    onDismiss: () -> Unit,
    onSkip: () -> Unit,
    onDownload: () -> Unit,
    onOpenBrowser: () -> Unit
) {
    val sizeText = AppUpdateChecker.formatBytes(update.apkSizeBytes, isAr)
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(TealPrimary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = TealPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = when {
                    update.isSameVersionNewBuild && isAr -> "تحديث جديد متاح (بناء أحدث لـ v${update.latestVersion})"
                    update.isSameVersionNewBuild -> "New build available for v${update.latestVersion}"
                    isAr -> "تحديث جديد متاح v${update.latestVersion}"
                    else -> "New update available v${update.latestVersion}"
                },
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isAr) {
                            "الحالي v${AppUpdateChecker.getCurrentVersion()} ← الجديد v${update.latestVersion}"
                        } else {
                            "Current v${AppUpdateChecker.getCurrentVersion()} → New v${update.latestVersion}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = TealPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (sizeText.isNotBlank()) {
                        Text(
                            text = sizeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = DisplayLatinFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                val bodyText = update.notes.ifBlank {
                    if (isAr) {
                        "تم رفع نسخة جديدة تحتوي على آخر التعديلات وتحسينات الأداء والإصلاحات."
                    } else {
                        "A new release is available with the latest changes, performance upgrades, and fixes."
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = bodyText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Text(
                    text = if (isAr) {
                        "سيبدأ تنزيل ملف APK مباشرة في إشعارات النظام بدون مغادرة التطبيق. إذا ظهرت رسالة «تتعارض الحزمة مع حزمة حالية» عند الترقية من نسخة قديمة، احذف التطبيق القديم مرة واحدة فقط ثم ثبّت الجديد."
                    } else {
                        "The APK downloads directly via system notifications. If Android says the package conflicts with an existing package when upgrading from an old build, uninstall the old app once and install the new one."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onOpenBrowser,
                        modifier = Modifier.testTag("update_prompt_browser_button")
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "فتح في المتصفح" else "Open browser", fontSize = 12.sp)
                    }
                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier.testTag("update_prompt_skip_button")
                    ) {
                        Text(
                            text = if (isAr) "تجاهل هذا التحديث" else "Skip this build",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDownload,
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                modifier = Modifier.testTag("update_prompt_download_button")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isAr) "تحديث الآن" else "Update now", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("update_prompt_later_button")
            ) {
                Text(if (isAr) "لاحقاً" else "Later")
            }
        }
    )
}

@Composable
fun AppUpdateSettingsDialog(
    isAr: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var repoInput by remember { mutableStateOf(AppUpdateChecker.getSavedRepo(context)) }
    var autoCheck by remember { mutableStateOf(AppUpdateChecker.isAutoCheckEnabled(context)) }
    var isChecking by remember { mutableStateOf(false) }
    var checkResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var repoError by remember { mutableStateOf<String?>(null) }
    var downloadStarted by remember { mutableStateOf(false) }
    var lastCheckedMs by remember { mutableStateOf(AppUpdateChecker.getLastCheckedMillis(context)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(TealPrimary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = TealPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = if (isAr) "تحديث التطبيق" else "App Updates",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (isAr) {
                            "الإصدار المثبت: v${AppUpdateChecker.getCurrentVersion()} • آخر فحص: ${AppUpdateChecker.formatRelativeTime(lastCheckedMs, true)}"
                        } else {
                            "Installed: v${AppUpdateChecker.getCurrentVersion()} • Checked: ${AppUpdateChecker.formatRelativeTime(lastCheckedMs, false)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = repoInput,
                    onValueChange = {
                        repoInput = it
                        repoError = null
                    },
                    label = { Text(if (isAr) "مستودع GitHub (owner/repo)" else "GitHub Repo (owner/repo)") },
                    placeholder = { Text(AppUpdateChecker.DEFAULT_GITHUB_REPO) },
                    singleLine = true,
                    isError = repoError != null,
                    supportingText = repoError?.let { err -> { Text(err) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("update_repo_input")
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) "فحص تلقائي للتحديثات" else "Auto-check updates",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isAr) "عند فتح التطبيق أو العودة إليه" else "On launch and resume",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoCheck,
                            onCheckedChange = {
                                autoCheck = it
                                AppUpdateChecker.setAutoCheckEnabled(context, it)
                            },
                            modifier = Modifier.testTag("update_auto_check_switch")
                        )
                    }
                }

                when {
                    isChecking -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = TealPrimary)
                            Text(
                                text = if (isAr) "جاري التحقق من وجود تحديثات..." else "Checking for updates...",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    checkResult is UpdateCheckResult.UpToDate -> {
                        val current = (checkResult as UpdateCheckResult.UpToDate).currentVersion
                        StatusBanner(
                            color = WinGreen,
                            icon = Icons.Rounded.CheckCircle,
                            text = if (isAr) "أنت على أحدث إصدار وبناء (v$current)." else "You are on the latest version & build (v$current)."
                        )
                    }
                    checkResult is UpdateCheckResult.UpdateAvailable -> {
                        val available = checkResult as UpdateCheckResult.UpdateAvailable
                        val sizeText = AppUpdateChecker.formatBytes(available.apkSizeBytes, isAr)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TealPrimary.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = when {
                                            available.isSameVersionNewBuild && isAr -> "بناء أحدث متاح لـ v${available.latestVersion}"
                                            available.isSameVersionNewBuild -> "Newer build for v${available.latestVersion}"
                                            isAr -> "يتوفر إصدار جديد: v${available.latestVersion}"
                                            else -> "New version: v${available.latestVersion}"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        color = TealPrimary,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    if (sizeText.isNotBlank()) {
                                        Text(
                                            text = sizeText,
                                            fontSize = 10.sp,
                                            fontFamily = DisplayLatinFontFamily,
                                            color = TealPrimary
                                        )
                                    }
                                }
                                if (available.notes.isNotBlank()) {
                                    Text(
                                        text = available.notes.take(280),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (downloadStarted) {
                                    StatusBanner(
                                        color = WinGreen,
                                        icon = Icons.Rounded.Download,
                                        text = if (isAr) "بدأ التنزيل في شريط الإشعارات..." else "Download started in notifications..."
                                    )
                                }
                                Button(
                                    onClick = {
                                        AppUpdateChecker.downloadUpdate(context, available)
                                        downloadStarted = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("update_dialog_download_button")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isAr) "تنزيل التحديث الآن" else "Download update now", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { AppUpdateChecker.openDownload(context, available.downloadUrl) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("update_dialog_browser_button")
                                ) {
                                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isAr) "تحميل عبر المتصفح" else "Download in browser", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    checkResult is UpdateCheckResult.Error -> {
                        val err = checkResult as UpdateCheckResult.Error
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusBanner(
                                color = LiveCoral,
                                icon = Icons.Rounded.ErrorOutline,
                                text = if (isAr) err.messageAr else err.messageEn
                            )
                            if (!err.fallbackUrl.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = { AppUpdateChecker.openDownload(context, err.fallbackUrl) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isAr) "فتح صفحة الإصدارات" else "Open Releases page", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (isAr) {
                        "يكتشف التطبيق تلقائياً أي تحديث جديد يُنشر على GitHub (حتى لو لم يتغير رقم الإصدار)، مع استخدام نفس مفتاح التوقيع للتحديث بسلاسة بدون حذف بياناتك."
                    } else {
                        "The app automatically detects any newly published GitHub build (even with the same version number) using a consistent signing key."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isChecking,
                onClick = {
                    val saved = AppUpdateChecker.saveRepo(context, repoInput)
                    if (!saved) {
                        repoError = if (isAr) "أدخل اسم المستودع بصيغة owner/repo" else "Enter repo as owner/repo"
                        return@Button
                    }
                    repoInput = AppUpdateChecker.getSavedRepo(context)
                    AppUpdateChecker.clearSkippedBuild(context)
                    isChecking = true
                    downloadStarted = false
                    checkResult = null
                    scope.launch {
                        checkResult = AppUpdateChecker.checkForUpdate(
                            context = context,
                            repoOverride = repoInput,
                            isManualCheck = true
                        )
                        lastCheckedMs = AppUpdateChecker.getLastCheckedMillis(context)
                        isChecking = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("update_dialog_check_button")
            ) {
                Text(if (isAr) "التحقق الآن" else "Check now", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isAr) "إغلاق" else "Close")
            }
        }
    )
}

@Composable
private fun StatusBanner(
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = color, fontWeight = FontWeight.SemiBold)
    }
}
