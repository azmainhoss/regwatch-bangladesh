package com.amarcircular.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amarcircular.app.data.AlertChannel
import com.amarcircular.app.data.AlertItem
import com.amarcircular.app.data.AlertPrefs
import com.amarcircular.app.data.ApiError
import com.amarcircular.app.data.AudienceMe
import com.amarcircular.app.ui.AppModel
import com.amarcircular.app.ui.LocalSnack
import com.amarcircular.app.ui.Nav
import com.amarcircular.app.ui.components.EmptyState
import com.amarcircular.app.ui.components.ErrorState
import com.amarcircular.app.ui.components.RegisterState
import com.amarcircular.app.ui.components.SkeletonRows
import com.amarcircular.app.ui.niceDate
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Bar(title: String, go: Nav, actions: @Composable () -> Unit = {}) = TopAppBar(
    title = { Text(title) },
    navigationIcon = { IconButton(onClick = { go.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
    actions = { actions() },
    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
)

/** The website's alerts inbox (/alerts): new circulars and team work, unread first marked; tap to open. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(model: AppModel, go: Nav) {
    val settings by model.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snack = LocalSnack.current
    var alerts by remember { mutableStateOf<List<AlertItem>?>(null) }
    var next by remember { mutableStateOf<String?>(null) }
    var unread by remember { mutableIntStateOf(0) }
    var onlyUnread by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }
    val signedIn = settings?.token != null

    LaunchedEffect(tick, onlyUnread, signedIn) {
        if (!signedIn) return@LaunchedEffect
        error = null
        try { val p = model.api.alerts(unread = onlyUnread); alerts = p.alerts; next = p.next_before; unread = p.unread_count; model.unread.value = unread }
        catch (e: ApiError) { error = e.message }
        refreshing = false
    }
    fun open(a: AlertItem) {
        scope.launch {
            if (a.read_at == null) runCatching { model.api.markAlert(a.id, true) }.onSuccess { r ->
                unread = r.unread_count; model.unread.value = unread
                alerts = alerts?.map { if (it.id == a.id) it.copy(read_at = "now") else it }
            }
        }
        a.document?.id?.let { go.circular(it) } ?: run {
            Regex("/workspace/([0-9a-f-]{36})/items/([0-9a-f-]{36})").find(a.link)?.let { m -> go.ws("item/${m.groupValues[1]}/${m.groupValues[2]}") }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Bar("Alerts", go) {
            if (signedIn && unread > 0) IconButton(onClick = {
                scope.launch {
                    try {
                        val r = model.api.readAll(java.time.Instant.now().toString()); unread = r.unread_count; model.unread.value = unread
                        alerts = alerts?.map { it.copy(read_at = it.read_at ?: "now") }
                    } catch (e: ApiError) { snack.showSnackbar(e.message ?: "") }
                }
            }) { Icon(Icons.Outlined.DoneAll, "Mark all read") }
            if (signedIn) IconButton(onClick = { go.emailSettings() }) { Icon(Icons.Outlined.Settings, "Email settings") }
        }
        if (!signedIn) {
            RegisterState(Icons.Outlined.NotificationsNone, "Your alerts in one place",
                "Register free to get new circulars, deadlines and your team's work here.",
                onRegister = { go.auth("register") }, onSignIn = { go.auth("signin") })
            return@Column
        }
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!onlyUnread, { onlyUnread = false }, label = { Text("All") })
            FilterChip(onlyUnread, { onlyUnread = true }, label = { Text("Unread $unread") })
        }
        val list = alerts
        when {
            list == null && error != null -> ErrorState(error!!, onRetry = { tick++ })
            list == null -> SkeletonRows(6)
            list.isEmpty() -> EmptyState(Icons.Outlined.NotificationsNone, if (onlyUnread) "All read" else "No alerts yet",
                "New circulars from the regulators you follow show here.")
            else -> PullToRefreshBox(refreshing, onRefresh = { refreshing = true; tick++ }, Modifier.fillMaxSize()) {
                LazyColumn(Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(list, key = { it.id }) { a ->
                        Row(Modifier.fillMaxWidth().clickable { open(a) }.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Box(Modifier.padding(top = 6.dp).size(8.dp).clip(CircleShape)
                                .background(if (a.read_at == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(a.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (a.read_at == null) FontWeight.SemiBold else FontWeight.Normal),
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                                if (a.body.isNotBlank()) Text(a.body, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(listOfNotNull(a.organization_name, niceDate(a.created_at)).joinToString(" · "), style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                    if (next != null) item {
                        TextButton(onClick = {
                            scope.launch { runCatching { model.api.alerts(before = next, unread = onlyUnread) }.onSuccess { p -> alerts = list + p.alerts; next = p.next_before } }
                        }, modifier = Modifier.padding(16.dp)) { Text("Load older") }
                    }
                }
            }
        }
    }
}

private val REGS = listOf("BB" to "Bangladesh Bank", "BSEC" to "BSEC", "NBR" to "NBR")
private val MODES = listOf("DIGEST" to "Daily summary", "INSTANT" to "Right away", "OFF" to "Off")

/** The website's /alerts/settings: what reaches the reader's email, which regulators, departments and words. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmailSettingsScreen(model: AppModel, go: Nav) {
    val scope = rememberCoroutineScope()
    val snack = LocalSnack.current
    var prefs by remember { mutableStateOf<AlertPrefs?>(null) }
    var me by remember { mutableStateOf<AudienceMe?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    var keyword by remember { mutableStateOf("") }
    LaunchedEffect(tick) {
        error = null
        try { prefs = model.api.alertPrefs(); me = model.api.audience() } catch (e: ApiError) { error = e.message }
    }
    fun save(p: AlertPrefs) {
        val before = prefs
        prefs = p
        scope.launch {
            try { prefs = model.api.saveAlertPrefs(p); snack.currentSnackbarData?.dismiss(); snack.showSnackbar("Saved") }
            catch (e: ApiError) { prefs = before; snack.showSnackbar(e.message ?: "Couldn't save"); if (e.status == 409) tick++ }
        }
    }
    Column(Modifier.fillMaxSize()) {
        Bar("Email settings", go)
        val p = prefs
        when {
            p == null && error != null -> ErrorState(error!!, onRetry = { tick++ })
            p == null -> SkeletonRows(5)
            else -> Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Send me email", style = MaterialTheme.typography.titleMedium)
                        Text("Turn off to stop every email from Amar Circular.", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(p.email_enabled, { save(p.copy(email_enabled = it)) })
                }
                if (!p.email_configured) Text("Email is paused on the server for now; your choices are kept.", style = MaterialTheme.typography.bodySmall)
                HorizontalDivider()
                val groups = p.options.groups.ifEmpty { listOf(com.amarcircular.app.data.AlertGroup("library", "New circulars")) }
                groups.forEach { g ->
                    val ch = p.channels[g.id] ?: AlertChannel()
                    Text(g.label.ifBlank { g.id }, style = MaterialTheme.typography.titleSmall)
                    if (g.description.isNotBlank()) Text(g.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MODES.forEach { (k, l) ->
                            FilterChip(ch.email == k, { save(p.copy(channels = p.channels + (g.id to ch.copy(email = k)))) }, enabled = p.email_enabled,
                                label = { Text(l + if (k == "DIGEST" && p.digest_time != null && g.id == "library") " (${p.digest_time})" else "") })
                        }
                    }
                }
                HorizontalDivider()
                Text("Regulators you follow", style = MaterialTheme.typography.titleSmall)
                Text("Their new documents reach your alerts and daily email.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                val followed = me?.regulators.orEmpty()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    REGS.forEach { (code, label) ->
                        FilterChip(code in followed, {
                            val nextRegs = if (code in followed) followed - code else followed + code
                            if (nextRegs.isEmpty()) { scope.launch { snack.showSnackbar("Follow at least one regulator") }; return@FilterChip }
                            scope.launch { try { me = model.api.setRegulators(nextRegs) } catch (e: ApiError) { snack.showSnackbar(e.message ?: "") } }
                        }, label = { Text(label) })
                    }
                }
                HorizontalDivider()
                Text("Only these departments (none ticked = all)", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    p.options.department_codes.filter { !it.code.contains(" ") }.forEach { d ->
                        val on = d.code in p.library_department_codes
                        FilterChip(on, {
                            save(p.copy(library_department_codes = if (on) p.library_department_codes - d.code else p.library_department_codes + d.code))
                        }, label = { Text(d.code) })
                    }
                }
                Text("Only circulars with these words (optional)", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    p.library_keywords.forEach { k ->
                        InputChip(true, { save(p.copy(library_keywords = p.library_keywords - k)) }, label = { Text("$k  ✕") })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(keyword, { keyword = it.take(60) }, Modifier.weight(1f), singleLine = true, label = { Text("Add a word") })
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        val k = keyword.trim()
                        if (k.length >= 2 && k !in p.library_keywords) save(p.copy(library_keywords = p.library_keywords + k))
                        keyword = ""
                    }, enabled = keyword.trim().length >= 2 && p.library_keywords.size < 20) { Text("Add") }
                }
                val muted = me?.not_interested.orEmpty()
                if (muted.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Topics you said are not for you", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        muted.forEach { i ->
                            InputChip(true, {
                                scope.launch { try { me = model.api.setInterest(i.tag, false) } catch (e: ApiError) { snack.showSnackbar(e.message ?: "") } }
                            }, label = { Text(i.label.ifBlank { i.tag } + "  ✕") })
                        }
                    }
                }
            }
        }
    }
}
