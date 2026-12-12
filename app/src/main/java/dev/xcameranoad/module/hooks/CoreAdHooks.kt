package dev.xcameranoad.module.hooks

import dev.xcameranoad.module.HookManager
import dev.xcameranoad.module.MethodFinder
import dev.xcameranoad.module.ModuleLog

object CoreAdHooks {
    private const val AD_CONTROLLER_PROXY = "com.xhey.xcamera.ad.splash.AdControllerProxy"
    private const val AD_SELF_AD_MANAGER = "com.xhey.adx.selfad.AdSelfAdManager"
    private const val AD_CONTAINER_TYPE = "com.xhey.adx.util.AdEnum\$AdContainerType"
    private const val BIDDING_RES_WRAPPER = "com.xhey.adx.bean.AdxServerBiddingResWrapper"

    fun install(finder: MethodFinder, hooks: HookManager, log: ModuleLog) {
        val posSwitch = finder.findSingleMethod(
            className = AD_CONTROLLER_PROXY,
            returnTypeName = "boolean",
            paramTypeNames = listOf(AD_CONTAINER_TYPE, "java.lang.String"),
            isStatic = false,
        )
        hooks.install("core-ad-pos-switch", posSwitch, deoptimize = true) { chain ->
            val containerType = chain.args.firstOrNull()
            val name = (containerType as? Enum<*>)?.name ?: containerType?.toString().orEmpty()
            if (name == "ADX_CONTAINER_TYPE_REWARD") {
                chain.proceed()
            } else {
                false
            }
        }

        val closeAll = finder.findSingleMethod(
            className = AD_CONTROLLER_PROXY,
            returnTypeName = "boolean",
            paramTypeNames = emptyList(),
            isStatic = false,
        )
        hooks.replaceBoolean("core-ad-close-all", closeAll, value = true, deoptimize = true)

        val hotTimeout = finder.findSingleMethod(
            className = AD_CONTROLLER_PROXY,
            returnTypeName = "boolean",
            paramTypeNames = listOf("long"),
            isStatic = false,
        )
        hooks.replaceBoolean("core-hot-splash-bg-timeout", hotTimeout, value = false, deoptimize = true)

        val selfAdClass = finder.loadClass(AD_SELF_AD_MANAGER)
        val selfSwitches = finder.findMethods(
            clazz = selfAdClass,
            returnTypeName = "boolean",
            paramTypeNames = emptyList(),
            isStatic = false,
        )
        if (selfSwitches.isEmpty()) {
            hooks.skip("core-self-ad-switches", "no ()->boolean methods on $AD_SELF_AD_MANAGER")
        } else {
            selfSwitches.forEach { m ->
                hooks.replaceBoolean("core-self-ad-switch-${m.name}", m, value = false, deoptimize = true)
            }
        }

        val selfCandidate = finder.findSingleMethod(
            clazz = selfAdClass,
            label = AD_SELF_AD_MANAGER,
            paramTypeNames = listOf(AD_CONTAINER_TYPE, "int"),
            isStatic = false,
            excludeReturnTypeNames = setOf("java.util.List"),
        )
        hooks.replaceReturnNull("core-self-ad-candidate", selfCandidate)

        val selfCacheFetch = finder.findSingleMethod(
            clazz = selfAdClass,
            label = AD_SELF_AD_MANAGER,
            returnTypeName = BIDDING_RES_WRAPPER,
            paramTypeNames = listOf(AD_CONTAINER_TYPE, "int", "boolean", "java.lang.String"),
            isStatic = false,
        )
        hooks.replaceReturnNull("core-self-ad-cache-fetch", selfCacheFetch)

        log.debug("CoreAdHooks setup complete")
    }
}
