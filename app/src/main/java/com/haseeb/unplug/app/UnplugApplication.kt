package com.haseeb.unplug.app

import android.app.Application

class UnplugApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
