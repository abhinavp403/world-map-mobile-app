package dev.abhinav.worldmap

import android.app.Application
import dev.abhinav.worldmap.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class WorldMapApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@WorldMapApp)
            modules(appModule)
        }
    }
}
