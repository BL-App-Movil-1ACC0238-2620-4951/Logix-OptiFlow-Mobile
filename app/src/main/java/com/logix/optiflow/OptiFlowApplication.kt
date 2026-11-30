package com.logix.optiflow

import android.app.Application
import com.logix.optiflow.data.push.PushNotifications
import com.logix.optiflow.i18n.AppText
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class OptiFlowApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppText.init(this)
        PushNotifications.createChannel(this)
    }
}
