package com.yifeplayte.wommo.hook.hooks.singlepackage.systemui

import android.content.Context
import android.content.Intent
import android.os.UserHandle
import android.provider.Settings
import android.service.notification.StatusBarNotification
import android.widget.ImageView
import io.github.lingqiqi5211.ezhooktool.core.callMethod
import io.github.lingqiqi5211.ezhooktool.core.callStaticMethod
import io.github.lingqiqi5211.ezhooktool.core.findMethod
import io.github.lingqiqi5211.ezhooktool.core.findMethodOrNull
import io.github.lingqiqi5211.ezhooktool.core.getFieldOrNull
import io.github.lingqiqi5211.ezhooktool.core.getFieldOrNullAs
import io.github.lingqiqi5211.ezhooktool.core.getStaticFieldOrNullAs
import io.github.lingqiqi5211.ezhooktool.core.loadClass
import io.github.lingqiqi5211.ezhooktool.xposed.EzXposed
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createHook

import com.yifeplayte.wommo.hook.hooks.BaseHook
import com.yifeplayte.wommo.utils.Build.IS_HYPER_OS

@Suppress("unused")
object RedirectToNotificationChannelSetting : BaseHook() {
    override val key: String = "redirect_to_notification_channel_setting"
    override fun hook() {
    loadClass("com.miui.systemui.notification.NotificationSettingsHelper")
        .findMethod {
            name("startAppNotificationSettings")
            params(
                Context::class.java,
                String::class.java,
                String::class.java,
                Int::class.javaPrimitiveType!!,
                String::class.java
            )
        }
        .createHook {
            before { param ->
                val args = param.args
                val pkg = args[1] as? String ?: return@before
                val uid = args[3] as? Int ?: return@before
                val channelId = args[4] as? String ?: return@before
                val intent = Intent(Intent.ACTION_MAIN).apply {
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    setClassName("com.android.settings", "com.android.settings.SubSettings")
                    putExtra(
                        ":android:show_fragment",
                        "com.android.settings.notification.ChannelNotificationSettings"
                    )
                    putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
                    putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
                    putExtra("app_uid", uid)
                }
                val userHandleCurrent =
                    UserHandle::class.java.getStaticFieldOrNullAs<Any?>("CURRENT")
                EzXposed.appContext.callMethod("startActivityAsUser", intent, userHandleCurrent)
                param.result = null
            }
        }
}

    private fun startChannelNotificationSettings(statusBarNotification: StatusBarNotification) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            setClassName(
                "com.android.settings", "com.android.settings.SubSettings"
            )
            putExtra(
                ":android:show_fragment",
                "com.android.settings.notification.ChannelNotificationSettings"
            )
            putExtra(
                Settings.EXTRA_APP_PACKAGE, statusBarNotification.packageName
            )
            putExtra(
                Settings.EXTRA_CHANNEL_ID, statusBarNotification.notification.channelId
            )
            putExtra("app_uid", statusBarNotification.uid).putExtra(
                Settings.EXTRA_CONVERSATION_ID, statusBarNotification.notification.shortcutId
            )
        }
        val userHandleCurrent = UserHandle::class.java.getStaticFieldOrNullAs<UserHandle>("CURRENT")
        EzXposed.appContext.callMethod("startActivityAsUser", intent, userHandleCurrent)
    }
}
