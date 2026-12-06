package com.doumdoum.edt.ui

import android.app.Activity
import com.doumdoum.edt.network.Session
import com.google.android.material.color.DynamicColors

object ThemeHelper {

    fun apply(activity: Activity) {
        if (Session.flag(activity, Session.FLAG_DYNAMIC_COLORS, false)) {
            DynamicColors.applyToActivityIfAvailable(activity)
        }
    }
}
