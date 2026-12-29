package com.yifeplayte.wommo.hook.hooks

import android.util.Log

/**
 * 2.0.9：把 hook 内部的 runCatching 换成可上报的 step。
 *
 * 背景：BaseHook.init() 只在 hook() 抛异常时打 "Failed init hook"；
 * hook() 内部用 runCatching 吞掉后，日志里既没有 Inited 也没有 Failed，
 * 看上去和“没启用”完全一样（FastInstallParams 就是这样静默失效的）。
 *
 * 用法：
 *   HookGuard.step("XxxHook", "label") { ... }
 *   HookGuard.report("XxxHook")   // hook() 末尾调一次
 */
@Suppress("unused")
object HookGuard {
    private const val TAG = "WOMMO-Guard"
    private val failures = ArrayList<String>()

    @Synchronized
    fun step(owner: String, label: String, block: () -> Unit) {
        try {
            block()
        } catch (t: Throwable) {
            failures.add(owner + "/" + label + ": " + t.javaClass.simpleName)
            Log.w(TAG, "step failed: " + owner + "/" + label, t)
        }
    }

    @Synchronized
    fun report(owner: String) {
        if (failures.isEmpty()) return
        Log.w(TAG, owner + " failed steps: " + failures)
        failures.clear()
    }
}
