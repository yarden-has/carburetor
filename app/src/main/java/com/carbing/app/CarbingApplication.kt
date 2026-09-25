package com.carbing.app

import android.app.Application

/**
 * Base Application class for the Carbing Android app.
 * Used for application-level initialization and dependency injection setup.
 */
class CarbingApplication : Application() {
    override fun onCreate() {
        super.onCreate()
    }
}
