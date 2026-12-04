package com.example.pingpong

import android.app.Application
import com.google.firebase.FirebaseApp

class PingPongApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        } catch (_: Exception) {
            // Firebase optional if config missing
        }
        // Play Games Services v2 (no-op until project ID is set in games-ids.xml)
        try {
            PlayGamesRepository.getInstance(this).initializeSdk()
        } catch (_: Exception) {
        }
    }
}
