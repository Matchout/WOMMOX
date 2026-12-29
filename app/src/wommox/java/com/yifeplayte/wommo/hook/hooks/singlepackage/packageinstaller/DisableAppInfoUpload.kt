package com.yifeplayte.wommo.hook.hooks.singlepackage.packageinstaller

import com.yifeplayte.wommo.hook.hooks.BaseHook
import io.github.lingqiqi5211.ezhooktool.core.findAllMethods
import io.github.lingqiqi5211.ezhooktool.core.loadClass
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createHooks

@Suppress("unused")
object DisableAppInfoUpload : BaseHook() {
    override val key = "disable_app_info_upload"
    override val isEnabled get() = true

    override fun hook() {
        // util.a.f(...) 把上传任务丢线程池；实际上传在 util.a.g(...)（POST /avl/upload）
        runCatching {
            loadClass("com.miui.packageInstaller.util.a")
                .findAllMethods { name("f") }
                .createHooks {
                    before { param -> param.result = null }
                }
        }
        runCatching {
            loadClass("com.miui.packageInstaller.util.a")
                .findAllMethods { name("g") }
                .createHooks {
                    before { param -> param.result = null }
                }
        }
    }
}
