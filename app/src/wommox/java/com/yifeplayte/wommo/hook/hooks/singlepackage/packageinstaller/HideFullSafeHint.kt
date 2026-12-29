package com.yifeplayte.wommo.hook.hooks.singlepackage.packageinstaller

import com.yifeplayte.wommo.hook.hooks.BaseHook
import com.yifeplayte.wommo.hook.hooks.HookGuard
import io.github.lingqiqi5211.ezhooktool.core.findAllMethods
import io.github.lingqiqi5211.ezhooktool.core.loadClass
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createHooks

@Suppress("unused")
object HideFullSafeHint : BaseHook() {
    override val key = "hide_full_safe_hint"
    override val isEnabled get() = true

    override fun hook() {
        // G2.b 是安装器的 CommonAdapter；V(int, J2.b, boolean, boolean) 是 viewObject
        // 入列的唯一收敛点（日志 add viewObject 只在这里打）。返回 0 表示未添加，
        // 与原有语义一致，不会打乱适配器下标。
        // 目标是 FullSafeInstallHintViewObject（该应用未经小米安全审核 条目）：
        // 它在 s2.b 有 8 个构造入口（A/o/t/w/z/G/q/y），逐个拦不划算，这里按类型滤。
        var loaded: Class<*>? = null
        HookGuard.step("HideFullSafeHint", "load-fullsafe-class") {
            loaded = loadClass("com.miui.packageInstaller.ui.listcomponets.FullSafeInstallHintViewObject")
        }
        val hintType = loaded ?: run {
            HookGuard.report("HideFullSafeHint")
            return
        }
        HookGuard.step("HideFullSafeHint", "hook-common-adapter") {
            loadClass("G2.b")
                .findAllMethods { name("V") }
                .createHooks {
                    before { param ->
                        val viewObject = param.args.getOrNull(1)
                        if (viewObject != null && hintType.isInstance(viewObject)) {
                            param.result = 0
                        }
                    }
                }
        }
        HookGuard.report("HideFullSafeHint")
    }
}
