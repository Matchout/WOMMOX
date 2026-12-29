package com.yifeplayte.wommo.hook.hooks.singlepackage.securitycenter

import android.app.Activity
import android.app.AlertDialog
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import com.yifeplayte.wommo.hook.hooks.BaseHook
import io.github.lingqiqi5211.ezhooktool.core.loadClass
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createHook
import java.lang.reflect.Method
import java.lang.reflect.Modifier

// 诊断日志必须进 LSPosed 面板（BaseHook.init() 的 Inited/Failed 就走这条链），
// 不能只写 logcat。这里用同名 object 遮蔽 android.util.Log，调用点无需改动：
//   优先 XposedInterface.log(int, String, String)（libxposed API 102）；
//   反射失败（EzXposed 类路径变动）时退回 android.util.Log，不抛异常。
private fun xlogImpl(tag: String, msg: String) {
    val ok = runCatching {
        val ez = Class.forName("io.github.lingqiqi5211.ezhooktool.xposed.EzXposed")
        val base = ez.getDeclaredMethod("getBase").invoke(null)
            ?: return@runCatching false
        base.javaClass
            .getMethod(
                "log",
                java.lang.Integer.TYPE,
                String::class.java,
                String::class.java
            )
            .invoke(base, 4, tag, msg)
        true
    }.getOrDefault(false)
    if (!ok) android.util.Log.i(tag, msg)
}

@Suppress("unused")
private object Log {
    fun i(tag: String, msg: String) = xlogImpl(tag, msg)

    fun w(tag: String, msg: String, t: Throwable? = null) {
        xlogImpl(tag, if (t == null) msg else msg + " | " + t)
    }
}

@Suppress("unused")
object PermissionForegroundAll : BaseHook() {
    override val key = "permission_foreground_all"
    override val isEnabled get() = true

    private const val TAG = "WOMMO-PermFg"
    private const val TARGET =
        "com.miui.permcenter.permissions.PermissionAppsEditorActivity"

    // 运行时实测 id（静态资源表在本 ROM 上整体偏移 +7，勿改回 0x7F0B0B02 / 0x7F0B0AA8）
    private const val ID_SLOT = 0x7F0B00C6
    private const val ID_PROMPT = 0x7F0B0AAF

    private const val TITLE = "仅在使用中允许"
    private const val ACTION_FOREGROUND = 6

    @Volatile
    private var applyMethod: Method? = null

    @Volatile
    private var applyResolved = false

    private fun resolveApply(clazz: Class<*>): Method? {
        if (applyResolved) return applyMethod
        val found = clazz.declaredMethods.firstOrNull { m ->
            !Modifier.isStatic(m.modifiers) &&
                m.parameterTypes.size == 2 &&
                m.parameterTypes[0].name == "int" &&
                m.parameterTypes[1].name == "int" &&
                m.returnType.name == "void"
        }
        if (found != null) {
            runCatching { found.isAccessible = true }
        }
        applyMethod = found
        applyResolved = true
        Log.i(TAG, "apply method: " + (found?.name ?: "none"))
        return found
    }

    private fun menuDump(menu: Menu): String {
        val sb = StringBuilder()
        for (i in 0 until menu.size()) {
            val mi = menu.getItem(i)
            sb.append(" [")
                .append(Integer.toHexString(mi.itemId))
                .append(if (mi.isVisible) ":V:" else ":H:")
                .append(mi.title ?: "null")
                .append("]")
        }
        return sb.toString()
    }

    override fun hook() {
        val clazz = loadClass(TARGET)

        // 不能用 menu.add()：miuix ActionBarDelegateImpl 不为 after 阶段新增项建视图
        // （findItem 能找到、size 会变，但界面不显示），只能复用默认隐藏的槽位。
        // 不要反射调 W0() 做判定：R8 把 W0 内联后会留下语义失真的残留方法，
        // 实测返回值与官方实际判定相反（W0=false 但官方已正确改写菜单标题）。
        runCatching {
            val m = clazz.getDeclaredMethod("onCreateOptionsMenu", Menu::class.java)
            m.isAccessible = true
            m.createHook {
                after { param ->
                    runCatching {
                        val menu = param.args.getOrNull(0) as? Menu ?: return@after
                        val slot = menu.findItem(ID_SLOT) ?: return@after
                        slot.isVisible = true
                        slot.setTitle(TITLE)
                        menu.findItem(ID_PROMPT)?.isVisible = true
                        // 只打注入后的最终状态，一处日志即可核对，避免误判
                        Log.i(TAG, "slot ready" + menuDump(menu))
                    }.onFailure { Log.w(TAG, "menu inject failed", it) }
                }
            }
        }.onFailure { Log.w(TAG, "hook onCreateOptionsMenu failed", it) }

        runCatching {
            val m = clazz.getDeclaredMethod("onOptionsItemSelected", MenuItem::class.java)
            m.isAccessible = true
            m.createHook {
                before { param ->
                    val item = param.args.getOrNull(0) as? MenuItem ?: return@before
                    if (item.itemId != ID_SLOT) return@before
                    val activity = param.thisObject as? Activity ?: return@before
                    param.result = true
                    confirm(activity, clazz)
                }
            }
        }.onFailure { Log.w(TAG, "hook onOptionsItemSelected failed", it) }
    }

    private fun confirm(activity: Activity, clazz: Class<*>) {
        if (activity.isFinishing || activity.isDestroyed) {
            apply(activity, clazz)
            return
        }
        runCatching {
            AlertDialog.Builder(activity)
                .setTitle(TITLE)
                .setMessage("确定将该权限组下所有应用的此权限设置为「仅在使用中允许」？")
                .setPositiveButton("确定") { _, _ ->
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        apply(activity, clazz)
                    }
                }
                .setNegativeButton("取消", null)
                .show()
        }.onFailure {
            Log.w(TAG, "dialog failed, apply directly", it)
            apply(activity, clazz)
        }
    }

    private fun apply(activity: Activity, clazz: Class<*>) {
        val m = resolveApply(clazz)
        if (m == null) {
            Log.w(TAG, "no (int,int)void method on " + clazz.name)
            toast(activity, "未找到批量设置方法")
            return
        }
        runCatching { m.invoke(activity, ACTION_FOREGROUND, 0) }
            .onSuccess {
                Log.i(TAG, "applied via " + m.name + " action=" + ACTION_FOREGROUND)
                toast(activity, "已设为仅在使用中允许")
            }
            .onFailure {
                Log.w(TAG, "apply failed via " + m.name, it)
                toast(activity, "设置失败: " + (it.message ?: ""))
            }
    }

    private fun toast(activity: Activity, msg: String) {
        runCatching {
            activity.runOnUiThread {
                runCatching {
                    Toast.makeText(activity, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
