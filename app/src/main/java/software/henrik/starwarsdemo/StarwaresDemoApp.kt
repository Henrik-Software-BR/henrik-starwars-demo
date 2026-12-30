package software.henrik.starwarsdemo

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber

@HiltAndroidApp
class StarwaresDemoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (androidx.multidex.BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
    }
}
