package com.amarcircular.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.amarcircular.app.notify.Alerts
import com.amarcircular.app.ui.components.Illustration

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onDone() }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        Illustration(Icons.Outlined.NotificationsActive, size = 210.dp)
        Spacer(Modifier.height(28.dp))
        Text("Every Bangladesh Bank, BSEC and NBR circular, the day it lands", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
            textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Feature(Icons.Outlined.TaskAlt, "What to do and by when")
            Feature(Icons.Outlined.Verified, "Every point linked to its page")
            Feature(Icons.Outlined.AutoAwesome, "Ask in English or Bangla")
        }
        Spacer(Modifier.weight(1.2f))
        Button(
            onClick = {
                if (Build.VERSION.SDK_INT >= 33 && !Alerts.allowed(context)) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else onDone()
            },
            modifier = Modifier.fillMaxWidth().height(54.dp),
        ) {
            Icon(Icons.Outlined.NotificationsActive, null, Modifier.size(20.dp)); Spacer(Modifier.size(10.dp)); Text("Turn on alerts")
        }
        TextButton(onClick = onDone, modifier = Modifier.padding(top = 4.dp)) { Text("Not now") }
        // Google Play, government information: say plainly, before anything else, that this is not a government app.
        Text(DISCLAIMER + " Each circular links to its official source.", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun Feature(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        Spacer(Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}
