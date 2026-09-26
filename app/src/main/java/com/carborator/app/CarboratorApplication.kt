package com.carburetor.app

import android.app.Application

/**
 * Base Application class for the Carburetor Android app.
 * Used for application-level initialization and dependency injection setup.
 */
class CarburetorApplication : Application() {
    override fun onCreate() {
        super.onCreate()
    }
}
