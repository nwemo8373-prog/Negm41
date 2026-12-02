package com.example

import com.example.core.model.DeviceProfileCatalog
import com.example.core.security.KeystoreCryptoManager
import com.example.marketplace.ApkPackageValidator
import com.example.updater.GitHubReleaseService
import com.example.updater.VersionComparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class NegmCoreUnitTest {

    private val cryptoManager = KeystoreCryptoManager()

    @Test
    fun `device profile catalog includes all 6 required presets`() {
        val ids = DeviceProfileCatalog.presets.map { it.id }
        assertEquals(6, ids.size)
        assertTrue(ids.contains("samsung_s20_ultra"))
        assertTrue(ids.contains("samsung_s24_ultra"))
        assertTrue(ids.contains("samsung_s25_ultra"))
        assertTrue(ids.contains("pixel_8_pro"))
        assertTrue(ids.contains("pixel_9_pro"))
        assertTrue(ids.contains("generic_android"))
    }

    @Test
    fun `input validation and filename sanitization prevent unsafe values`() {
        assertNotNull(cryptoManager.validateEnvironmentInput("a", "Device", 1024L))
        assertNotNull(cryptoManager.validateEnvironmentInput("Valid Env", "D", 1024L))
        assertNotNull(cryptoManager.validateEnvironmentInput("Valid Env", "Device", 128L))
        assertNull(cryptoManager.validateEnvironmentInput("نجم العمل", "Galaxy S25 Ultra", 4096L))

        val sanitized = cryptoManager.sanitizeName("bad/name:with*illegal?chars")
        assertFalse(sanitized.contains("/"))
        assertFalse(sanitized.contains(":"))
        assertFalse(sanitized.contains("*"))
    }

    @Test
    fun `sha256 and hmac integrity signing detect tampering`() {
        val tempFile: File = createTempDirectory("negm_test").toFile().resolve("sample.bin")
        tempFile.writeBytes("NEGM_ISOLATED_DATA_V1".toByteArray())

        val sha = cryptoManager.computeSha256(tempFile)
        assertEquals(64, sha.length)
        assertTrue(ApkPackageValidator.isSha256FormatValid(sha))
        assertEquals(true, ApkPackageValidator.verifyChecksum(sha, sha.uppercase()))
        assertEquals(false, ApkPackageValidator.verifyChecksum(sha, "f".repeat(64)))

        val payload = "bkp_123|env_1|$sha|${tempFile.length()}"
        val (sig, _) = cryptoManager.signIntegrityPayload(payload)
        assertTrue(cryptoManager.verifyIntegrityPayload(payload, sig))
        assertFalse(cryptoManager.verifyIntegrityPayload("$payload-tampered", sig))
        tempFile.parentFile?.deleteRecursively()
    }

    @Test
    fun `github updater compares semantic versions and parses apk asset`() {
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
}
