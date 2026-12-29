package com.yifeplayte.wommo.hook.hooks.singlepackage.thememanager

import com.yifeplayte.wommo.hook.hooks.BaseHook
import io.github.lingqiqi5211.ezhooktool.core.loadClass
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createHook

@Suppress("unused")
object DisableThemeRightsCheck : BaseHook() {
    override val key = "disable_theme_rights_check"
    override val isEnabled get() = true

    override fun hook() {
        val drmService = loadClass("com.android.thememanager.controller.online.DrmService")
        val drmResult = loadClass("miui.drm.DrmManager\$DrmResult")
        val success = drmResult.getField("DRM_SUCCESS").get(null)
        drmService.declaredMethods
            .filter {
                it.name == "q" &&
                    it.parameterTypes.size == 1 &&
                    it.returnType.name.contains("DrmResult")
            }
            .forEach { method ->
                method.createHook {
                    before { param -> param.result = success }
                }
            }
    }
}
