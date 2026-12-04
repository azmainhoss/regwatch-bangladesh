package com.amarcircular.app

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.amarcircular.app.data.Api
import com.amarcircular.app.data.Prefs
import com.amarcircular.app.notify.Alerts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class AmarApp : Application(), SingletonImageLoader.Factory {
    lateinit var prefs: Prefs
    lateinit var api: Api
    @Volatile var token: String? = null
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        instance = this
        prefs = Prefs(this)
        api = Api { token }
        Alerts.createChannel(this)
        scope.launch { prefs.settings.collect { token = it.token } }
        // Keep the background check in step with the alert switch.
        scope.launch {
            prefs.settings.map { it.alerts }.distinctUntilChanged().collect { on ->
                if (on) Alerts.schedule(this@AmarApp) else Alerts.cancel(this@AmarApp)
            }
        }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        .components { add(OkHttpNetworkFetcherFactory(callFactory = { api.http })) }
        .build()

    companion object {
        lateinit var instance: AmarApp
            private set
    }
}
