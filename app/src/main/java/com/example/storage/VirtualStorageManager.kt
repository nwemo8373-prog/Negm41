package com.example.storage

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import com.example.core.model.BackupRecord
import com.example.core.model.SafDocumentItem
import com.example.core.model.StorageInspection
import com.example.core.model.VirtualFileItem
import com.example.core.security.KeystoreCryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class VirtualStorageManager(
    private val context: Context,
    private val cryptoManager: KeystoreCryptoManager
) {
    private val workspacesRoot: File
        get() = File(context.filesDir, "negm_workspaces").apply { if (!exists()) mkdirs() }

    private val backupsRoot: File
        get() = File(context.filesDir, "negm_backups").apply { if (!exists()) mkdirs() }

    private val subCategories = listOf("documents", "media", "downloads", "app_data")

    fun getEnvironmentRoot(envId: String): File {
        val safeId = cryptoManager.sanitizeName(envId, 64)
        return File(workspacesRoot, safeId)
    }

    suspend fun createVirtualStorage(envId: String, envName: String): File =
        withContext(Dispatchers.IO) {
            val envRoot = getEnvironmentRoot(envId)
            if (!envRoot.exists()) envRoot.mkdirs()
            subCategories.forEach { category ->
                val dir = File(envRoot, category)
                if (!dir.exists()) dir.mkdirs()
            }
            val metaFile = File(envRoot, "workspace_manifest.json")
            if (!metaFile.exists()) {
                val json = JSONObject().apply {
                    put("environmentId", envId)
                    put("environmentName", envName)
                    put("isolationBoundary", "APP_PRIVATE_SANDBOX")
                    put("createdAt", System.currentTimeMillis())
                }
                metaFile.writeText(json.toString(2))
            }
            envRoot
        }

    suspend fun inspectStorage(envId: String, quotaMb: Long): StorageInspection =
        withContext(Dispatchers.IO) {
            val envRoot = getEnvironmentRoot(envId)
            if (!envRoot.exists()) {
                return@withContext StorageInspection(
                    environmentId = envId,
                    rootPath = envRoot.absolutePath,
                    usedBytes = 0L,
                    quotaBytes = quotaMb * 1024L * 1024L,
                    fileCount = 0,
                    categoryBreakdownBytes = subCategories.associateWith { 0L }
                )
            }
            val breakdown = mutableMapOf<String, Long>()
            var totalBytes = 0L
            var count = 0
            subCategories.forEach { cat ->
                val catDir = File(envRoot, cat)
                val (bytes, files) = measureDirectory(catDir)
                breakdown[cat] = bytes
                totalBytes += bytes
                count += files
            }
            val manifest = File(envRoot, "workspace_manifest.json")
            if (manifest.exists()) {
                totalBytes += manifest.length()
                count += 1
            }
            StorageInspection(
                environmentId = envId,
                rootPath = envRoot.absolutePath,
                usedBytes = totalBytes,
                quotaBytes = quotaMb * 1024L * 1024L,
                fileCount = count,
                categoryBreakdownBytes = breakdown
            )
        }

    suspend fun calculateUsage(envId: String): Long = withContext(Dispatchers.IO) {
        val envRoot = getEnvironmentRoot(envId)
        if (!envRoot.exists()) 0L else measureDirectory(envRoot).first
    }

    suspend fun listFiles(envId: String, subPath: String = ""): List<VirtualFileItem> =
        withContext(Dispatchers.IO) {
            val envRoot = getEnvironmentRoot(envId)
            if (!envRoot.exists()) return@withContext emptyList()
            val targetDir = resolveSafeChild(envRoot, subPath) ?: return@withContext emptyList()
            if (!targetDir.exists() || !targetDir.isDirectory) return@withContext emptyList()

            targetDir.listFiles()
                ?.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
                ?.map { file ->
                    val rel = file.relativeTo(envRoot).path
                    VirtualFileItem(
                        name = file.name,
                        absolutePath = file.absolutePath,
                        relativePath = rel,
                        isDirectory = file.isDirectory,
                        sizeBytes = if (file.isDirectory) measureDirectory(file).first else file.length(),
                        lastModified = file.lastModified(),
                        sha256 = if (file.isFile && file.length() <= 20L * 1024L * 1024L) {
                            runCatching { cryptoManager.computeSha256(file) }.getOrDefault("")
                        } else ""
                    )
                } ?: emptyList()
        }

    suspend fun createSandboxFile(
        envId: String,
        category: String,
        fileName: String,
        content: String
    ): VirtualFileItem = withContext(Dispatchers.IO) {
        val envRoot = createVirtualStorage(envId, envId)
        val safeCat = if (category in subCategories) category else "documents"
        val safeName = cryptoManager.sanitizeName(fileName, 80)
        val target = File(File(envRoot, safeCat), safeName)
        target.writeText(content)
        VirtualFileItem(
            name = target.name,
            absolutePath = target.absolutePath,
            relativePath = target.relativeTo(envRoot).path,
            isDirectory = false,
            sizeBytes = target.length(),
            lastModified = target.lastModified(),
            sha256 = cryptoManager.computeSha256(target)
        )
    }

    suspend fun importUriIntoSandbox(
        envId: String,
        sourceUri: Uri,
        targetCategory: String = "downloads"
    ): Result<VirtualFileItem> = withContext(Dispatchers.IO) {
        runCatching {
            val envRoot = createVirtualStorage(envId, envId)
            val safeCat = if (targetCategory in subCategories) targetCategory else "downloads"
            val displayName = resolveDisplayName(sourceUri) ?: "imported_${System.currentTimeMillis()}"
            val safeName = cryptoManager.sanitizeName(displayName, 90)
            val destFile = File(File(envRoot, safeCat), safeName)

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("تعذر قراءة الملف المختار عبر SAF")

            VirtualFileItem(
                name = destFile.name,
                absolutePath = destFile.absolutePath,
                relativePath = destFile.relativeTo(envRoot).path,
                isDirectory = false,
                sizeBytes = destFile.length(),
                lastModified = destFile.lastModified(),
                sha256 = cryptoManager.computeSha256(destFile)
            )
        }
    }

    suspend fun deleteSandboxFile(envId: String, relativePath: String): Boolean =
        withContext(Dispatchers.IO) {
            val envRoot = getEnvironmentRoot(envId)
            val target = resolveSafeChild(envRoot, relativePath) ?: return@withContext false
            if (target.canonicalPath == envRoot.canonicalPath) return@withContext false
            if (target.name == "workspace_manifest.json") return@withContext false
            target.deleteRecursively()
        }

    suspend fun deleteEnvironmentStorage(envId: String): Boolean = withContext(Dispatchers.IO) {
        val envRoot = getEnvironmentRoot(envId)
        if (!envRoot.exists()) true else envRoot.deleteRecursively()
    }

    suspend fun backupFiles(envId: String, envName: String): Result<BackupRecord> =
        withContext(Dispatchers.IO) {
            runCatching {
                val envRoot = createVirtualStorage(envId, envName)
                val backupId = "bkp_${UUID.randomUUID().toString().take(8)}"
                val safeEnvName = cryptoManager.sanitizeName(envName, 24).replace(" ", "_")
                val archiveFile = File(backupsRoot, "${safeEnvName}_${backupId}.zip")

                ZipOutputStream(BufferedOutputStream(FileOutputStream(archiveFile))).use { zipOut ->
                    envRoot.walkTopDown().filter { it.isFile }.forEach { file ->
                        val entryName = file.relativeTo(envRoot).path.replace("\\", "/")
                        zipOut.putNextEntry(ZipEntry(entryName))
                        BufferedInputStream(FileInputStream(file)).use { it.copyTo(zipOut) }
                        zipOut.closeEntry()
                    }
                }

                val sha256 = cryptoManager.computeSha256(archiveFile)
                val payload = "$backupId|$envId|$sha256|${archiveFile.length()}"
                val (hmac, hardwareBacked) = cryptoManager.signIntegrityPayload(payload)

                BackupRecord(
                    id = backupId,
                    environmentId = envId,
                    environmentName = envName,
                    archivePath = archiveFile.absolutePath,
                    sizeBytes = archiveFile.length(),
                    sha256 = sha256,
                    hmacSignature = hmac,
                    keystoreBacked = hardwareBacked,
                    createdAt = System.currentTimeMillis(),
                    status = "VERIFIED"
                )
            }
        }

    suspend fun restoreFiles(record: BackupRecord): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val archiveFile = File(record.archivePath)
            require(archiveFile.exists()) { "ملف النسخة الاحتياطية غير موجود على الجهاز" }

            val actualSha256 = cryptoManager.computeSha256(archiveFile)
            require(actualSha256 == record.sha256) {
                "فشل التحقق من سلامة النسخة (SHA-256 mismatch)"
            }

            val payload = "${record.id}|${record.environmentId}|${record.sha256}|${record.sizeBytes}"
            if (record.hmacSignature.isNotBlank()) {
                require(cryptoManager.verifyIntegrityPayload(payload, record.hmacSignature)) {
                    "فشل التحقق من التوقيع الأمني (Keystore HMAC mismatch)"
                }
            }

            val envRoot = createVirtualStorage(record.environmentId, record.environmentName)
            val canonicalRoot = envRoot.canonicalPath
            var restoredCount = 0

            ZipInputStream(BufferedInputStream(FileInputStream(archiveFile))).use { zipIn ->
                var entry: ZipEntry? = zipIn.nextEntry
                while (entry != null) {
                    val outFile = File(envRoot, entry.name)
                    // Zip Slip protection
                    if (!outFile.canonicalPath.startsWith(canonicalRoot + File.separator)) {
                        throw SecurityException("Blocked unsafe ZIP entry path: ${entry.name}")
                    }
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { zipIn.copyTo(it) }
                        restoredCount++
                    }
                    zipIn.closeEntry()
                    entry = zipIn.nextEntry
                }
            }
            restoredCount
        }
    }

    suspend fun exportBackupToSafUri(record: BackupRecord, destTreeUri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val archiveFile = File(record.archivePath)
                require(archiveFile.exists()) { "Archive not found" }
                val rootDoc = DocumentFile.fromTreeUri(context, destTreeUri)
                    ?: error("تعذر فتح المجلد عبر SAF")
                val folderName = "NEGM_Backups"
                val backupDir = rootDoc.findFile(folderName)?.takeIf { it.isDirectory }
                    ?: rootDoc.createDirectory(folderName)
                    ?: error("تعذر إنشاء مجلد النسخ الاحتياطي المستقل")
                val docFile = backupDir.createFile("application/zip", archiveFile.name)
                    ?: error("تعذر إنشاء ملف النسخة الاحتياطية")
                context.contentResolver.openOutputStream(docFile.uri)?.use { out ->
                    archiveFile.inputStream().use { it.copyTo(out) }
                } ?: error("تعذر الكتابة إلى المجلد المختار")
                docFile.name ?: archiveFile.name
            }
        }

    suspend fun listSafDirectory(treeUri: Uri): Result<List<SafDocumentItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val treeDoc = DocumentFile.fromTreeUri(context, treeUri)
                    ?: error("المجلد المختار غير صالح")
                treeDoc.listFiles()
                    .sortedWith(compareBy<DocumentFile> { !it.isDirectory }.thenBy { (it.name ?: "").lowercase() })
                    .map { doc ->
                        SafDocumentItem(
                            name = doc.name ?: "Unnamed",
                            uriString = doc.uri.toString(),
                            isDirectory = doc.isDirectory,
                            sizeBytes = if (doc.isDirectory) 0L else doc.length(),
                            mimeType = doc.type
                        )
                    }
            }
        }

    /**
     * Creates an independent isolated folder inside the user-granted internal storage directory
     * without modifying or deleting any existing files belonging to other applications.
     */
    suspend fun createIndependentSafFolder(treeUri: Uri, envName: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val treeDoc = DocumentFile.fromTreeUri(context, treeUri)
                    ?: error("يرجى منح إذن الوصول لمجلد عبر نظام الملفات أولاً")
                val safeEnv = cryptoManager.sanitizeName(envName, 30).replace(" ", "_")
                val independentFolderName = "NEGM_Isolated_$safeEnv"

                val existing = treeDoc.findFile(independentFolderName)
                val targetFolder = if (existing != null && existing.isDirectory) {
                    existing
                } else {
                    treeDoc.createDirectory(independentFolderName)
                        ?: error("تعذر إنشاء المجلد المستقل داخل المسار المختار")
                }

                // Create standard isolated sub-folders inside the independent folder
                listOf("Documents", "Media", "Downloads", "Backups").forEach { sub ->
                    if (targetFolder.findFile(sub) == null) {
                        targetFolder.createDirectory(sub)
                    }
                }

                // Place a .nomedia marker and isolation marker file
                if (targetFolder.findFile(".nomedia") == null) {
                    targetFolder.createFile("application/octet-stream", ".nomedia")
                }
                if (targetFolder.findFile("NEGM_ISOLATION_INFO.txt") == null) {
                    targetFolder.createFile("text/plain", "NEGM_ISOLATION_INFO.txt")?.let { infoDoc ->
                        context.contentResolver.openOutputStream(infoDoc.uri)?.use { out ->
                            val text = """
                                NEGM Isolated Workspace Folder
                                Environment: $envName
                                Created: ${System.currentTimeMillis()}
                                This folder is strictly independent from other host applications.
                            """.trimIndent()
                            out.write(text.toByteArray(Charsets.UTF_8))
                        }
                    }
                }

                independentFolderName
            }
        }

    private fun resolveSafeChild(root: File, relativePath: String): File? {
        if (relativePath.isBlank()) return root
        val candidate = File(root, relativePath)
        val rootCanonical = root.canonicalPath
        val candCanonical = candidate.canonicalPath
        return if (candCanonical == rootCanonical || candCanonical.startsWith(rootCanonical + File.separator)) {
            candidate
        } else {
            null
        }
    }

    private fun measureDirectory(dir: File): Pair<Long, Int> {
        if (!dir.exists()) return 0L to 0
        var bytes = 0L
        var count = 0
        dir.walkTopDown().filter { it.isFile }.forEach {
            bytes += it.length()
            count++
        }
        return bytes to count
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        } catch (_: Throwable) {
            uri.lastPathSegment
        }
    }
}
