package app.com.tmlpocket.feature.renderers

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import java.io.InputStream
import java.security.MessageDigest

data class InstalledRendererPackage(
    val packageName: String,
    val versionName: String?,
    val versionCode: Long,
    val openAsset: (String) -> InputStream,
)

interface RendererPluginPackageSource {
    fun queryInstalled(): List<InstalledRendererPackage>
}

class AndroidRendererPluginPackageSource(private val context: Context) : RendererPluginPackageSource {
    override fun queryInstalled(): List<InstalledRendererPackage> {
        val intent = Intent(ACTION_RENDERER_PLUGIN)
        val services = context.packageManager.queryIntentServices(intent, 0)
        val ownSigners = readSigningDigests(context.packageName)
        return services.mapNotNull { resolveInfo ->
            val serviceInfo = resolveInfo.serviceInfo ?: return@mapNotNull null
            if (!serviceInfo.exported || serviceInfo.applicationInfo?.enabled == false) return@mapNotNull null
            val packageName = serviceInfo.packageName ?: return@mapNotNull null
            if (!SAFE_PACKAGE_NAME.matches(packageName)) return@mapNotNull null
            runCatching {
                val info = getPackageInfoWithSigners(packageName)
                val pluginSigners = extractSigningDigests(info)
                if (ownSigners.isNotEmpty() && pluginSigners.none { it in ownSigners }) {
                    Log.w(
                        TAG,
                        "External renderer plugin $packageName is signed by an external certificate (${pluginSigners.firstOrNull() ?: "unknown"}).",
                    )
                }
                val packageContext = context.createPackageContext(packageName, 0)
                InstalledRendererPackage(packageName, info.versionName, info.longVersionCode) { path ->
                    packageContext.assets.open(path.removePrefix("assets/"))
                }
            }.getOrNull()
        }.distinctBy { it.packageName }
    }

    private fun getPackageInfoWithSigners(packageName: String): PackageInfo {
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else @Suppress("DEPRECATION") PackageManager.GET_SIGNATURES
        return if (Build.VERSION.SDK_INT >= 33) {
            context.packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(packageName, flags)
        }
    }

    private fun readSigningDigests(packageName: String): Set<String> =
        runCatching { extractSigningDigests(getPackageInfoWithSigners(packageName)) }.getOrDefault(emptySet())

    private fun extractSigningDigests(info: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= 28) {
            val signingInfo = info.signingInfo ?: return emptySet()
            if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners else signingInfo.signingCertificateHistory
        } else {
            @Suppress("DEPRECATION")
            info.signatures
        }.orEmpty()
        return signatures.map { sig ->
            MessageDigest.getInstance("SHA-256")
                .digest(sig.toByteArray())
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        }.toSet()
    }

    companion object {
        private const val TAG = "tMLPocketLauncher"
        private val SAFE_PACKAGE_NAME = Regex("^[A-Za-z0-9._]+$")
        const val ACTION_RENDERER_PLUGIN = "dev.tml.mobilelauncher.action.RENDERER_PLUGIN"
        const val DESCRIPTOR_ASSET = "assets/tml-renderer/manifest.json"
    }
}
