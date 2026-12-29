package com.yifeplayte.wommo.hook.hooks.singlepackage.systemui

import com.yifeplayte.wommo.hook.hooks.BaseHook
import io.github.lingqiqi5211.ezhooktool.core.findMethod
import io.github.lingqiqi5211.ezhooktool.core.getFieldOrNull
import io.github.lingqiqi5211.ezhooktool.core.loadClass
import io.github.lingqiqi5211.ezhooktool.core.putField
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createHook

@Suppress("unused")
object NotificationSettingsNoWhiteList : BaseHook() {
    override val key = "notification_settings_no_white_list"
    override val isEnabled get() = true

    private class SlideList : ArrayList<Any?>() {
        override fun contains(element: Any?): Boolean = true
    }

    override fun hook() {
        val owner = loadClass("com.android.systemui.statusbar.notification.policy.AppMiniWindowManagerImpl")
        val fields = runCatching {
            val manager = owner.getDeclaredField("notificationSettingsManager")
            val cloud = manager.type.getDeclaredField("mAllowNotificationSlide")
            val local = manager.type.getDeclaredField("mAllowNotificationSlideLocal")
            manager.isAccessible = true
            cloud.isAccessible = true
            local.isAccessible = true
            Triple(manager, cloud, local)
        }.getOrNull()
        owner.findMethod { name("canNotificationSlide") }.createHook {
            before { param ->
                val instance = param.thisObject ?: return@before
                if (fields != null) {
                    try {
                        val target = fields.first.get(instance) ?: return@before
                        val cloud = fields.second.get(target)
                        val local = fields.third.get(target)
                        // A cloud refresh can replace just one field. Reuse only
                        // our own empty list, never a host list or another manager.
                        val list = when {
                            local is SlideList && local.isEmpty() -> local
                            cloud is SlideList && cloud.isEmpty() -> cloud
                            else -> SlideList()
                        }
                        if (cloud !== list) fields.second.set(target, list)
                        if (local !== list) fields.third.set(target, list)
                        return@before
                    } catch (_: ReflectiveOperationException) {
                        // Use the original helper path for a different ROM layout.
                    } catch (_: IllegalArgumentException) {
                        // A vendor field can have a different runtime type.
                    }
                }
                val settings = instance.getFieldOrNull("notificationSettingsManager") ?: return@before
                val list = SlideList()
                settings.putField("mAllowNotificationSlide", list)
                settings.putField("mAllowNotificationSlideLocal", list)
            }
        }
    }
}
