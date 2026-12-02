package com.example.marketplace

import android.content.Context
import android.net.Uri
import com.example.core.model.CatalogAppItem
import com.example.core.security.KeystoreCryptoManager
import com.example.storage.VirtualStorageManager
import com.example.virtualization.VirtualAppManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

sealed interface ApkDownloadState {
    data class Downloading(val bytesRead: Long, val totalBytes: Long, val progress: Float) : ApkDownloadState
    data class Verifying(val filePath: String) : ApkDownloadState
    data class Completed(
        val filePath: String,
        val sha256: String,
        val checksumMatched: Boolean?,
        val packageName: String,
        val versionName: String
    ) : ApkDownloadState
    data class Failed(val error: String) : ApkDownloadState
}

object ApkPackageValidator {
    fun isSha256FormatValid(sha256: String): Boolean =
        sha256.length == 64 && sha256.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }

    fun verifyChecksum(actualSha256: String, expectedSha256: String?): Boolean? {
        if (expectedSha256.isNullOrBlank()) return null
        return actualSha256.equals(expectedSha256.trim(), ignoreCase = true)
    }
}

class MarketplaceManager(
    private val context: Context,
    private val storageManager: VirtualStorageManager,
    private val appManager: VirtualAppManager,
    private val cryptoManager: KeystoreCryptoManager
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun getCatalog(): List<CatalogAppItem> = listOf(
        CatalogAppItem(
            id = "fdroid_client",
            name = "F-Droid",
            packageName = "org.fdroid.fdroid",
            versionName = "1.21.1",
            category = "App Store (FOSS)",
            license = "GPL-3.0",
            minSdk = 23,
            description = "مستودع تطبيقات مفتوحة المصدر وموثوق للتحقق من الحزم الرسمية.",
            officialStoreUrl = "https://f-droid.org/",
            directApkUrl = "https://f-droid.org/F-Droid.apk",
            expectedSha256 = null,
            estimatedSizeBytes = 12_500_000L
        ),
        CatalogAppItem(
            id = "whatsapp_official",
            name = "WhatsApp Messenger",
            packageName = "com.whatsapp",
            versionName = "Official Store",
            category = "Messaging & Bridge",
            license = "Proprietary (Official Store)",
            minSdk = 21,
            description = "النسخة الرسمية من واتساب — يدعم الربط الفوري مع جسر إشعارات نجم 24/7.",
            officialStoreUrl = "https://play.google.com/store/apps/details?id=com.whatsapp",
            directApkUrl = null,
            expectedSha256 = null,
            estimatedSizeBytes = 65_000_000L
        ),
        CatalogAppItem(
            id = "telegram_foss",
            name = "Telegram",
            packageName = "org.telegram.messenger",
            versionName = "Official Store",
            category = "Messaging & Bridge",
            license = "GPL-2.0 (Client)",
            minSdk = 21,
            description = "تيليجرام الرسمي — متوافق مع ترحيل الإشعارات لحظياً داخل بيئة نجم.",
            officialStoreUrl = "https://play.google.com/store/apps/details?id=org.telegram.messenger",
            directApkUrl = null,
            expectedSha256 = null,
            estimatedSizeBytes = 58_000_000L
        ),
        CatalogAppItem(
            id = "keepassdx",
            name = "KeePassDX",
            packageName = "com.kunzisoft.keepass.free",
            versionName = "Open Source",
            category = "Security",
            license = "GPL-3.0",
            minSdk = 21,
            description = "مدير كلمات مرور محلي مشفر بدون إنترنت متوافق مع ملفات KDBX.",
            officialStoreUrl = "https://f-droid.org/packages/com.kunzisoft.keepass.free/",
            directApkUrl = null,
            expectedSha256 = null,
            estimatedSizeBytes = 14_000_000L
        ),
        CatalogAppItem(
            id = "organic_maps",
            name = "Organic Maps",
            packageName = "app.organicmaps",
            versionName = "Open Source",
            category = "Offline Tools",
            license = "Apache-2.0",
            minSdk = 21,
            description = "خرائط وملاحة تعمل بالكامل بدون اتصال بالإنترنت وبخصوصية عالية.",
            officialStoreUrl = "https://f-droid.org/packages/app.organicmaps/",
            directApkUrl = null,
            expectedSha256 = null,
            estimatedSizeBytes = 62_000_000L
        ),
        CatalogAppItem(
            id = "termux_app",
            name = "Termux",
            packageName = "com.termux",
            versionName = "Open Source",
            category = "Developer",
            license = "GPL-3.0",
            minSdk = 24,
            description = "محاكي طرفية وبيئة لينكس متقدمة لأندرويد.",
            officialStoreUrl = "https://f-droid.org/packages/com.termux/",
            directApkUrl = null,
            expectedSha256 = null,
            estimatedSizeBytes = 32_000_000L
        )
    )

    fun downloadAndVerifyApk(
        envId: String,
        item: CatalogAppItem
    ): Flow<ApkDownloadState> = flow {
        val url = item.directApkUrl
        if (url.isNullOrBlank()) {
            emit(ApkDownloadState.Failed("هذا التطبيق يُثبت حصراً عبر رابط المتجر الرسمي لحماية الترخيص والتوقيع."))
            return@flow
        }

        val envRoot = storageManager.createVirtualStorage(envId, envId)
        val downloadsDir = File(envRoot, "downloads").apply { if (!exists()) mkdirs() }
        val safeFileName = cryptoManager.sanitizeName("${item.packageName}.apk", 80)
        val outFile = File(downloadsDir, safeFileName)
        val tempFile = File(downloadsDir, "$safeFileName.part")

        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "NEGM-Android-Client/1.0")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    emit(ApkDownloadState.Failed("فشل التنزيل: رمز الاستجابة ${response.code}"))
                    return@flow
                }
                val body = response.body ?: run {
                    emit(ApkDownloadState.Failed("استجابة التنزيل فارغة"))
                    return@flow
                }
                val total = body.contentLength().coerceAtLeast(1L)
                var readTotal = 0L
                val buffer = ByteArray(8192)

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        var bytes: Int
                        while (input.read(buffer).also { bytes = it } != -1) {
                            output.write(buffer, 0, bytes)
                            readTotal += bytes
                            val progress = (readTotal.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            emit(ApkDownloadState.Downloading(readTotal, total, progress))
                        }
                    }
                }
            }

            if (outFile.exists()) outFile.delete()
            tempFile.renameTo(outFile)

            emit(ApkDownloadState.Verifying(outFile.absolutePath))
            val actualSha = cryptoManager.computeSha256(outFile)
            val checksumMatched = ApkPackageValidator.verifyChecksum(actualSha, item.expectedSha256)
            if (checksumMatched == false) {
                outFile.delete()
                emit(ApkDownloadState.Failed("فشل التحقق من SHA-256! تم حذف الحزمة حمايةً للجهاز."))
                return@flow
            }

            val inspected = appManager.inspectApkArchive(outFile)
            val pkgName = inspected?.packageName?.takeIf { it != "unknown.package" } ?: item.packageName
            val verName = inspected?.versionName ?: item.versionName
            val perms = inspected?.permissions ?: emptyList()

            appManager.registerAppInEnvironment(
                envId = envId,
                packageName = pkgName,
                appName = item.name,
                versionName = verName,
                sourceType = "DOWNLOADED_VERIFIED_APK",
                sizeBytes = outFile.length(),
                sha256 = actualSha,
                permissions = perms,
                isNotificationBridged = false
            )

            emit(
                ApkDownloadState.Completed(
                    filePath = outFile.absolutePath,
                    sha256 = actualSha,
                    checksumMatched = checksumMatched,
                    packageName = pkgName,
                    versionName = verName
                )
            )
        } catch (t: Throwable) {
            tempFile.delete()
            emit(ApkDownloadState.Failed(t.localizedMessage ?: "حدث خطأ أثناء التنزيل"))
        }
    }.flowOn(Dispatchers.IO)

    suspend fun importLocalApkFromSaf(envId: String, uri: Uri): Result<String> {
        val imported = storageManager.importUriIntoSandbox(envId, uri, "downloads")
            .getOrElse { return Result.failure(it) }
        val file = File(imported.absolutePath)
        val inspected = appManager.inspectApkArchive(file)
            ?: return Result.failure(IllegalArgumentException("الملف المختار ليس حزمة APK صالحة"))

        appManager.registerAppInEnvironment(
            envId = envId,
            packageName = inspected.packageName,
            appName = inspected.appName,
            versionName = inspected.versionName,
            sourceType = "LOCAL_SAF_APK",
            sizeBytes = file.length(),
            sha256 = inspected.sha256,
            permissions = inspected.permissions,
            isNotificationBridged = false
        )
        return Result.success("${inspected.appName} (${inspected.packageName})")
    }
}
