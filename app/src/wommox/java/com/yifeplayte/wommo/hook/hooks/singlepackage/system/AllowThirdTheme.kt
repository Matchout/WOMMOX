package com.yifeplayte.wommo.hook.hooks.singlepackage.system

import com.yifeplayte.wommo.hook.hooks.BaseHook
import io.github.lingqiqi5211.ezhooktool.core.loadClass
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createHook

@Suppress("unused")
object AllowThirdTheme : BaseHook() {
    override val key = "allow_third_theme"
    override val isEnabled get() = true

    override fun hook() {
        val drmManager = loadClass("miui.drm.DrmManager")
        val drmResult = loadClass("miui.drm.DrmManager\$DrmResult")
        val success = drmResult.getField("DRM_SUCCESS").get(null)
        drmManager.declaredMethods
            .filter { it.returnType == drmResult }
            .forEach { method ->
                method.createHook {
                    before { param -> param.result = success }
                }
            }
    }
}
