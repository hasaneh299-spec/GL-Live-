package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.ads.AdMobConsentManager
import com.example.ui.theme.DisplayLatinFontFamily

@Composable
fun AboutAppDialog(
    appName: String,
    createdBy: String,
    repoSlug: String,
    isAr: Boolean,
    onShareApp: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("about_app_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = if (isAr) "حول $appName" else "About $appName",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AboutInfoRow(
                            label = if (isAr) "الإصدار" else "Version",
                            value = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            useLatin = true
                        )
                        AboutInfoRow(
                            label = if (isAr) "المطوّر" else "Developer",
                            value = createdBy,
                            useLatin = true
                        )
                        AboutInfoRow(
                            label = if (isAr) "المستودع" else "Repository",
                            value = repoSlug,
                            useLatin = true
                        )
                    }
                }
                Text(
                    text = if (isAr) {
                        "تطبيق لمتابعة نتائج المباريات المباشرة، الترتيب، التشكيلات، الإحصائيات، أخبار كرة القدم، الانتقالات، والتنبيهات الفورية."
                    } else {
                        "Follow live football scores, standings, lineups, stats, news, transfers, and instant alerts."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = if (isAr) {
                        "إخلاء مسؤولية: جميع أسماء الأندية والشعارات والعلامات التجارية تعود لأصحابها وتُستخدم لأغراض عرض النتائج والمعلومات الرياضية فقط."
                    } else {
                        "Disclaimer: All club names, crests, and trademarks belong to their respective owners and are shown strictly for live scores and sports information."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onShareApp()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("about_share_app_button")
            ) {
                Text(if (isAr) "مشاركة التطبيق" else "Share App")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("about_close_button")
            ) {
                Text(if (isAr) "إغلاق" else "Close")
            }
        }
    )
}

@Composable
fun PrivacyPolicyDialog(
    appName: String,
    isAr: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val privacyOptionsRequired by AdMobConsentManager.isPrivacyOptionsRequired.collectAsStateWithLifecycle()

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("privacy_policy_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.PrivacyTip,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = if (isAr) "سياسة الخصوصية" else "Privacy Policy",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PrivacyBulletSection(
                    title = if (isAr) "لا يوجد حساب أو تسجيل دخول" else "No Account Required",
                    body = if (isAr) {
                        "لا يطلب $appName إنشاء حساب ولا يخزّن بياناتك الشخصية على خوادم خاصة بنا."
                    } else {
                        "$appName does not require an account and does not store personal data on our own servers."
                    }
                )
                PrivacyBulletSection(
                    title = if (isAr) "التخزين المحلي" else "Local Device Storage",
                    body = if (isAr) {
                        "تُحفَظ تفضيلاتك (اللغة، الوضع الداكن، الفرق المفضلة، الأخبار المحفوظة، وإعدادات التنبيهات) محلياً على جهازك فقط."
                    } else {
                        "Your preferences (language, dark mode, favorites, saved articles, and alert settings) stay locally on your device."
                    }
                )
                PrivacyBulletSection(
                    title = if (isAr) "الإشعارات والإنترنت" else "Network & Notifications",
                    body = if (isAr) {
                        "يستخدم التطبيق الإنترنت لجلب النتائج المباشرة والأخبار، ويطلب إذن الإشعارات فقط لتنبيهات الأهداف وبداية المباريات عند تفعيلها."
                    } else {
                        "Internet access is used solely to fetch live scores and news. Notification permission is optional and used only for goal and kickoff alerts."
                    }
                )
                PrivacyBulletSection(
                    title = if (isAr) "الإعلانات (Google AdMob)" else "Advertising (Google AdMob)",
                    body = if (isAr) {
                        "قد يعرض التطبيق إعلانات بانر وإعلانات بينية متباعدة عبر خدمة Google AdMob مع احترام موافقة المستخدم وسياسة خصوصية Google. جميع خدمات $appName مجانية بدون إعلانات بمكافأة."
                    } else {
                        "The app may display banner and occasional interstitial ads through Google AdMob while respecting user consent and Google's privacy policy. All $appName features remain free with no rewarded ads."
                    }
                )
                PrivacyBulletSection(
                    title = if (isAr) "تحديثات التطبيق" else "App Updates",
                    body = if (isAr) {
                        "يتم فحص التحديثات وتنزيل ملف APK مباشرة من مستودع GitHub الرسمي للتطبيق دون أذونات تثبيت داخلية خطيرة."
                    } else {
                        "Update checks and APK downloads are handled directly through the app's GitHub Releases page without intrusive install permissions."
                    }
                )
                Spacer(Modifier.height(2.dp))
            }
        },
        dismissButton = if (privacyOptionsRequired) {
            {
                TextButton(
                    onClick = {
                        val activity = context as? Activity
                        if (activity != null) {
                            AdMobConsentManager.showPrivacyOptionsForm(activity)
                        }
                    },
                    modifier = Modifier.testTag("privacy_ad_options_button")
                ) {
                    Text(if (isAr) "خيارات خصوصية الإعلانات" else "Ad Privacy Options")
                }
            }
        } else {
            null
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("privacy_accept_button")
            ) {
                Text(if (isAr) "حسناً" else "Got it")
            }
        }
    )
}

@Composable
private fun AboutInfoRow(
    label: String,
    value: String,
    useLatin: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (useLatin) DisplayLatinFontFamily else null,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PrivacyBulletSection(
    title: String,
    body: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 18.sp
        )
    }
}
