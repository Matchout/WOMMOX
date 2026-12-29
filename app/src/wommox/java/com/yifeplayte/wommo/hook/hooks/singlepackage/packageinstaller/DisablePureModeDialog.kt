package com.yifeplayte.wommo.hook.hooks.singlepackage.packageinstaller

import com.yifeplayte.wommo.hook.hooks.BaseHook
import io.github.lingqiqi5211.ezhooktool.core.findAllMethods
import io.github.lingqiqi5211.ezhooktool.core.loadClass
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createHooks

@Suppress("unused")
object DisablePureModeDialog : BaseHook() {
    override val key = "disable_pure_mode_dialog"
    override val isEnabled get() = true

    override fun hook() {
        // X1() = showPureDialog（Lr2/F$a;->a），“纯净模式”安装管控弹窗
        runCatching {
            loadClass("com.miui.packageInstaller.NewInstallerPrepareActivity")
                .findAllMethods { name("X1") }
                .createHooks {
                    before { param -> param.result = null }
                }
        }
    }
}
