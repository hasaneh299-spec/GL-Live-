package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.AppUpdateChecker
import com.example.data.Match
import com.example.data.MatchStatus
import com.example.data.SortMatchesMode
import com.example.data.SportsRepository
import com.example.data.UserSettings
import com.example.BuildConfig
import com.example.ui.components.AboutAppDialog
import com.example.ui.components.AppUpdateSettingsDialog
import com.example.ui.components.BalaShootLogo
import com.example.ui.components.PrivacyPolicyDialog
import com.example.ui.components.TeamCrest
import com.example.ui.theme.DisplayLatinFontFamily
import com.example.ui.theme.GoldStar
import com.example.ui.theme.IndigoSecondary
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.WinGreen
import androidx.compose.ui.graphics.Brush

@Composable
fun MoreScreen(
    settings: UserSettings,
    strings: AppStrings,
    onOpenTransfers: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenNotifications: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onViewCommentsChange: (Boolean) -> Unit,
    onUse24HourChange: (Boolean) -> Unit,
    onSortModeChange: (SortMatchesMode) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onDisplayNameChange: (String) -> Unit,
    onAutoLiveRefreshChange: (Boolean) -> Unit = {},
    loadedMatchesCount: Int = 0,
    matches: List<Match> = emptyList(),
    onMatchClick: (String) -> Unit = {},
    onOpenSavedNews: () -> Unit = {},
    onDataSaverModeChange: (Boolean) -> Unit = {},
    onEnglishShortTeamNamesChange: (Boolean) -> Unit = {}
) {
    var showProfileDialog by remember { mutableStateOf(false) }
    var showLangDialog by remember { mutableStateOf(false) }
    var showTimeDialog by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showFontDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val activeRepo = remember(showUpdateDialog) { AppUpdateChecker.getSavedRepo(context) }
    val downloadUrl = "https://github.com/$activeRepo/releases/latest"
    val isAr = settings.language == AppLanguage.AR
    val shareApp: () -> Unit = {
        val shareText = if (isAr) {
            "حمّل تطبيق ${strings.appName} لمتابعة نتائج المباريات مباشرة:\n$downloadUrl"
        } else {
            "Download ${strings.appName} for live football scores:\n$downloadUrl"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, strings.appName)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(
                Intent.createChooser(
                    intent,
                    if (isAr) "مشاركة التطبيق" else "Share App"
                )
            )
        }
    }
    val copyDownloadLink: () -> Unit = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(strings.appName, downloadUrl))
        Toast.makeText(
            context,
            if (isAr) "تم نسخ رابط تحميل التطبيق" else "App download link copied",
            Toast.LENGTH_SHORT
        ).show()
    }
    val unreadCount = settings.alertInbox.count { !it.isRead }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 700.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Fan Profile Header Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = settings.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${loadedMatchesCount} ${strings.matches} • ${if (settings.autoLiveRefresh) (if (settings.language == AppLanguage.AR) "تحديث تلقائي" else "Auto Live") else strings.appName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .clickable { showProfileDialog = true }
                                    .testTag("more_edit_profile_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (settings.language == AppLanguage.AR) "تعديل" else "Edit", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f))
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            FanStatMiniTile(
                                value = settings.favoriteTeamIds.size.toString(),
                                label = strings.favorites,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("more_favorites_stat_tile"),
                                onClick = onOpenFavorites
                            )
                            FanStatMiniTile(
                                value = settings.alertedMatchIds.size.toString(),
                                label = if (settings.language == AppLanguage.AR) "التنبيهات" else "Alerts",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("more_alerts_stat_tile"),
                                onClick = onOpenNotifications
                            )
                            FanStatMiniTile(
                                value = settings.bookmarkedArticleIds.size.toString(),
                                label = strings.savedNews,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("more_saved_news_stat_tile"),
                                onClick = onOpenSavedNews
                            )
                        }
                    }
                }
            }

            // Dual Signature Action Pills: Transfers (Teal) + Favorites (Purple)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = TealPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenTransfers)
                            .testTag("more_transfers_pill")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.transfers, color = Color.White, fontWeight = FontWeight.Bold)
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = Color.White)
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = IndigoSecondary,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenFavorites)
                            .testTag("more_favorites_pill")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.favorites, color = Color.White, fontWeight = FontWeight.Bold)
                            Icon(Icons.Rounded.StarOutline, contentDescription = null, tint = Color.White)
                        }
                    }
                }
            }

            // Settings Heading
            item {
                Text(
                    text = strings.settings,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp, end = 4.dp)
                )
            }

            item {
                SettingsRowCard(
                    icon = Icons.Rounded.Language,
                    title = strings.language,
                    subtitle = if (settings.language == AppLanguage.AR) strings.arabic else strings.english,
                    onClick = { showLangDialog = true }
                )
            }
            item {
                SettingsSwitchCard(
                    icon = Icons.Rounded.DarkMode,
                    title = strings.darkMode,
                    checked = settings.darkMode,
                    onCheckedChange = onDarkModeChange,
                    tag = "setting_dark_mode_switch"
                )
            }
            item {
                SettingsSwitchCard(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    title = strings.viewComments,
                    checked = settings.viewComments,
                    onCheckedChange = onViewCommentsChange,
                    tag = "setting_comments_switch"
                )
            }
            item {
                SettingsSwitchCard(
                    icon = Icons.Rounded.Sync,
                    title = strings.autoLiveRefresh,
                    checked = settings.autoLiveRefresh,
                    onCheckedChange = onAutoLiveRefreshChange,
                    tag = "setting_auto_refresh_switch"
                )
            }
            item {
                SettingsSwitchCard(
                    icon = Icons.Rounded.DataSaverOn,
                    title = if (settings.language == AppLanguage.AR) "وضع توفير البيانات" else "Data Saver Mode",
                    checked = settings.dataSaverMode,
                    onCheckedChange = onDataSaverModeChange,
                    tag = "setting_data_saver_switch"
                )
            }
            item {
                SettingsSwitchCard(
                    icon = Icons.Rounded.Language,
                    title = if (settings.language == AppLanguage.AR) "أسماء الأندية مختصرة بالإنجليزية" else "Short English Club Names",
                    checked = settings.englishShortTeamNames,
                    onCheckedChange = onEnglishShortTeamNamesChange,
                    tag = "setting_english_short_names_switch"
                )
            }
            item {
                SettingsRowCard(
                    icon = Icons.Rounded.NotificationsActive,
                    title = strings.notifications,
                    subtitle = if (unreadCount > 0) "$unreadCount" else null,
                    badgeColor = if (unreadCount > 0) LiveCoral else null,
                    onClick = onOpenNotifications,
                    tag = "more_notifications_row"
                )
            }
            item {
                SettingsRowCard(
                    icon = Icons.Rounded.AccessTime,
                    title = strings.matchTimes,
                    subtitle = if (settings.use24HourTime) strings.hour24 else strings.hour12,
                    onClick = { showTimeDialog = true }
                )
            }
            item {
                val sortLabel = when (settings.sortMode) {
                    SortMatchesMode.BY_LEAGUE -> strings.byLeague
                    SortMatchesMode.BY_TIME -> strings.byTime
                    SortMatchesMode.FAVORITES_FIRST -> strings.favoritesFirst
                }
                SettingsRowCard(
                    icon = Icons.Rounded.Sort,
                    title = strings.sortMatchesBy,
                    subtitle = sortLabel,
                    onClick = { showSortDialog = true }
                )
            }
            item {
                val fontLabel = when {
                    settings.fontScale < 0.95f -> strings.small
                    settings.fontScale > 1.05f -> strings.large
                    else -> strings.normal
                }
                SettingsRowCard(
                    icon = Icons.Rounded.FormatSize,
                    title = strings.fontSize,
                    subtitle = fontLabel,
                    onClick = { showFontDialog = true }
                )
            }
            item {
                SettingsRowCard(
                    icon = Icons.Rounded.SystemUpdate,
                    title = if (isAr) "تحديث التطبيق" else "App Updates",
                    subtitle = "v${BuildConfig.VERSION_NAME}",
                    badgeColor = TealPrimary,
                    onClick = { showUpdateDialog = true },
                    tag = "more_check_update_row"
                )
            }
            item {
                SettingsRowCard(
                    icon = Icons.Rounded.Share,
                    title = if (isAr) "مشاركة التطبيق" else "Share App",
                    subtitle = if (isAr) "رابط التحميل" else "Download link",
                    onClick = shareApp,
                    tag = "more_share_app_row"
                )
            }
            item {
                SettingsRowCard(
                    icon = Icons.Rounded.BugReport,
                    title = if (isAr) "الإبلاغ عن مشكلة أو اقتراح" else "Feedback / Report Issue",
                    onClick = { AppUpdateChecker.openDownload(context, "https://github.com/$activeRepo/issues") },
                    tag = "more_feedback_row"
                )
            }
            item {
                SettingsRowCard(
                    icon = Icons.Rounded.PrivacyTip,
                    title = if (isAr) "سياسة الخصوصية" else "Privacy Policy",
                    onClick = { showPrivacyDialog = true },
                    tag = "more_privacy_policy_row"
                )
            }
            item {
                SettingsRowCard(
                    icon = Icons.Rounded.Info,
                    title = if (isAr) "حول التطبيق" else "About App",
                    subtitle = "v${BuildConfig.VERSION_NAME}",
                    onClick = { showAboutDialog = true },
                    tag = "more_about_app_row"
                )
            }
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0A2536), Color(0xFF0D4454), Color(0xFF0FA391))
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BalaShootLogo(size = 44.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.appName,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = strings.createdBy,
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.labelSmall,
                                    letterSpacing = 0.5.sp
                                )
                            }
                            IconButton(
                                onClick = shareApp,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .testTag("brand_card_share_app_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = if (isAr) "مشاركة التطبيق" else "Share App",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.18f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME}",
                                    color = Color.White,
                                    fontFamily = DisplayLatinFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BrandStatBadge(
                                value = loadedMatchesCount.toString(),
                                label = strings.matches,
                                modifier = Modifier.weight(1f)
                            )
                            BrandStatBadge(
                                value = settings.bookmarkedArticleIds.size.toString(),
                                label = strings.savedNews,
                                modifier = Modifier.weight(1f)
                            )
                            BrandStatBadge(
                                value = settings.favoriteTeamIds.size.toString(),
                                label = strings.favorites,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .clickable(onClick = copyDownloadLink)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("brand_card_copy_link_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = if (isAr) "نسخ رابط تحميل التطبيق" else "Copy download link",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "github.com/$activeRepo/releases/latest",
                                color = Color.White.copy(alpha = 0.92f),
                                fontFamily = DisplayLatinFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showProfileDialog) {
        var nameInput by remember { mutableStateOf(settings.displayName) }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text(strings.editProfile, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(strings.fanName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDisplayNameChange(nameInput)
                        showProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showProfileDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showLangDialog) {
        OptionPickerDialog(
            title = strings.language,
            options = listOf(AppLanguage.AR to strings.arabic, AppLanguage.EN to strings.english),
            selected = settings.language,
            onSelect = { onLanguageChange(it); showLangDialog = false },
            onDismiss = { showLangDialog = false },
            cancelLabel = strings.cancel
        )
    }
    if (showTimeDialog) {
        OptionPickerDialog(
            title = strings.matchTimes,
            options = listOf(true to strings.hour24, false to strings.hour12),
            selected = settings.use24HourTime,
            onSelect = { onUse24HourChange(it); showTimeDialog = false },
            onDismiss = { showTimeDialog = false },
            cancelLabel = strings.cancel
        )
    }
    if (showSortDialog) {
        OptionPickerDialog(
            title = strings.sortMatchesBy,
            options = listOf(
                SortMatchesMode.BY_LEAGUE to strings.byLeague,
                SortMatchesMode.BY_TIME to strings.byTime,
                SortMatchesMode.FAVORITES_FIRST to strings.favoritesFirst
            ),
            selected = settings.sortMode,
            onSelect = { onSortModeChange(it); showSortDialog = false },
            onDismiss = { showSortDialog = false },
            cancelLabel = strings.cancel
        )
    }
    if (showFontDialog) {
        OptionPickerDialog(
            title = strings.fontSize,
            options = listOf(0.92f to strings.small, 1.0f to strings.normal, 1.12f to strings.large),
            selected = settings.fontScale,
            onSelect = { onFontScaleChange(it); showFontDialog = false },
            onDismiss = { showFontDialog = false },
            cancelLabel = strings.cancel
        )
    }
    if (showUpdateDialog) {
        AppUpdateSettingsDialog(
            isAr = isAr,
            onDismiss = { showUpdateDialog = false }
        )
    }
    if (showAboutDialog) {
        AboutAppDialog(
            appName = strings.appName,
            createdBy = strings.createdBy,
            repoSlug = activeRepo,
            isAr = isAr,
            onShareApp = shareApp,
            onDismiss = { showAboutDialog = false }
        )
    }
    if (showPrivacyDialog) {
        PrivacyPolicyDialog(
            appName = strings.appName,
            isAr = isAr,
            onDismiss = { showPrivacyDialog = false }
        )
    }
}

@Composable
private fun SettingsRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    badgeColor: Color? = null,
    onClick: () -> Unit,
    tag: String = ""
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .let { if (tag.isNotEmpty()) it.testTag(tag) else it }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (subtitle != null) {
                if (badgeColor != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(badgeColor)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(subtitle, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(6.dp))
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsSwitchCard(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag(tag)
            )
        }
    }
}

@Composable
private fun <T> OptionPickerDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    cancelLabel: String
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(value) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = value == selected, onClick = { onSelect(value) })
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(cancelLabel) } }
    )
}

@Composable
private fun BrandStatBadge(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Text(
            text = value,
            fontFamily = DisplayLatinFontFamily,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1
        )
    }
}

@Composable
private fun FanStatMiniTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val clickableModifier = if (onClick != null) {
        modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    } else {
        modifier
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = clickableModifier.padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Text(
            text = value,
            fontFamily = DisplayLatinFontFamily,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

