package com.yifeplayte.wommo.hook.hooks.singlepackage.securitycenter

import com.yifeplayte.wommo.hook.hooks.BaseHook
import io.github.lingqiqi5211.ezhooktool.core.findAllMethods
import io.github.lingqiqi5211.ezhooktool.core.loadClass
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createHooks

@Suppress("unused")
object DisableRootDetection : BaseHook() {
    override val key = "disable_root_detection"
    override val isEnabled get() = true

    override fun hook() {
        runCatching {
            loadClass("v4.k").findAllMethods { name("f") }.createHooks {
                before { param -> param.result = false }
            }
        }
    }
}
