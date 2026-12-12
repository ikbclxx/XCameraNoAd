package dev.xcameranoad.module

import java.lang.reflect.Method
import java.lang.reflect.Modifier

class MethodFinder(
    private val classLoader: ClassLoader,
    private val log: ModuleLog,
) {
    fun loadClass(name: String): Class<*>? =
        runCatching { Class.forName(name, false, classLoader) }.getOrNull()

    fun findCompanionClass(outerClassName: String): Class<*>? {
        loadClass("$outerClassName\$Companion")?.let { return it }
        loadClass("$outerClassName\$a")?.let { return it }
        val outer = loadClass(outerClassName) ?: return null
        val prefix = "$outerClassName\$"
        for (field in outer.declaredFields) {
            if (!Modifier.isStatic(field.modifiers)) continue
            val type = field.type
            if (type.name.startsWith(prefix) && !type.isEnum && !type.isInterface) {
                return type
            }
        }
        return null
    }

    fun findMethods(
        clazz: Class<*>?,
        returnTypeName: String? = null,
        paramTypeNames: List<String>? = null,
        isStatic: Boolean? = null,
        exactName: String? = null,
        excludeReturnTypeNames: Set<String> = emptySet(),
    ): List<Method> {
        if (clazz == null) return emptyList()
        return clazz.declaredMethods.filter { m ->
            if (m.isSynthetic || m.isBridge) return@filter false
            if (exactName != null && m.name != exactName) return@filter false
            if (isStatic != null && Modifier.isStatic(m.modifiers) != isStatic) return@filter false
            if (returnTypeName != null && m.returnType.name != returnTypeName) return@filter false
            if (m.returnType.name in excludeReturnTypeNames) return@filter false
            if (paramTypeNames != null) {
                val pts = m.parameterTypes
                if (pts.size != paramTypeNames.size) return@filter false
                for (i in pts.indices) {
                    val expected = paramTypeNames[i]
                    if (expected != "*" && pts[i].name != expected) return@filter false
                }
            }
            true
        }
    }

    fun findSingleMethod(
        className: String,
        returnTypeName: String? = null,
        paramTypeNames: List<String>? = null,
        isStatic: Boolean? = null,
        exactName: String? = null,
        excludeReturnTypeNames: Set<String> = emptySet(),
    ): Method? = findSingleMethod(
        clazz = loadClass(className),
        label = className,
        returnTypeName = returnTypeName,
        paramTypeNames = paramTypeNames,
        isStatic = isStatic,
        exactName = exactName,
        excludeReturnTypeNames = excludeReturnTypeNames,
    )

    fun findSingleMethod(
        clazz: Class<*>?,
        label: String = clazz?.name ?: "<null>",
        returnTypeName: String? = null,
        paramTypeNames: List<String>? = null,
        isStatic: Boolean? = null,
        exactName: String? = null,
        excludeReturnTypeNames: Set<String> = emptySet(),
    ): Method? {
        if (clazz == null) {
            log.warn("class not found: $label")
            return null
        }
        val matches = findMethods(
            clazz = clazz,
            returnTypeName = returnTypeName,
            paramTypeNames = paramTypeNames,
            isStatic = isStatic,
            exactName = exactName,
            excludeReturnTypeNames = excludeReturnTypeNames,
        )
        return when (matches.size) {
            1 -> matches[0]
            0 -> null
            else -> {
                log.warn("ambiguous method match (${matches.size}) on $label: ${matches.map { it.name }}")
                null
            }
        }
    }
}
