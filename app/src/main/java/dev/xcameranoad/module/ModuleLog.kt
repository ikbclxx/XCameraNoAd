package dev.xcameranoad.module

import android.util.Log
import io.github.libxposed.api.XposedModule
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ModuleLog(private val module: XposedModule) {
    @Volatile
    var statusFile: File? = null
    private val lock = Any()

    fun info(message: String) = emit(Log.INFO, "INFO", message, null)
    fun warn(message: String, tr: Throwable? = null) = emit(Log.WARN, "WARN", message, tr)
    fun error(message: String, tr: Throwable? = null) = emit(Log.ERROR, "ERROR", message, tr)
    fun debug(message: String) = emit(Log.DEBUG, "DEBUG", message, null)

    private fun emit(priority: Int, level: String, message: String, tr: Throwable?) {
        val formatted = "[$level] $message"
        val logged = runCatching {
            module.log(priority, TAG, formatted, tr)
            true
        }.getOrDefault(false)
        if (!logged) {
            runCatching {
                if (tr != null) {
                    Log.println(priority, TAG, "$formatted\n${Log.getStackTraceString(tr)}")
                } else {
                    Log.println(priority, TAG, formatted)
                }
            }
        }
        writeStatus(level, message, tr)
    }

    private fun writeStatus(level: String, message: String, tr: Throwable?) {
        val file = statusFile ?: return
        runCatching {
            synchronized(lock) {
                if (file.exists() && file.length() > MAX_STATUS_BYTES) {
                    trim(file)
                }
                val ts = TIME_FORMAT.format(Date())
                val sb = StringBuilder().append(ts).append(' ').append(level).append(' ').append(message).append('\n')
                if (tr != null) {
                    sb.append(Log.getStackTraceString(tr)).append('\n')
                }
                file.appendText(sb.toString())
            }
        }
    }

    private fun trim(file: File) {
        val text = runCatching { file.readText() }.getOrNull() ?: run {
            file.writeText("... trimmed ...\n")
            return
        }
        val tail = if (text.length > KEEP_STATUS_BYTES) text.substring(text.length - KEEP_STATUS_BYTES) else text
        val nl = tail.indexOf('\n')
        val clean = if (nl >= 0 && nl + 1 < tail.length) tail.substring(nl + 1) else tail
        file.writeText("... older lines dropped ...\n$clean")
    }

    companion object {
        const val TAG = "XCameraNoAd"
        private const val MAX_STATUS_BYTES = 256 * 1024
        private const val KEEP_STATUS_BYTES = 160 * 1024
        private val TIME_FORMAT = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US)
    }
}
