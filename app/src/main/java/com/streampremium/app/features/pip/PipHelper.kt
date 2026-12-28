package com.streampremium.app.features.pip

import android.app.Activity
import android.app.PictureInPictureParams
import android.os.Build
import android.util.Rational

object PipHelper {
    fun buildParams(aspectWidth: Int = 16, aspectHeight: Int = 9): PictureInPictureParams {
        val ratio = Rational(aspectWidth.coerceAtLeast(1), aspectHeight.coerceAtLeast(1))
        val builder = PictureInPictureParams.Builder().setAspectRatio(ratio)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(true)
        }
        return builder.build()
    }

    fun enterPip(activity: Activity): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return activity.enterPictureInPictureMode(buildParams())
    }
}
