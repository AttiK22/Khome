package com.kiptv.home.design

import com.kiptv.home.BuildConfig

/**
 * Lab builds only (`assembleLab`): effects that can be switched off one at a time, to measure on a real TV what
 * each one costs. `am start -n com.kiptv.home.lab/com.kiptv.home.HomeActivity --es lab "rest,lift"`.
 * In every other build nothing is ever off.
 */
object Lab {
    @Volatile private var off: Set<String> = emptySet()

    fun set(list: String?) {
        if (!BuildConfig.LAB) return
        off = list?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet().orEmpty()
    }

    /** False only in a lab build told to leave [name] out. */
    fun on(name: String): Boolean = !BuildConfig.LAB || name !in off
}
