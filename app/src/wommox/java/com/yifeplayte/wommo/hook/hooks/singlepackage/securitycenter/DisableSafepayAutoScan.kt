package com.yifeplayte.wommo.hook.hooks.singlepackage.securitycenter

import com.yifeplayte.wommo.hook.hooks.BaseHook
import io.github.lingqiqi5211.ezhooktool.core.findAllMethods
import io.github.lingqiqi5211.ezhooktool.core.loadClass
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createHooks

@Suppress("unused")
object DisableSafepayAutoScan : BaseHook() {
    override val key = "disable_safepay_auto_scan"
    override val isEnabled get() = true

    override fun hook() {
        runCatching {
            loadClass("v4.l").findAllMethods { name("n") }.createHooks {
                before { param -> param.result = false }
            }
        }
    }
}
