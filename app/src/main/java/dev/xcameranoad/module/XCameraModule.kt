package dev.xcameranoad.module

import android.app.Application
import android.content.pm.PackageInfo
import android.os.Build
import dev.xcameranoad.module.hooks.AdEntryHooks
import dev.xcameranoad.module.hooks.CoreAdHooks
import dev.xcameranoad.module.hooks.MarketingHooks
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipFile

class XCameraModule : XposedModule() {
    private val log: ModuleLog by lazy { ModuleLog(this) }

    @Volatile
    private var processName: String = "<unknown>"

    @Volatile
    private var hookManager: HookManager? = null

    override fun onModuleLoaded(param: XposedModuleInterface.ModuleLoadedParam) {
        processName = param.processName
        log.info("module loaded: process=$processName api=$apiVersion framework=$frameworkName v$frameworkVersion")
    }

    override fun onPackageReady(param: XposedModuleInterface.PackageReadyParam) {
        val pkg = param.packageName
        if (pkg != TARGET_PACKAGE) return
        if (!param.isFirstPackage) return
        if (processName != TARGET_PACKAGE) {
            log.info("skip non-main process: $processName")
            return
        }

        val dataDir = param.applicationInfo.dataDir
        if (!dataDir.isNullOrEmpty()) {
            log.statusFile = File(dataDir, "cache/xcameranoad.log")
        }

        val versionCode = readVersionCode(param)
        val audited = versionCode in AUDITED_VERSION_CODES
        log.info(
            "target ready: pkg=$pkg process=$processName versionCode=$versionCode audited=$audited uid=${param.applicationInfo.uid}"
        )

        hookManager?.unhookAll()
        val hooks = HookManager(this, log)
        val finder = MethodFinder(param.classLoader, log)
        hookManager = hooks

        CoreAdHooks.install(finder, hooks, log)
        AdEntryHooks.install(finder, hooks, log)
        MarketingHooks.install(finder, hooks, log)

        log.info("install summary: ${hooks.summary()}")
    }

    override fun onHotReloading(param: XposedModuleInterface.HotReloadingParam): Boolean {
        val count = hookManager?.installedCount() ?: 0
        log.info("hot reloading: unhooking $count hooks")
        hookManager?.unhookAll()
        hookManager = null
        return true
    }

    override fun onHotReloaded(param: XposedModuleInterface.HotReloadedParam) {
        log.info("hot reload complete")
    }

    private fun readVersionCode(param: XposedModuleInterface.PackageReadyParam): Long {
        val apkPath = param.applicationInfo.sourceDir
        if (!apkPath.isNullOrEmpty()) {
            runCatching { parseManifestVersionCode(apkPath) }.getOrNull()?.let { if (it > 0) return it }
        }
        runCatching {
            val atClass = Class.forName("android.app.ActivityThread", false, param.classLoader)
            val app = atClass.getDeclaredMethod("currentApplication").invoke(null) as? Application
            if (app != null) {
                val info = app.packageManager.getPackageInfo(param.packageName, 0)
                return versionCodeCompat(info)
            }
        }
        return -1L
    }

    private fun parseManifestVersionCode(apkPath: String): Long {
        val bytes = ZipFile(apkPath).use { zip ->
            val entry = zip.getEntry("AndroidManifest.xml") ?: return -1L
            zip.getInputStream(entry).use { it.readBytes() }
        }
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        if (bytes.size < 8 || buf.getShort(0).toInt() != 0x0003) return -1L
        var pos = buf.getShort(2).toInt()
        var resIds = IntArray(0)
        var versionCodeLow = -1L
        var versionCodeHigh = 0L
        while (pos + 8 <= bytes.size) {
            val type = buf.getShort(pos).toInt() and 0xFFFF
            val headerSize = buf.getShort(pos + 2).toInt() and 0xFFFF
            val chunkSize = buf.getInt(pos + 4)
            if (chunkSize < 8 || pos + chunkSize > bytes.size) break
            when (type) {
                0x0180 -> {
                    val count = (chunkSize - headerSize) / 4
                    resIds = IntArray(count) { i -> buf.getInt(pos + headerSize + i * 4) }
                }
                0x0102 -> {
                    val attrOffset = buf.getShort(pos + headerSize + 8).toInt() and 0xFFFF
                    val attrSize = buf.getShort(pos + headerSize + 10).toInt() and 0xFFFF
                    val attrCount = buf.getShort(pos + headerSize + 12).toInt() and 0xFFFF
                    val attrStart = pos + headerSize + attrOffset
                    for (i in 0 until attrCount) {
                        val a = attrStart + i * attrSize
                        if (a + 20 > pos + chunkSize) break
                        val nameIdx = buf.getInt(a + 4)
                        val resId = if (nameIdx in resIds.indices) resIds[nameIdx] else 0
                        val data = buf.getInt(a + 16).toLong() and 0xFFFFFFFFL
                        if (resId == 0x0101021b) versionCodeLow = data
                        if (resId == 0x01010576) versionCodeHigh = data
                    }
                    if (versionCodeLow >= 0) {
                        return (versionCodeHigh shl 32) or versionCodeLow
                    }
                }
            }
            pos += chunkSize
        }
        return -1L
    }

    @Suppress("DEPRECATION")
    private fun versionCodeCompat(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else info.versionCode.toLong()

    companion object {
        const val TARGET_PACKAGE = "com.xhey.xcamera"
        private val AUDITED_VERSION_CODES = setOf(30051002L)
    }
}
