package co.gorkem.namaz.wear

import android.app.Application
import co.gorkem.namaz.wear.di.WearDataEntryPoint
import dagger.hilt.EntryPoints
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class WearApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            EntryPoints.get(this, WearDataEntryPoint::class.java)
                .dataLayerService
                .startListening()
        } catch (_: Exception) {
        }
    }
}
