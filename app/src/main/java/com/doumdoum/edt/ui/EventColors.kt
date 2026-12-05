package com.doumdoum.edt.ui

import android.content.Context
import com.doumdoum.edt.R

object EventColors {

    fun palette(context: Context): IntArray {
        val typedArray = context.resources.obtainTypedArray(R.array.event_colors)
        val colors = IntArray(typedArray.length()) { typedArray.getColor(it, 0) }
        typedArray.recycle()
        return colors
    }
}
