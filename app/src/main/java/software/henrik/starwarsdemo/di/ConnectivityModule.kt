package software.henrik.starwarsdemo.di

import android.content.Context
import android.net.ConnectivityManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import software.henrik.starwarsdemo.data.connectivity.AndroidConnectivityMonitor
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityMonitor
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ConnectivityModule {
    @Provides
    @Singleton
    fun provideConnectivityMonitor(@ApplicationContext context: Context): ConnectivityMonitor =
        AndroidConnectivityMonitor(context.getSystemService(ConnectivityManager::class.java))
}