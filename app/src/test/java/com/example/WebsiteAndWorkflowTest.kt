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
        val androidWorkflow = resolveRepoFile(".github/workflows/build-apk.yml").readText()
        val pagesWorkflow = resolveRepoFile(".github/workflows/pages-deploy.yml").readText()

        assertTrue(androidWorkflow.contains("actions/checkout@v6"))
        assertTrue(androidWorkflow.contains("actions/setup-java@v5"))
        assertTrue(androidWorkflow.contains("gradle/actions/setup-gradle@v6"))
        assertTrue(androidWorkflow.contains("actions/upload-artifact@v7"))
        assertTrue(androidWorkflow.contains("gradle :app:testDebugUnitTest"))
        assertTrue(androidWorkflow.contains("gradle :app:lintDebug"))
        assertTrue(androidWorkflow.contains("gradle :app:assembleDebug"))
        assertTrue(androidWorkflow.contains("gh release"))

        assertTrue(pagesWorkflow.contains("actions/upload-pages-artifact@v4"))
        assertTrue(pagesWorkflow.contains("actions/deploy-pages@v4"))
        assertTrue(pagesWorkflow.contains("path: 'website'"))
    }
}
