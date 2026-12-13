package com.example.androidsubbotin2

import android.app.Application
import timber.log.Timber

class App : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        Timber.plant(Timber.DebugTree())
        graph = AppGraph(this)
    }
}