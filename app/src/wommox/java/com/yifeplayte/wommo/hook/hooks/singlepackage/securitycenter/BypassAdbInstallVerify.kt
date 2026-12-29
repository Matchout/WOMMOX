package com.yifeplayte.wommo.hook.hooks.singlepackage.securitycenter

import com.yifeplayte.wommo.hook.hooks.BaseHook
import io.github.lingqiqi5211.ezhooktool.core.findAllMethods
import io.github.lingqiqi5211.ezhooktool.core.loadClass
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createHooks

@Suppress("unused")
object BypassAdbInstallVerify : BaseHook() {
    override val key = "bypass_adb_install_verify"
    override val isEnabled get() = true

    override fun hook() {
        runCatching {
            loadClass("com.miui.permcenter.install.AdbInstallVerifyActivity\$b")
                .findAllMethods { name("a") }
                .createHooks {
                    before { param -> param.result = null }
                }
        }
    }
}
