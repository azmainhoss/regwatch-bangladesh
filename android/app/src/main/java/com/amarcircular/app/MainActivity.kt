package com.amarcircular.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.amarcircular.app.ui.AmarRoot

class MainActivity : ComponentActivity() {
    private var openId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge(
            navigationBarStyle = androidx.activity.SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        openId = circularIdFrom(intent)
        debugRewind(intent)
        setContent { AmarRoot(openId = openId, onOpened = { openId = null }) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openId = circularIdFrom(intent)
        debugRewind(intent)
    }

    /** Debug builds: `adb shell am start -n com.amarcircular.app/.MainActivity --ei rewind 3` replays the last 3 alerts. */
    private fun debugRewind(intent: Intent?) {
        val n = intent?.getIntExtra("rewind", 0) ?: 0
        if (BuildConfig.DEBUG && n > 0) com.amarcircular.app.notify.Alerts.checkNow(this, rewind = n)
    }

    /** amarcircular://circular/<id> from a notification. */
    private fun circularIdFrom(intent: Intent?): String? {
        val uri = intent?.data ?: return null
        return if (uri.scheme == "amarcircular" && uri.host == "circular") uri.lastPathSegment else null
    }
}
