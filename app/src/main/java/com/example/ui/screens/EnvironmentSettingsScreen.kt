package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.core.model.ReleaseCheckState
import com.example.data.preferences.NegmUserPreferences
import com.example.ui.components.GitHubUpdateAvailableBanner
import com.example.ui.components.NegmGraphiteCard
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CyanTech
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder

@Composable
fun EnvironmentSettingsScreen(
    prefs: NegmUserPreferences,
    isOnline: Boolean,
    releaseCheckState: ReleaseCheckState,
    nativeHookNote: String,
    isKeystoreAvailable: Boolean,
    onSaveGitHubRepo: (String, String) -> Unit,
    onCheckUpdates: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var ownerInput by remember(prefs.githubOwner) { mutableStateOf(prefs.githubOwner) }
    var repoInput by remember(prefs.githubRepo) { mutableStateOf(prefs.githubRepo) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 760.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "إعدادات نجم وتحديثات GitHub",
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite
            )

            // GitHub Releases Integration Card
            NegmGraphiteCard(highlightBorder = true) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = CrimsonBright)
                    Text("ربط GitHub Releases والتحديث التلقائي", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "الإصدار المثبت حالياً: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}). عند نشر إصدار جديد على GitHub سيظهر للمستخدم في النسخة القديمة زر 'تحديث الآن' مع رابط التنزيل المباشر.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ownerInput,
                        onValueChange = { ownerInput = it },
                        label = { Text("GitHub Owner") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("github_owner_input")
                    )
                    OutlinedTextField(
                        value = repoInput,
                        onValueChange = { repoInput = it },
                        label = { Text("Repository") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("github_repo_input")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSaveGitHubRepo(ownerInput, repoInput) },
                        modifier = Modifier.weight(1f).testTag("save_github_repo_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                    ) {
                        Text("حفظ وفحص التحديثات")
                    }
                    OutlinedButton(
                        onClick = onCheckUpdates,
                        enabled = isOnline,
                        modifier = Modifier.weight(1f).testTag("check_updates_button"),
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Text(if (isOnline) "فحص الآن" else "أوفلاين", color = PureWhite)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                when (releaseCheckState) {
                    is ReleaseCheckState.Idle -> Unit
                    is ReleaseCheckState.Checking -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = CrimsonRed)
                            Text("جاري الاتصال بـ GitHub Releases...", style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                        }
                    }
                    is ReleaseCheckState.UpdateAvailable -> {
                        GitHubUpdateAvailableBanner(
                            release = releaseCheckState.release,
                            onUpdateNow = { url -> openExternalUrl(context, url) }
                        )
                    }
                    is ReleaseCheckState.UpToDate -> {
                        Text(
                            text = "✓ أنت تستخدم أحدث إصدار منشور (${releaseCheckState.release.tagName}).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldOnline
                        )
                    }
                    is ReleaseCheckState.NoPublishedRelease -> {
                        Text(
                            text = "لا يوجد إصدار منشور بعد في ${releaseCheckState.repoSlug}. انشر Tag (مثل v1.1.0) ليعمل التحديث التلقائي.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AmberWarning
                        )
                    }
                    is ReleaseCheckState.NotConfigured -> {
                        Text(releaseCheckState.message, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                    }
                    is ReleaseCheckState.Error -> {
                        Text(releaseCheckState.message, style = MaterialTheme.typography.bodyMedium, color = CrimsonBright)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                val latestUrl = "https://github.com/${ownerInput.trim().ifBlank { "OWNER" }}/${repoInput.trim().ifBlank { "REPOSITORY" }}/releases/latest"
                OutlinedButton(
                    onClick = { openExternalUrl(context, latestUrl) },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("فتح صفحة GitHub Releases", color = PureWhite)
                }
            }

            // Security & Keystore Status
            NegmGraphiteCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = CyanTech)
                    Text("الأمان والتشفير المحلي", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Android Keystore HMAC-SHA256: ${if (isKeystoreAvailable) "مفعل ومدعوم على الجهاز" else "وضع التوافق البرمجي"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EmeraldOnline
                )
                Text(
                    text = "الخصوصية: لا يطلب التطبيق صلاحية Root ولا يمس ملفاتك أو صورك أو رسائلك الشخصية.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver
                )
            }

            // Offline Documentation Card
            NegmGraphiteCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Book, contentDescription = null, tint = CrimsonBright)
                    Text("التوثيق المحلي (يعمل بدون إنترنت)", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "• المحرك الافتراضي: $nativeHookNote",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "• المجلد المستقل: استخدم زر اختيار المجلد الداخلي داخل مساحة العمل لإنشاء مجلد NEGM_Isolated_* المعزول عبر SAF دون صلاحيات تخزين شاملة.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "• الإشعارات 24/7: فعّل إذن Notification Access واستثناء البطارية لضمان استمرار ترحيل إشعارات واتساب والتطبيقات على مدار الساعة.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver
                )
            }
        }
    }
}
