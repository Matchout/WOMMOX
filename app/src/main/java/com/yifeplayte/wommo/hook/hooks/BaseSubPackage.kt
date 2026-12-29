package com.yifeplayte.wommo.hook.hooks

import com.yifeplayte.wommo.hook.utils.Log
import com.yifeplayte.wommo.hook.utils.isHostPackage
import com.yifeplayte.wommo.utils.ClassScanner.scanObjectOf
import java.util.concurrent.atomic.AtomicBoolean

abstract class BaseSubPackage(
    val packageName: String,
    val subPackageName: String
) {
    private val listening = AtomicBoolean()
    private val installing = AtomicBoolean()
    @Volatile protected var installed = false
        private set

    open val hooks: List<BaseSubHook> by lazy {
        scanObjectOf<BaseSubHook>(javaClass.packageName + "." + javaClass.simpleName.lowercase())
    }

    fun init() {
        if (!isHostPackage(packageName) || installed || !listening.compareAndSet(false, true)) return
        runCatching {
            initClassLoader()
        }.onFailure {
            listening.set(false)
            Log.e("Failed init sub-package classloader for: $subPackageName in: $packageName", it)
        }
    }

    // A loader callback can race another callback or re-enter while hooks are installed.
    protected fun installOnce(loader: ClassLoader) {
        if (installed || !installing.compareAndSet(false, true)) return
        try {
            if (installed) return
            Log.initBatch(subPackageName) {
                hooks.forEach { it.init(loader) }
            }
            installed = true
            if (com.yifeplayte.wommo.BuildConfig.DEBUG) Log.i("Inited sub-package: ${this.javaClass.simpleName} in: $packageName")
        } catch (failure: Throwable) {
            Log.e("Failed init sub-package: ${this.javaClass.simpleName} in: $packageName", failure)
        } finally {
            installing.set(false)
        }
    }

    abstract fun initClassLoader()
}
