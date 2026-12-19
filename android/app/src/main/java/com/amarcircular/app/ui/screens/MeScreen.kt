package com.amarcircular.app.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationAdd
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amarcircular.app.BuildConfig
import com.amarcircular.app.notify.Alerts
import com.amarcircular.app.ui.AppModel
import com.amarcircular.app.ui.LocalSnack
import com.amarcircular.app.ui.Nav
import com.amarcircular.app.ui.components.Illustration
import kotlinx.coroutines.launch

@Composable
fun MeScreen(model: AppModel, go: Nav) {
    val s by model.settings.collectAsStateWithLifecycle()
    val audience by model.audience.collectAsStateWithLifecycle()
    val me by model.me.collectAsStateWithLifecycle()
    val settings = s ?: return
    val context = LocalContext.current
    val snack = LocalSnack.current
    val scope = rememberCoroutineScope()
    var permTick by remember { mutableIntStateOf(0) }
    var invite by remember { mutableStateOf(false) }
    if (invite) InviteDialog(model, go) { invite = false }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        permTick++
        if (ok) { model.setAlerts(true); Alerts.checkNow(context) }
        else scope.launch { snack.showSnackbar("Alerts are blocked in Android settings for this app.") }
    }
    val allowed = remember(permTick, settings.alerts) { Alerts.allowed(context) }
    val alertsOn = settings.alerts && allowed

    fun turnAlerts(on: Boolean) {
        if (on && !allowed && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else model.setAlerts(on)
    }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        if (settings.token == null) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Illustration(Icons.Outlined.Person, size = 148.dp)
                Spacer(Modifier.height(16.dp))
                Text("Your circulars, your way", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text("Save circulars, ask questions, and see what applies to you.", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { go.auth("register") }, Modifier.height(48.dp)) { Text("Register free") }
                    OutlinedButton(onClick = { go.auth("signin") }, Modifier.height(48.dp)) { Text("Sign in") }
                }
            }
        } else {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                    Text((settings.name ?: settings.email ?: "?").trim().take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(settings.name?.takeIf { it.isNotBlank() } ?: settings.email?.substringBefore('@') ?: "Your account", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                    Text(settings.email ?: "", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            // Sign-up details that were skipped (as on the website): shown until a phone number is saved.
            if (me != null && me?.phone_number.isNullOrBlank()) {
                Row_(Icons.Outlined.Badge, "Finish your details", "Your name, phone and company", onClick = { go.auth("details") })
            }
            Row_(Icons.Outlined.Business, "Institution type", audience?.institution_label ?: "Not set", onClick = { go.institution() })
            Row_(Icons.Outlined.Groups, "Team workspace", "Registers, tasks, sign-off and reports", onClick = { go.workspace() })
            Row_(Icons.Outlined.Email, "Email settings", "Daily summary, regulators and departments you follow", onClick = { go.emailSettings() })
            Row_(Icons.Outlined.PersonAdd, "Invite colleagues", "Share Amar Circular with your team", onClick = { invite = true })
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        Row_(Icons.Outlined.Notifications, "New circular alerts", if (alertsOn) "On" else "Off", onClick = { turnAlerts(!alertsOn) }) {
            Switch(checked = alertsOn, onCheckedChange = { turnAlerts(it) })
        }
        if (settings.token != null && audience?.institution_type != null && alertsOn) {
            Row_(Icons.Outlined.HowToReg, "Only what applies to me", audience?.institution_label, onClick = { model.setAlertsForYou(!settings.alertsForYouOnly) }) {
                Switch(checked = settings.alertsForYouOnly, onCheckedChange = { model.setAlertsForYou(it) })
            }
        }
        // Developer check only: release builds never show it.
        if (BuildConfig.DEBUG && alertsOn) Row_(Icons.Outlined.NotificationAdd, "Send a test alert", "Shows the newest circular", onClick = {
            Alerts.checkNow(context, test = true)
            scope.launch { snack.showSnackbar("Test alert on its way") }
        })

        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        val themes = listOf("system" to Icons.Outlined.BrightnessAuto, "light" to Icons.Outlined.LightMode, "dark" to Icons.Outlined.DarkMode)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
            themes.forEachIndexed { i, (key, icon) ->
                SegmentedButton(
                    selected = settings.theme == key, onClick = { model.setTheme(key) },
                    shape = SegmentedButtonDefaults.itemShape(i, themes.size),
                    icon = {}, label = { Icon(icon, when (key) { "system" -> "Match phone"; "light" -> "Light"; else -> "Dark" }) },
                )
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Row_(Icons.Outlined.Info, "About and sources", "Independent app · official sources", onClick = { go.about() })
        Row_(Icons.Outlined.Campaign, "What's new", null, onClick = { go.news() })
        Row_(Icons.AutoMirrored.Outlined.MenuBook, "Guides", "Rules explained in plain words", onClick = { go.guides() })
        Row_(Icons.AutoMirrored.Outlined.OpenInNew, "amarcircular.com", null, onClick = {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.WEB_BASE)))
        })
        if (settings.token != null) Row_(Icons.AutoMirrored.Outlined.Logout, "Sign out", null, onClick = { model.signOut() })
        Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(start = 20.dp, top = 12.dp))
    }
}

@Composable
private fun Row_(
    icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String?,
    onClick: () -> Unit, trailing: (@Composable () -> Unit)? = null,
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = sub?.let { { Text(it) } },
        leadingContent = { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) },
        trailingContent = trailing,
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 4.dp),
    )
}
