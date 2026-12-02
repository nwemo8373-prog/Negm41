package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.EnvironmentStatus
import com.example.core.security.KeystoreCryptoManager
import com.example.data.local.NegmDatabase
import com.example.marketplace.ApkPackageValidator
import com.example.storage.VirtualStorageManager
import com.example.updater.GitHubReleaseService
import com.example.updater.VersionComparator
import com.example.virtualization.CompatibilityWorkspaceEngineAdapter
import com.example.virtualization.VirtualEnvironmentManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NegmCoreSuiteTest {

    private lateinit var context: Context
    private lateinit var db: NegmDatabase
    private lateinit var cryptoManager: KeystoreCryptoManager
    private lateinit var storageManager: VirtualStorageManager
    private lateinit var envManager: VirtualEnvironmentManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, NegmDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        cryptoManager = KeystoreCryptoManager()
        storageManager = VirtualStorageManager(context, cryptoManager)
        val adapter = CompatibilityWorkspaceEngineAdapter(storageManager)
        envManager = VirtualEnvironmentManager(
            environmentDao = db.environmentDao(),
            appDao = db.appDao(),
            backupDao = db.backupDao(),
            journalDao = db.operationJournalDao(),
            storageManager = storageManager,
            engineAdapter = adapter,
            cryptoManager = cryptoManager
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `environment creation, lifecycle transitions, and isolated deletion work offline`() = runTest {
        val created = envManager.createEnvironment(
            environmentName = "بيئة الاختبار",
            displayName = "Galaxy S25 Ultra",
            profileId = "samsung_s25_ultra"
        ).getOrThrow()

        assertEquals(EnvironmentStatus.CREATED, envManager.getEnvironmentStatus(created.id))
        assertTrue(storageManager.getEnvironmentRoot(created.id).exists())

        val started = envManager.startEnvironment(created.id).getOrThrow()
        assertEquals(EnvironmentStatus.RUNNING, started)

        val paused = envManager.pauseEnvironment(created.id).getOrThrow()
        assertEquals(EnvironmentStatus.PAUSED, paused)

        val stopped = envManager.stopEnvironment(created.id).getOrThrow()
        assertEquals(EnvironmentStatus.STOPPED, stopped)

        envManager.deleteEnvironment(created.id).getOrThrow()
        assertNull(envManager.getEnvironmentStatus(created.id))
        assertFalse(storageManager.getEnvironmentRoot(created.id).exists())
    }

    @Test
    fun `storage isolation, backup creation, integrity check, and restore succeed`() = runTest {
        val env = envManager.createEnvironment(
            environmentName = "خزنة نجم",
            displayName = "Pixel 9 Pro",
            profileId = "pixel_9_pro"
        ).getOrThrow()

        val savedFile = storageManager.createSandboxFile(
            envId = env.id,
            category = "documents",
            fileName = "secret_note.txt",
            content = "isolated-payload-123"
        )
        assertTrue(File(savedFile.absolutePath).exists())
        assertTrue(storageManager.calculateUsage(env.id) > 0L)

        val backup = envManager.backupEnvironment(env.id).getOrThrow()
        assertTrue(File(backup.archivePath).exists())
        assertEquals(64, backup.sha256.length)

        // Delete file inside sandbox and verify restore recovers it
        assertTrue(storageManager.deleteSandboxFile(env.id, savedFile.relativePath))
        assertFalse(File(savedFile.absolutePath).exists())

        val restoredCount = envManager.restoreEnvironment(backup.id).getOrThrow()
        assertTrue(restoredCount >= 1)
        assertTrue(File(savedFile.absolutePath).exists())
        assertEquals("isolated-payload-123", File(savedFile.absolutePath).readText())
    }

    @Test
    fun `app package checksum validation and github updater version detection`() {
        val sampleBytes = "apk-binary-content".toByteArray()
        val sha = cryptoManager.computeSha256(sampleBytes)
        assertTrue(ApkPackageValidator.isSha256FormatValid(sha))
        assertEquals(true, ApkPackageValidator.verifyChecksum(sha, sha.uppercase()))
        assertEquals(false, ApkPackageValidator.verifyChecksum(sha, "0".repeat(64)))

        assertTrue(VersionComparator.isRemoteNewer("v1.2.0", "1.0"))
        assertTrue(VersionComparator.isRemoteNewer("2.0.1", "2.0.0"))
        assertFalse(VersionComparator.isRemoteNewer("v1.0.0", "1.0"))

        val service = GitHubReleaseService()
        val json = """
            {
              "tag_name": "v2.1.0",
              "name": "NEGM v2.1.0",
              "body": "24/7 Notification Bridge & SAF Vault",
              "published_at": "2026-12-01T12:00:00Z",
              "html_url": "https://github.com/negm/repo/releases/tag/v2.1.0",
              "assets": [
                {
                  "name": "negm-v2.1.0-release.apk",
                  "browser_download_url": "https://github.com/negm/repo/releases/download/v2.1.0/negm-v2.1.0-release.apk",
                  "size": 15420000
                }
              ]
            }
        """.trimIndent()
        val release = service.parseReleaseJson(json, "1.0")
        assertTrue(release.isNewerThanInstalled)
        assertEquals("negm-v2.1.0-release.apk", release.apkAssetName)
        assertNotNull(release.apkDownloadUrl)
    }

    @Test
    fun `app name matches user localized requirement`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("نجم بيئة معزولة", appName)
    }
}
