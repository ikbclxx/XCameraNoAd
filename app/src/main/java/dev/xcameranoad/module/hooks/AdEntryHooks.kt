package dev.xcameranoad.module.hooks

import android.app.Activity
import android.view.View
import dev.xcameranoad.module.HookManager
import dev.xcameranoad.module.MethodFinder
import dev.xcameranoad.module.ModuleLog
import java.lang.reflect.Modifier

object AdEntryHooks {
    private const val HOT_SPLASH_ACTIVITY = "com.xhey.xcamera.ad.HotSplashAdActivity"
    private const val INTERSTITIAL_ACTIVITY = "com.xhey.xcamera.ad.interstitial.InterstitialAdTransprantActivity"
    private const val TOVIEW_ACTIVITY = "com.xhey.xcamera.ad.interstitial.InterstitialToViewAdTransprantActivity"
    private const val INTERSTITIAL_MGR = "com.xhey.xcamera.ad.AdInterstitialManager"
    private const val TOVIEW_MGR = "com.xhey.xcamera.ad.AdToViewManager"
    private const val FEED_MGR_PROXY = "com.xhey.xcamera.ad.feedad.AdFeedManagerProxy"
    private const val SHARE_SUC_DIALOG = "com.xhey.xcamera.ad.AdAfterPicShareSucDialog"
    private const val REWARD_GUIDE_BANNER = "com.xhey.xcamera.ad.AdLocalPicRewardGuideBanner"
    private const val REWARD_NOTICE_WIDGET = "com.xhey.xcamera.ad.notice.AdFreeRewardNoticeWidget"

    private const val SPLASH_AD_SOURCE = "com.xhey.adx.util.AdEnum\$SplashAdSource"
    private const val AD_PAGE_ID = "com.xhey.adx.util.AdEnum\$AdPageId"
    private const val LIFECYCLE_SCOPE = "androidx.lifecycle.LifecycleCoroutineScope"

