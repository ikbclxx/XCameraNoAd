package dev.xcameranoad.module.hooks

import dev.xcameranoad.module.HookManager
import dev.xcameranoad.module.MethodFinder
import dev.xcameranoad.module.ModuleLog

object MarketingHooks {
    private const val HOME_OP_MGR = "com.xhey.xcamera.ui.camera.picNew.operational.HomeOperationPositionManager"
    private const val HOME_OP_BANNER = "com.xhey.xcamera.ui.camera.picNew.operational.HomeOperationalBanner"
    private const val HOME_OP_POPUP = "com.xhey.xcamera.ui.camera.picNew.operational.HomeOperationPopupDialog"

    private const val VIP_MARKETING_CTRL = "com.xhey.xcamera.business.personal.marketing.PersonalVipMarketingController"
    private const val WORKGROUP_MARKETING = "com.xhey.xcamera.business.personal.marketing.WorkGroupMarketingLauncher"
    private const val VIP_MARKETING_POPUP = "com.xhey.xcamera.ui.dialog.PersonalVipMarketingPopupDialog"

    private const val OP_PLAN = "com.xhey.xcamera.business.operation.OperationPlan"
    private const val OP_KIND = "com.xhey.xcamera.business.operation.OperationPositionKind"
    private const val OP_ENTRY = "com.xhey.xcamera.data.model.bean.workgroup.OperationEntry"
    private const val WORKGROUP_ACTIVITY = "com.xhey.xcamera.ui.workspace.WorkGroupActivity"

    fun install(finder: MethodFinder, hooks: HookManager, log: ModuleLog) {
        val homeOpClass = finder.loadClass(HOME_OP_MGR)
        val handlePlans = finder.findSingleMethod(
            clazz = homeOpClass,
            label = HOME_OP_MGR,
            returnTypeName = "void",
            paramTypeNames = listOf("java.util.List", "long"),
            isStatic = false,
        )
        hooks.replaceReturnNull("mkt-home-op-handle-plans", handlePlans)

        val loadMaterial = finder.findSingleMethod(
            clazz = homeOpClass,
            label = HOME_OP_MGR,
            returnTypeName = "void",
            paramTypeNames = listOf(OP_PLAN, OP_KIND, OP_ENTRY),
            isStatic = false,
        )
        hooks.replaceReturnNull("mkt-home-op-load-material", loadMaterial)

        val bannerClass = finder.loadClass(HOME_OP_BANNER)
        val showCorner = finder.findSingleMethod(
            clazz = bannerClass,
            label = HOME_OP_BANNER,
            returnTypeName = "void",
            paramTypeNames = listOf(
                OP_ENTRY,
                "kotlin.jvm.functions.Function0",
                "kotlin.jvm.functions.Function1",
                "kotlin.jvm.functions.Function0",
                "kotlin.jvm.functions.Function0",
            ),
            isStatic = false,
        )
        hooks.replaceReturnNull("mkt-home-banner-corner", showCorner)

        val showBarrage = finder.findSingleMethod(
            clazz = bannerClass,
            label = HOME_OP_BANNER,
            returnTypeName = "boolean",
            paramTypeNames = listOf(OP_ENTRY),
            isStatic = false,
        )
        hooks.replaceBoolean("mkt-home-banner-barrage", showBarrage, value = false, deoptimize = false)

        val showTopBanner = finder.findSingleMethod(
            clazz = bannerClass,
            label = HOME_OP_BANNER,
            returnTypeName = "boolean",
            paramTypeNames = listOf(OP_ENTRY, "android.graphics.Bitmap", "kotlin.jvm.functions.Function1"),
            isStatic = false,
        )
        hooks.replaceBoolean("mkt-home-banner-top", showTopBanner, value = false, deoptimize = false)

        val homePopupConfigure = finder.findSingleMethod(
            className = HOME_OP_POPUP,
            returnTypeName = "void",
            paramTypeNames = listOf(
                "android.graphics.drawable.Drawable",
                "int",
                "kotlin.jvm.functions.Function0",
                "kotlin.jvm.functions.Function1",
            ),
            isStatic = false,
            exactName = "configure",
        )
        hooks.replaceReturnNull("mkt-home-popup-configure", homePopupConfigure)

        val vipCtrlCompanion = finder.findCompanionClass(VIP_MARKETING_CTRL)
        val vipConflictCheck = finder.findSingleMethod(
            clazz = vipCtrlCompanion,
            label = "$VIP_MARKETING_CTRL.Companion",
            returnTypeName = "java.lang.String",
            paramTypeNames = listOf("androidx.fragment.app.FragmentActivity", "kotlin.jvm.functions.Function0"),
            isStatic = false,
        )
        hooks.install("mkt-vip-conflict-check", vipConflictCheck) {
            "blocked_by_xcameranoad"
        }

        val wgMarketing = finder.findSingleMethod(
            className = WORKGROUP_MARKETING,
            returnTypeName = "void",
            paramTypeNames = listOf(WORKGROUP_ACTIVITY, "*", "kotlin.jvm.functions.Function0"),
            isStatic = true,
        )
        hooks.replaceReturnNull("mkt-workgroup-launcher", wgMarketing)

        val vipPopupConfigure = finder.findSingleMethod(
            className = VIP_MARKETING_POPUP,
            returnTypeName = "void",
            paramTypeNames = listOf(
                "android.graphics.drawable.Drawable",
                "kotlin.jvm.functions.Function1",
                "kotlin.jvm.functions.Function0",
                "kotlin.jvm.functions.Function0",
            ),
            isStatic = false,
            exactName = "configure",
        )
        hooks.replaceReturnNull("mkt-vip-popup-configure", vipPopupConfigure)

        log.debug("MarketingHooks setup complete")
    }
}
