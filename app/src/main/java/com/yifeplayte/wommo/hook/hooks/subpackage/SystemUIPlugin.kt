package com.yifeplayte.wommo.hook.hooks.subpackage

import android.content.pm.ApplicationInfo
import io.github.lingqiqi5211.ezhooktool.core.callMethod
import io.github.lingqiqi5211.ezhooktool.core.findMethod
import io.github.lingqiqi5211.ezhooktool.core.getFieldOrNullAs
import io.github.lingqiqi5211.ezhooktool.core.loadClass
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createHook

import com.yifeplayte.wommo.hook.hooks.BaseSubPackage
import com.yifeplayte.wommo.utils.Build.HYPER_OS_VERSION
import com.yifeplayte.wommo.utils.Build.IS_HYPER_OS
import io.github.libxposed.api.XposedInterface
import java.util.concurrent.atomic.AtomicReference

@Suppress("unused")
object SystemUIPlugin : BaseSubPackage("com.android.systemui", "miui.systemui.plugin") {
    private val listener = AtomicReference<XposedInterface.HookHandle?>()

    private fun detachIfInstalled() {
        if (installed) listener.getAndSet(null)?.unhook()
    }

    private fun onLoader(loader: ClassLoader) {
        installOnce(loader)
        detachIfInstalled()
    }

    override fun initClassLoader() {
        // Keep the original listener if preferences are temporarily unavailable.
        if (runCatching { hooks.none { it.isEnabled } }.getOrDefault(false)) return
        listener.set(when {
            HYPER_OS_VERSION >= 4 -> initForHyperOS4()
            IS_HYPER_OS -> initForHyperOS()
            else -> initForMIUI()
        })
        // The callback can run before createHook returns its handle.
        detachIfInstalled()
    }

    private fun initForHyperOS4(): XposedInterface.HookHandle? {
        return loadClass($$"com.android.systemui.shared.plugins.PluginInstance$PluginFactory").findMethod {
            name("createClassLoader"); notAbstract()
        }.createHook {
            after { param ->
                val appInfo = param.thisObject.getFieldOrNullAs<ApplicationInfo>("pluginAppInfo") ?: return@after
                if (appInfo.packageName != subPackageName) return@after
                onLoader(param.result as? ClassLoader ?: return@after)
            }
        }
    }

    private fun initForHyperOS(): XposedInterface.HookHandle? {
        return loadClass($$"com.android.systemui.shared.plugins.PluginInstance$PluginFactory").declaredConstructors.single()
            .createHook {
                before { param ->
                    val appInfo = param.args[2] as ApplicationInfo
                    if (appInfo.packageName != subPackageName) return@before
                    val pathClassLoader = param.args[6]!!.callMethod("get")
                    onLoader(pathClassLoader as? ClassLoader ?: return@before)
                }
            }
    }

    private fun initForMIUI(): XposedInterface.HookHandle? {
        return loadClass($$"com.android.systemui.shared.plugins.PluginInstance$Factory").findMethod {
            name("getClassLoader")
            paramsAssignableFrom(ApplicationInfo::class.java, ClassLoader::class.java)
        }.createHook {
            after { param ->
                if ((param.args[0] as ApplicationInfo).packageName != subPackageName) return@after
                onLoader(param.result as? ClassLoader ?: return@after)
            }
        }
    }
}
