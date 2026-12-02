package com.example

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WebsiteAndWorkflowTest {

    private fun resolveRepoFile(relativePath: String): File {
        val direct = File(relativePath)
        if (direct.exists()) return direct
        val parent = File("..", relativePath)
        if (parent.exists()) return parent
        return direct
    }

    @Test
    fun `website download page and script contain real GitHub Releases latest link and states`() {
        val downloadHtml = resolveRepoFile("website/download.html").readText()
        val mainJs = resolveRepoFile("website/js/main.js").readText()

        assertTrue(downloadHtml.contains("https://github.com/OWNER/REPOSITORY/releases/latest"))
        assertTrue(mainJs.contains("Download available"))
        assertTrue(mainJs.contains("Build in progress"))
        assertTrue(mainJs.contains("Build failed"))
        assertTrue(mainJs.contains("No published release"))
    }

    @Test
    fun `github workflows exist with required build and pages deploy configuration`() {
        val androidWorkflow = resolveRepoFile(".github/workflows/android-build.yml").readText()
        val pagesWorkflow = resolveRepoFile(".github/workflows/pages-deploy.yml").readText()

        assertTrue(androidWorkflow.contains("testDebugUnitTest"))
        assertTrue(androidWorkflow.contains("lintDebug"))
        assertTrue(androidWorkflow.contains("assembleDebug"))
        assertTrue(androidWorkflow.contains("upload-artifact"))
        assertTrue(androidWorkflow.contains("KEYSTORE_BASE64"))

        assertTrue(pagesWorkflow.contains("actions/upload-pages-artifact"))
        assertTrue(pagesWorkflow.contains("actions/deploy-pages"))
        assertTrue(pagesWorkflow.contains("path: 'website'"))
    }
}
