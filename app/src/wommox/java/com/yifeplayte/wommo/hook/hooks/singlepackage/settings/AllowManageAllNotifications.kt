package com.yifeplayte.wommo.hook.hooks.singlepackage.settings

import com.yifeplayte.wommo.hook.hooks.BaseHook
import io.github.lingqiqi5211.ezhooktool.core.findAllMethods
import io.github.lingqiqi5211.ezhooktool.core.findMethod
import io.github.lingqiqi5211.ezhooktool.core.loadClass
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createHook
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createHooks

@Suppress("unused")
object AllowManageAllNotifications : BaseHook() {
    override val key = "allow_manage_all_notifications"
    override val isEnabled get() = true

    private val settingsClasses = arrayOf(
        "com.android.settings.notification.app.AppNotificationSettings",
        "com.android.settings.notification.app.ChannelNotificationSettings",
        "com.android.settings.notification.AppNotificationSettings",
        "com.android.settings.notification.ChannelNotificationSettings",
    )

    override fun hook() {
        settingsClasses.forEach { className ->
            runCatching {
                loadClass(className)
                    .findAllMethods { name("setupBlock") }
                    .createHooks {
                        after { param ->
                            runCatching { enableBlockPreference(param.thisObject) }
                        }
                    }
            }
        }
        runCatching {
            val channel = loadClass("android.app.NotificationChannel")
            channel.findMethod { name("isBlockable") }.createHook {
                before { param -> param.result = true }
            }
            channel.findAllMethods { name("setBlockable") }.createHooks {
                before { param -> param.args[0] = true }
            }
        }
    }

    private fun enableBlockPreference(fragment: Any) {
        val findPreference = fragment.javaClass.methods.firstOrNull {
            it.name == "findPreference" && it.parameterCount == 1
        } ?: return
        val preference = findPreference.invoke(fragment, "block") ?: return
        preference.javaClass
            .getMethod("setEnabled", Boolean::class.javaPrimitiveType!!)
            .invoke(preference, true)
    }
}
