package com.carborator.app

import android.app.Application

/**
 * Base Application class for the Carborator Android app.
 * Used for application-level initialization and dependency injection setup.
 */
class CarboratorApplication : Application() {
    override fun onCreate() {
        super.onCreate()
    }
}