    fun install(finder: MethodFinder, hooks: HookManager, log: ModuleLog) {
        val hotSplashCompanion = finder.findCompanionClass(HOT_SPLASH_ACTIVITY)
        val hotSplashLaunch = finder.findSingleMethod(
            clazz = hotSplashCompanion,
            label = "$HOT_SPLASH_ACTIVITY.Companion",
            returnTypeName = "void",
            paramTypeNames = listOf("boolean", "java.lang.String", SPLASH_AD_SOURCE),
            isStatic = false,
        )
        hooks.replaceReturnNull("entry-hot-splash-launch", hotSplashLaunch)

        val hotSplashOnCreate = finder.findSingleMethod(
            className = HOT_SPLASH_ACTIVITY,
            returnTypeName = "void",
            paramTypeNames = listOf("android.os.Bundle"),
            isStatic = false,
            exactName = "onCreate",
        )
        hooks.install("entry-hot-splash-activity", hotSplashOnCreate) { chain ->
            chain.proceed()
            (chain.thisObject as? Activity)?.let { act ->
                act.finish()
                @Suppress("DEPRECATION")
                act.overridePendingTransition(0, 0)
            }
            null
        }

        val interCompanion = finder.findCompanionClass(INTERSTITIAL_ACTIVITY)
        val interLaunch = finder.findSingleMethod(
            clazz = interCompanion,
            label = "$INTERSTITIAL_ACTIVITY.Companion",
            returnTypeName = "void",
            paramTypeNames = listOf("android.app.Activity", AD_PAGE_ID, "java.lang.Float"),
            isStatic = false,
        )
        hooks.replaceReturnNull("entry-interstitial-activity-launch", interLaunch)

        val toViewCompanion = finder.findCompanionClass(TOVIEW_ACTIVITY)
        val toViewLaunch = finder.findSingleMethod(
            clazz = toViewCompanion,
            label = "$TOVIEW_ACTIVITY.Companion",
            returnTypeName = "void",
            paramTypeNames = listOf("android.app.Activity", AD_PAGE_ID, "java.lang.Float"),
            isStatic = false,
        )
        hooks.replaceReturnNull("entry-toview-activity-launch", toViewLaunch)

        val interMgrClass = finder.loadClass(INTERSTITIAL_MGR)
        val interShowEntry = finder.findSingleMethod(
            clazz = interMgrClass,
            label = INTERSTITIAL_MGR,
            returnTypeName = "void",
            paramTypeNames = listOf("java.lang.ref.WeakReference", AD_PAGE_ID, LIFECYCLE_SCOPE),
            isStatic = false,
        )
        hooks.replaceReturnNull("entry-interstitial-show", interShowEntry)

        val interDirectShows = finder.findMethods(
            clazz = interMgrClass,
            returnTypeName = "void",
            paramTypeNames = listOf("java.lang.ref.WeakReference", AD_PAGE_ID, "java.lang.Float"),
            isStatic = false,
        )
        if (interDirectShows.isEmpty()) {
            hooks.skip("entry-interstitial-direct", "no (WeakReference, AdPageId, Float)->void on $INTERSTITIAL_MGR")
        } else {
            interDirectShows.forEach { m ->
                hooks.replaceReturnNull("entry-interstitial-direct-${m.name}", m)
            }
        }

        val interTransparentShow = finder.findSingleMethod(
            clazz = interMgrClass,
            label = INTERSTITIAL_MGR,
            returnTypeName = "void",
            paramTypeNames = listOf("android.app.Activity", "android.view.ViewGroup", "java.lang.Float"),
            isStatic = false,
        )
        hooks.install("entry-interstitial-transparent-show", interTransparentShow) { chain ->
            (chain.args.firstOrNull() as? Activity)?.let { act ->
                if (!act.isDestroyed && !act.isFinishing) {
                    act.finish()
                    @Suppress("DEPRECATION")
                    act.overridePendingTransition(0, 0)
                }
            }
            null
        }

        val toViewMgrClass = finder.loadClass(TOVIEW_MGR)
        val toViewShow = finder.findSingleMethod(
            clazz = toViewMgrClass,
            label = TOVIEW_MGR,
            returnTypeName = "boolean",
            paramTypeNames = listOf("java.lang.ref.WeakReference", AD_PAGE_ID, "java.lang.Float", "kotlin.jvm.functions.Function1"),
            isStatic = false,
        )
        hooks.replaceBoolean("entry-toview-show", toViewShow, value = false, deoptimize = false)

        val toViewDirects = finder.findMethods(
            clazz = toViewMgrClass,
            returnTypeName = "boolean",
            paramTypeNames = listOf("java.lang.ref.WeakReference", AD_PAGE_ID, "java.lang.Float"),
            isStatic = false,
        )
        if (toViewDirects.isEmpty()) {
            hooks.skip("entry-toview-direct", "no (WeakReference, AdPageId, Float)->boolean on $TOVIEW_MGR")
        } else {
            toViewDirects.forEach { m ->
                hooks.replaceBoolean("entry-toview-direct-${m.name}", m, value = false, deoptimize = false)
            }
        }

        val feedMgrClass = finder.loadClass(FEED_MGR_PROXY)
        val feedReady = finder.findSingleMethod(
            clazz = feedMgrClass,
            label = FEED_MGR_PROXY,
            returnTypeName = "boolean",
            paramTypeNames = emptyList(),
            isStatic = false,
        )
        hooks.replaceBoolean("entry-feed-ready", feedReady, value = false, deoptimize = true)

        val feedShowContainer = finder.findSingleMethod(
            clazz = feedMgrClass,
            label = FEED_MGR_PROXY,
            returnTypeName = "void",
            paramTypeNames = listOf("android.view.ViewGroup"),
            isStatic = false,
        )
        hooks.install("entry-feed-show-container", feedShowContainer) { chain ->
            (chain.args.firstOrNull() as? View)?.visibility = View.GONE
            null
        }

        val shareDialogClass = finder.loadClass(SHARE_SUC_DIALOG)
        val shareShowAd = finder.findSingleMethod(
            clazz = shareDialogClass,
            label = SHARE_SUC_DIALOG,
            returnTypeName = "void",
            paramTypeNames = emptyList(),
            isStatic = false,
            exactName = "showAd",
        )
        val shareCloseAd = finder.findSingleMethod(
            clazz = shareDialogClass,
            label = SHARE_SUC_DIALOG,
            returnTypeName = "void",
            paramTypeNames = emptyList(),
            isStatic = false,
            exactName = "closeAd",
        )
        hooks.install("ui-share-suc-ad", shareShowAd) { chain ->
            runCatching { shareCloseAd?.invoke(chain.thisObject) }
            null
        }

        val rewardBannerOnVis = finder.findSingleMethod(
            className = REWARD_GUIDE_BANNER,
            returnTypeName = "void",
            paramTypeNames = listOf("android.view.View", "int"),
            isStatic = false,
            exactName = "onVisibilityChanged",
        )
        hooks.install("ui-reward-guide-banner", rewardBannerOnVis) { chain ->
            val vis = (chain.args.getOrNull(1) as? Int) ?: View.GONE
            if (vis != View.GONE) {
                (chain.thisObject as? View)?.visibility = View.GONE
                null
            } else {
                chain.proceed()
            }
        }

        val rewardNoticeClass = finder.loadClass(REWARD_NOTICE_WIDGET)
        val rewardNoticeInit = finder.findSingleMethod(
            clazz = rewardNoticeClass,
            label = REWARD_NOTICE_WIDGET,
            returnTypeName = "void",
            paramTypeNames = emptyList(),
            isStatic = false,
        )
        hooks.install("ui-reward-notice-widget", rewardNoticeInit) { chain ->
            chain.proceed()
            val obj = chain.thisObject ?: return@install null
            hideWidgetRootView(obj)
            null
        }

        log.debug("AdEntryHooks setup complete")
    }

    private fun hideWidgetRootView(widget: Any) {
        runCatching {
            var cur: Class<*>? = widget.javaClass
            while (cur != null && cur != Any::class.java) {
                val m = cur.declaredMethods.firstOrNull {
                    !Modifier.isStatic(it.modifiers) &&
                        it.parameterTypes.isEmpty() &&
                        it.returnType == View::class.java &&
                        it.name == "k"
                }
                if (m != null) {
                    m.isAccessible = true
                    (m.invoke(widget) as? View)?.visibility = View.GONE
                    break
                }
                cur = cur.superclass
            }
        }
        runCatching {
            val bindingGetter = widget.javaClass.declaredMethods.firstOrNull {
                !Modifier.isStatic(it.modifiers) && it.parameterTypes.isEmpty() && it.name == "getBidding"
            }
            val binding = bindingGetter?.invoke(widget) ?: return@runCatching
            for (f in binding.javaClass.declaredFields) {
                if (Modifier.isStatic(f.modifiers)) continue
                if (View::class.java.isAssignableFrom(f.type)) {
                    f.isAccessible = true
                    (f.get(binding) as? View)?.visibility = View.GONE
                }
            }
        }
    }
}
