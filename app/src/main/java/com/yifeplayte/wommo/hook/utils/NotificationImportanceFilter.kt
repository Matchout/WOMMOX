package com.yifeplayte.wommo.hook.utils

import android.service.notification.NotificationListenerService.Ranking
import io.github.lingqiqi5211.ezhooktool.core.callMethod
import io.github.lingqiqi5211.ezhooktool.core.getFieldOrNull
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap

internal object NotificationImportanceFilter {
    private val representatives = ConcurrentHashMap<Class<*>, Method>()
    private val rankings = ConcurrentHashMap<Class<*>, Field>()

    private fun ranking(entry: Any): Any? {
        val representative = representatives.getOrPut(entry.javaClass) {
            entry.javaClass.getMethod("getRepresentativeEntry").apply { isAccessible = true }
        }.invoke(entry) ?: return null
        val fieldRanking = rankings.getOrPut(representative.javaClass) {
            var type: Class<*>? = representative.javaClass
            while (type != null) {
                try {
                    return@getOrPut type.getDeclaredField("mRanking").apply { isAccessible = true }
                } catch (_: NoSuchFieldException) {
                    type = type.superclass
                }
            }
            throw NoSuchFieldException("mRanking")
        }
        return fieldRanking.get(representative)
    }

    private fun keep(entry: Any?): Boolean {
        if (entry == null) return false
        val ranking = try {
            ranking(entry)
        } catch (_: ReflectiveOperationException) {
            // Preserve the original helper lookup on ROMs with non-public accessors.
            entry.callMethod("getRepresentativeEntry")?.getFieldOrNull("mRanking")
        } ?: return false
        val importance = if (ranking is Ranking) ranking.importance
            else ranking.callMethod("getImportance") as? Int ?: return false
        return importance > 1
    }

    // Return null to leave the original argument untouched when nothing was removed.
    fun replacement(entries: List<Any?>): ArrayList<Any?>? {
        var result: ArrayList<Any?>? = null
        var index = 0
        for (entry in entries) {
            if (keep(entry)) {
                result?.add(entry)
            } else if (result == null) {
                val filtered = ArrayList<Any?>(entries.size)
                val prefix = entries.iterator()
                repeat(index) { filtered.add(prefix.next()) }
                result = filtered
            }
            index++
        }
        return result
    }
}
