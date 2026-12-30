package app.com.tmlpocket.feature.renderers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class RendererPluginDownloaderTest {
    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun openZipAssetReadsPrefixedAndUnprefixedPathsAndClosesZipCleanly() {
        val apk = temp.newFile("tml-angle-arm64.apk")
        ZipOutputStream(FileOutputStream(apk)).use { zip ->
            zip.putNextEntry(ZipEntry("assets/tml-renderer/manifest.json"))
            zip.write("""{"protocolVersion":1,"renderers":[]}""".toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("assets/tml-renderer/arm64-v8a/libGLESv2_angle.so"))
            zip.write("elf-bytes".toByteArray())
            zip.closeEntry()
        }

        val manifest = DownloadedRendererPluginPackageSource.openZipAsset(
            apk,
            "assets/tml-renderer/manifest.json",
        ).bufferedReader().use { it.readText() }
        assertTrue(manifest.contains("\"protocolVersion\":1"))

        val lib = DownloadedRendererPluginPackageSource.openZipAsset(
            apk,
            "tml-renderer/arm64-v8a/libGLESv2_angle.so",
        ).bufferedReader().use { it.readText() }
        assertEquals("elf-bytes", lib)
    }

    @Test
    fun fallbackCatalogProvidesValidHttpsUrlsAndSha256Checksums() {
        val catalog = RendererPluginDownloader.fallbackCatalog()
        assertEquals(5, catalog.size)
        val shaRe = Regex("^[0-9a-f]{64}$")
        for (plugin in catalog) {
            assertTrue(plugin.downloadUrl.startsWith("https://github.com/FireworkSky/tML-Pocket-Renderers/"))
            assertTrue(plugin.sha256 != null && shaRe.matches(plugin.sha256))
            assertTrue(plugin.sizeBytes > 0L)
        }
    }

    @Test
    fun validatesSafeAssetNamesAndAllowedGitHubHosts() {
        assertTrue(RendererPluginDownloader.isSafeAssetName("tml-dxvk-arm64.apk"))
        assertFalse(RendererPluginDownloader.isSafeAssetName("../evil.apk"))
        assertFalse(RendererPluginDownloader.isSafeAssetName("dir/evil.apk"))
        assertFalse(RendererPluginDownloader.isSafeAssetName("dir\\evil.apk"))
        assertFalse(RendererPluginDownloader.isSafeAssetName("not-an-apk.zip"))

        assertTrue(RendererPluginDownloader.isAllowedDownloadHost("api.github.com"))
        assertTrue(RendererPluginDownloader.isAllowedDownloadHost("github.com"))
        assertTrue(RendererPluginDownloader.isAllowedDownloadHost("release-assets.githubusercontent.com"))
        assertFalse(RendererPluginDownloader.isAllowedDownloadHost("evil.example.com"))
        assertFalse(RendererPluginDownloader.isAllowedDownloadHost("github.com.evil.example"))
        assertFalse(RendererPluginDownloader.isAllowedDownloadHost(null))
    }
}
