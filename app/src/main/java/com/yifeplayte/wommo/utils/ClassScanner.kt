package com.yifeplayte.wommo.utils

import android.util.Log
import io.github.lingqiqi5211.ezhooktool.core.callMethod
import io.github.lingqiqi5211.ezhooktool.core.getFieldOrNull
import io.github.lingqiqi5211.ezhooktool.core.getFieldOrNullAs
import java.util.Enumeration

object ClassScanner {
    private const val ROOT = "com.yifeplayte.wommo.hook.hooks."
    private val moduleLoader = ClassScanner::class.java.classLoader!!

    // Owned by this module generation. Never retain host loaders or their classes.
    private val hookNames by lazy { enumerate(moduleLoader, ROOT) }

    @Suppress("UNCHECKED_CAST")
    private fun enumerate(loader: ClassLoader, prefix: String): List<String> {
        val path = loader.getFieldOrNull("pathList") ?: error("Missing DEX path list")
        val elements = path.getFieldOrNullAs<Array<*>>("dexElements") ?: error("Missing DEX elements")
        return buildList {
            for (element in elements) {
                val dex = element?.getFieldOrNull("dexFile") ?: continue
                val names = dex.callMethod("entries") as? Enumeration<String> ?: continue
                while (names.hasMoreElements()) {
                    val name = names.nextElement()
                    if (name.startsWith(prefix) && '$' !in name) add(name)
                }
            }
        }
    }

    @PublishedApi
    internal fun candidates(packageName: String, loader: ClassLoader): List<String> =
        if (loader === moduleLoader && packageName.startsWith(ROOT)) hookNames
        else enumerate(loader, packageName)

    inline fun <reified T> scanObjectOf(
        packageName: String, classLoader: ClassLoader = ClassScanner::class.java.classLoader!!
    ): List<T> = runCatching {
        val prefix = "$packageName."
        candidates(packageName, classLoader).mapNotNull { entry ->
            if (entry != packageName && !entry.startsWith(prefix)) return@mapNotNull null
            try {
                val entryClass = Class.forName(entry, false, classLoader)
                if (!T::class.java.isAssignableFrom(entryClass)) null
                else entryClass.getField("INSTANCE").get(null) as T?
            } catch (_: Throwable) {
                null
            }
        }.distinct()
    }.getOrElse {
        Log.e("ClassScanner", "scanObjectOf crashed", it)
        emptyList()
    }
}
