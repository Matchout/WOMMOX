package com.yifeplayte.wommo.hook.hooks.singlepackage.downloadprovider

import android.content.Context
import com.yifeplayte.wommo.hook.hooks.BaseHook
import io.github.lingqiqi5211.ezhooktool.core.findMethodOrNull
import io.github.lingqiqi5211.ezhooktool.core.loadClass
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createHook
import java.io.File

@Suppress("unused")
object RemoveXlDownload : BaseHook() {
    override val key = "remove_xl_download"

    override fun hook() {
        // 把迅雷引擎日志目录从 /storage/emulated/0/.xlDownload 改到应用私有目录
        loadClass("com.android.providers.downloads.config.XLConfig")
            .findMethodOrNull {
                name("setDebug")
                params(
                    Context::class.java,
                    java.lang.Boolean.TYPE,
                    String::class.java
                )
            }
            ?.createHook {
                before { param ->
                    val ctx = param.args[0] as? Context ?: return@before
                    val safeDir = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "xl")
                    param.args[2] = File(safeDir, "dp.log").absolutePath
                }
            }

        // 兜底：任何仍指向根目录 .xlDownload 的建目录请求一律拒绝
        loadClass("com.android.providers.downloads.util.FileUtil")
            .findMethodOrNull {
                name("createFile")
                params(String::class.java)
            }
            ?.createHook {
                before { param ->
                    val path = param.args[0] as? String ?: return@before
                    if (path.contains(".xlDownload")) {
                        param.result = null
                    }
                }
            }
    }
}
