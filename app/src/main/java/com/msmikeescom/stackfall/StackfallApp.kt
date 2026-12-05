package com.msmikeescom.stackfall

import android.app.Application

class StackfallApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
