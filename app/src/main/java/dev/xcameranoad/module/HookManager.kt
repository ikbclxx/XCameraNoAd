package dev.xcameranoad.module

import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap

class HookManager(
    private val module: XposedModule,
    private val log: ModuleLog,
) {
    private val handles = mutableListOf<XposedInterface.HookHandle>()
    private val installedIds = mutableListOf<String>()
    private val skippedIds = mutableListOf<String>()
    private val hitCounts = ConcurrentHashMap<String, Int>()

    fun install(
        id: String,
        method: Method?,
        deoptimize: Boolean = false,
        body: (XposedInterface.Chain) -> Any?,
    ): XposedInterface.HookHandle? {
        if (method == null) {
            return skip(id, "method not found")
        }
        return try {
            if (deoptimize) {
                runCatching { module.deoptimize(method) }.onFailure {
                    log.warn("deoptimize failed for $id: ${it.javaClass.simpleName}")
                }
            }
            val handle = module.hook(method)
                .setId(id)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept { chain ->
                    recordHit(id)
                    body(chain)
                }
            handles += handle
            installedIds += id
            log.info("hook installed: $id -> ${method.declaringClass.name}#${method.name}(${method.parameterTypes.joinToString(",") { it.simpleName }})")
            handle
        } catch (t: Throwable) {
            skippedIds += id
            log.error("hook install failed: $id (${method.declaringClass.name}#${method.name})", t)
            null
        }
    }

    fun replaceBoolean(
        id: String,
        method: Method?,
        value: Boolean,
        deoptimize: Boolean = true,
    ): XposedInterface.HookHandle? {
        if (method == null) return skip(id, "method not found")
        if (method.returnType != java.lang.Boolean.TYPE) {
            return skip(id, "expected boolean return, got ${method.returnType.name}")
        }
        return install(id, method, deoptimize = deoptimize) { value }
    }

    fun replaceReturnNull(
        id: String,
        method: Method?,
        deoptimize: Boolean = false,
    ): XposedInterface.HookHandle? {
        if (method == null) return skip(id, "method not found")
        if (method.returnType.isPrimitive && method.returnType != Void.TYPE) {
            return skip(id, "cannot return null for primitive ${method.returnType.name}")
        }
        return install(id, method, deoptimize = deoptimize) { null }
    }

    fun skip(id: String, reason: String): XposedInterface.HookHandle? {
        skippedIds += id
        log.warn("skip hook $id: $reason")
        return null
    }

    fun installedCount(): Int = installedIds.size

    fun summary(): String {
        val base = "hooks installed=${installedIds.size} skipped=${skippedIds.size}"
        return if (skippedIds.isEmpty()) base else "$base skippedIds=$skippedIds"
    }

    fun unhookAll() {
        for (h in handles) {
            runCatching { h.unhook() }
        }
        handles.clear()
        installedIds.clear()
        skippedIds.clear()
        hitCounts.clear()
    }

    private fun recordHit(id: String) {
        val count = hitCounts.merge(id, 1, Int::plus) ?: 1
        if (count <= 3 || count % 100 == 0) {
            log.info("hook hit[$count]: $id")
        }
    }
}
