package com.gravitywell.game

import android.app.Application
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import dagger.hilt.android.HiltAndroidApp

/**
 * Main Application class for Gravity Well game.
 * Sets up Hilt dependency injection.
 */
@HiltAndroidApp
class GravityWellApplication : Application() {

    override fun onCreate() {
        super.onCreate()
    }
}
