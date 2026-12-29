package com.yifeplayte.wommo.hook.hooks.singlepackage.system

import android.content.Intent
import com.yifeplayte.wommo.hook.hooks.BaseHook
import io.github.lingqiqi5211.ezhooktool.core.findAllMethods
import io.github.lingqiqi5211.ezhooktool.core.loadClass
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createHook
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createHooks

@Suppress("unused")
object FrameworkExtensions : BaseHook() {
    override val key = "framework_extensions"
    override val isEnabled get() = true

    private val blackListFields = listOf(
        "FREEFORM_BLACK_LIST",
        "ABNORMAL_FREEFORM_BLACK_LIST",
        "START_FROM_FREEFORM_BLACK_LIST_ACTIVITY",
        "FOREGROUND_PIN_APP_BLACK_LIST",
    )

    private val blackListMethods = listOf(
        "getFreeformBlackList",
        "getFreeformBlackListFromCloud",
        "getAbnormalFreeformBlackList",
        "getAbnormalFreeformBlackListFromCloud",
        "getStartFromFreeformBlackList",
        "getStartFromFreeformBlackListFromCloud",
        "getForegroundPinAppBlackList",
        "getForegroundPinAppBlackListFromCloud",
    )

    override fun hook() {
        runCatching { hookFreeformBlackList() }
        runCatching { hookFreeformCount() }
        runCatching { hookAppLinkVerify() }
        runCatching { hookMarketRedirect() }
        runCatching { hookDownloadsRedirect() }
    }

    private fun hookFreeformBlackList() {
        val adapter = loadClass("android.util.MiuiMultiWindowAdapter")
        blackListFields.forEach { fieldName ->
            runCatching {
                adapter.getDeclaredField(fieldName).apply { isAccessible = true }
                    .get(null)
                    ?.let { (it as? MutableCollection<*>)?.clear() }
            }
        }
        blackListMethods.forEach { methodName ->
            adapter.findAllMethods { name(methodName) }.createHooks {
                returnConstant(emptyList<String>())
            }
        }
    }

    private fun hookFreeformCount() {
        loadClass("com.android.server.wm.MiuiFreeFormStackDisplayStrategy")
            .findAllMethods { name("getMaxMiuiFreeFormStackCount") }
            .createHooks { returnConstant(256) }
    }

    private fun hookAppLinkVerify() {
        loadClass("com.android.server.pm.verify.domain.DomainVerificationUtils")
            .findAllMethods { name("isDomainVerificationIntent") }
            .createHooks { returnConstant(false) }
    }

    // Only specialize unambiguous overloads. Preserve the runtime search for
    // vendor signatures with more than one possible Intent argument.
    private fun intentSlot(method: java.lang.reflect.Method): Int {
        val types = method.parameterTypes
        val index = types.indexOf(Intent::class.java)
        if (index < 0) return -1
        for (i in types.indices) {
            val type = types[i]
            if (i != index && (type.isAssignableFrom(Intent::class.java) ||
                        Intent::class.java.isAssignableFrom(type))) return -1
        }
        return index
    }

    private fun hookMarketRedirect() {
        loadClass("com.android.server.wm.ActivityTaskManagerService")
            .findAllMethods { name("startActivity") }
            .forEach { method ->
                val slot = intentSlot(method)
                method.createHook {
                    before { param ->
                        val args = param.args
                        val index = if (slot >= 0) slot else args.indexOfFirst { it is Intent }
                        if (index < 0) return@before
                        val intent = args[index] as? Intent ?: return@before
                        if (intent.action != Intent.ACTION_VIEW) return@before
                        val data = intent.data ?: return@before
                        val scheme = data.scheme
                        if (scheme != "market" && scheme != "mimarket") return@before
                        if (data.host != "details") return@before
                        if (data.getQueryParameter("id") == null) return@before
                        val newIntent = Intent(intent)
                        newIntent.setDataAndType(
                            data.buildUpon().scheme("market").path("/detailmini").build(),
                            intent.type
                        )
                        newIntent.setPackage(null)
                        newIntent.removeFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                        args[index] = Intent.createChooser(newIntent, null)
                    }
                }
            }
    }

    private fun hookDownloadsRedirect() {
        loadClass("com.android.server.wm.ActivityStartController")
            .findAllMethods { name("startActivityInPackage") }
            .forEach { method ->
                val slot = intentSlot(method)
                method.createHook {
                    before { param ->
                        val args = param.args
                        val index = if (slot >= 0) slot else args.indexOfFirst { it is Intent }
                        if (index < 0) return@before
                        val intent = args[index] as? Intent ?: return@before
                        if (intent.action != "android.intent.action.VIEW_DOWNLOADS") return@before
                        val newIntent = Intent(intent)
                        newIntent.setPackage(null)
                        args[index] = Intent.createChooser(newIntent, null)
                    }
                }
            }
    }
}
