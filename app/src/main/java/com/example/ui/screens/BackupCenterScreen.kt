package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.BackupRecord
import com.example.core.model.OperationJournalEntry
import com.example.core.model.StorageInspection
import com.example.core.model.VirtualEnvironment
import com.example.ui.components.NegmGraphiteCard
import com.example.ui.components.formatBytes
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CyanTech
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder

@Composable
fun BackupCenterScreen(
    activeEnv: VirtualEnvironment?,
    storageInspection: StorageInspection?,
    backups: List<BackupRecord>,
    interruptedOperations: List<OperationJournalEntry>,
    onCreateBackup: (String) -> Unit,
    onRestoreBackup: (String) -> Unit,
    onExportBackupToSaf: (BackupRecord, Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingExportRecord by remember { mutableStateOf<BackupRecord?>(null) }

    val exportSafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        val rec = pendingExportRecord
        if (uri != null && rec != null) {
            onExportBackupToSaf(rec, uri)
        }
        pendingExportRecord = null
    }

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
                text = "مركز النسخ الاحتياطي والاستعادة",
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite
            )

            if (interruptedOperations.isNotEmpty()) {
                NegmGraphiteCard(highlightBorder = true) {
                    Text(
                        text = "عمليات قيد الاسترداد (${interruptedOperations.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = AmberWarning
                    )
                    interruptedOperations.forEach { op ->
                        Text("${op.operationType}: ${op.details}", style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                    }
                }
            }

            NegmGraphiteCard(highlightBorder = true) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = EmeraldOnline)
                    Text("نسخ احتياطي موثق بـ SHA-256 و Android Keystore", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (activeEnv != null) {
                        "البيئة المحددة: ${activeEnv.environmentName} • الحجم الحالي: ${formatBytes(storageInspection?.usedBytes ?: 0L)}"
                    } else {
                        "اختر أو أنشئ بيئة لإنشاء نسخة احتياطية."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { activeEnv?.let { onCreateBackup(it.id) } },
                    enabled = activeEnv != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_backup_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) {
                    Icon(Icons.Rounded.Backup, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("إنشاء نسخة احتياطية للبيئة الحالية")
                }
            }

            Text(
                text = "سجل النسخ الاحتياطية (${backups.size})",
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite
            )

            if (backups.isEmpty()) {
                NegmGraphiteCard {
                    Text(
                        text = "لا توجد نسخ احتياطية محفوظة بعد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver
                    )
                }
            } else {
                backups.forEach { record ->
                    NegmGraphiteCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(record.environmentName, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text(
                                text = formatBytes(record.sizeBytes),
                                style = MaterialTheme.typography.labelMedium,
                                color = CrimsonBright
                            )
                        }
                        Text(
                            text = "${record.id} • ${formatTimestamp(record.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSilver
                        )
                        Text(
                            text = "SHA-256: ${record.sha256.take(24)}... • Keystore: ${if (record.keystoreBacked) "Hardware" else "HMAC"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanTech
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onRestoreBackup(record.id) },
                                modifier = Modifier.weight(1f).testTag("restore_backup_${record.id}"),
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                            ) {
                                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("استعادة")
                            }
                            OutlinedButton(
                                onClick = {
                                    pendingExportRecord = record
                                    exportSafLauncher.launch(null)
                                },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Icon(Icons.Rounded.SaveAlt, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("تصدير SAF", color = PureWhite)
                            }
                        }
                    }
                }
            }
        }
    }
}
