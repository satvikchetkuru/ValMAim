package com.valmaim.app

import android.app.Application
import android.content.Context
import com.valmaim.app.data.SettingsStore
import com.valmaim.app.inject.ShizukuBridge
import org.opencv.android.OpenCVLoader

class ValMAimApp : Application() {

    lateinit var settings: SettingsStore
        private set

    @Volatile
    var openCvReady: Boolean = false
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        settings = SettingsStore(this)
        openCvReady = runCatching { OpenCVLoader.initLocal() }.getOrDefault(false)
        ShizukuBridge.init(this)
    }

    companion object {
        @Volatile
        private lateinit var instance: ValMAimApp

        val ctx: Context get() = instance.applicationContext
        val store: SettingsStore get() = instance.settings
    }
}
