package software.henrik.template

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber

@HiltAndroidApp
class TemplateApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (_root_ide_package_.androidx.multidex.BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
    }
}
