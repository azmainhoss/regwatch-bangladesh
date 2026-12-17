package com.amarcircular.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AssignmentInd
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amarcircular.app.ui.AppModel
import com.amarcircular.app.ui.LocalSnack
import com.amarcircular.app.ui.Nav
import com.amarcircular.app.ui.fullDate
import kotlinx.coroutines.launch

/** What the website's workspace pitch lists (frontend/services/growth.ts TEAM_TOOLS, same words). */
private val NEWS_TEAM_TOOLS = listOf(
    "Registers: every requirement becomes a task with an owner, a department and a due date",
    "My tasks: each person sees what is theirs and what is overdue",
    "Evidence and sign-off: attach the proof, your head reviews and signs it off",
    "Board report: what came this month, what is done, what is overdue, on one page",
    "Audit trail: every step recorded, ready when the inspector asks",
)

/** One What's new item; the same entries as the website (frontend/services/growth.ts NEWS). */
data class News(
    val id: String, val date: String, val title: String, val body: String, val icon: ImageVector,
    val popup: Boolean = false, val eyebrow: String? = null, val bullets: List<String> = emptyList(),
    /** "no-workspace" or "workspace": shown only to readers outside or inside a team workspace. */
    val audience: String? = null,
    /** invite, ask, workspace, settings or null. */
    val action: String? = null, val actionLabel: String? = null,
)

val NEWS = listOf(
    News("2026-12-team-tools", "2026-12-08", "Stop tracking circulars in spreadsheets",
        "Give your institution one workspace where every circular turns into work your whole team can see. Free for your institution.",
        Icons.Outlined.Workspaces, popup = true, eyebrow = "For compliance teams", bullets = NEWS_TEAM_TOOLS, audience = "no-workspace",
        action = "workspace", actionLabel = "Create your workspace"),
    News("2026-12-team-tools-ready", "2026-12-08", "Your register is ready",
        "Turn circulars into tasks, collect evidence and sign off, all in one place your team shares.",
        Icons.Outlined.Workspaces, eyebrow = "In your workspace", bullets = NEWS_TEAM_TOOLS, audience = "workspace",
        action = "workspace", actionLabel = "Open your workspace"),
    News("2026-12-invite-team", "2026-12-08", "Bring your team to Amar Circular",
        "Add colleagues to your institution's workspace, then send each circular to the person who owns it.",
        Icons.Outlined.Groups, popup = true, action = "invite", actionLabel = "Invite colleagues"),
    News("2026-12-assign", "2026-12-08", "Assign a circular to a colleague",
        "It lands on their list with your note and a due date, and they get an email. On a circular, tap ⋮ then Assign to team.",
        Icons.Outlined.AssignmentInd, action = "invite", actionLabel = "Invite colleagues"),
    News("2026-12-email", "2026-12-08", "Email a circular in one click",
        "The summary, what to do and key dates, with the original PDF attached. On a circular, tap ⋮ then Email.", Icons.Outlined.Email),
    News("2026-12-history", "2026-12-08", "See what a circular changes",
        "History shows the older circulars it amends or cancels, and the newer ones that change it.", Icons.Outlined.AccountTree),
    News("2026-12-lists", "2026-12-08", "Keep your own lists",
        "Group circulars by project, audit or department. Read later keeps the ones you'll come back to. On a circular, tap ⋮ then Add to list.",
        Icons.Outlined.TaskAlt),
    News("2026-12-alerts", "2026-12-08", "Choose what reaches your inbox",
        "Instant alerts for the departments you follow, or one daily summary of everything new.", Icons.Outlined.Email,
        action = "settings", actionLabel = "Email settings"),
    News("2026-12-mind-map", "2026-12-08", "See a whole circular as a mind map",
        "Every requirement, date and exception on one screen. Tap a part to read it.", Icons.Outlined.AccountTree),
    News("2026-12-ask", "2026-12-08", "Ask a question across every circular",
        "Type a question in plain words and get the answer with the circulars it comes from.", Icons.Outlined.AutoAwesome,
        action = "ask", actionLabel = "Ask a question"),
)

/** The items this reader should see: the workspace ones follow whether they are in a workspace. */
@Composable
fun visibleNews(model: AppModel): List<News> {
    val orgs by model.orgs.collectAsStateWithLifecycle()
    val s by model.settings.collectAsStateWithLifecycle()
    val inTeam = orgs.isNotEmpty()
    return NEWS.filter { n ->
        when (n.audience) { "workspace" -> inTeam; "no-workspace" -> !inTeam || s?.token == null; else -> true }
    }
}

/** Unread What's new items, for the red dot on Home. */
@Composable
fun unreadNews(model: AppModel): Int {
    val s by model.settings.collectAsStateWithLifecycle()
    val read = s?.newsRead.orEmpty()
    return visibleNews(model).count { it.id !in read }
}

private fun runAction(n: News, go: Nav, onInvite: () -> Unit) {
    when (n.action) {
        "workspace" -> go.workspace()
        "invite" -> onInvite()
        "ask" -> go.tab("askai")
        "settings" -> go.emailSettings()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsScreen(model: AppModel, go: Nav) {
    val items = visibleNews(model)
    var invite by remember { mutableStateOf(false) }
    // Opening the feed reads everything in it.
    LaunchedEffect(items.map { it.id }) { model.markNews(items.map { it.id }) }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("What's new") },
            navigationIcon = { IconButton(onClick = { go.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        LazyColumn(Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items, key = { it.id }) { n -> NewsCard(n) { runAction(n, go) { invite = true } } }
        }
    }
    if (invite) InviteDialog(model, go) { invite = false }
}

@Composable
private fun NewsCard(n: News, onAction: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                    Icon(n.icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(n.eyebrow ?: fullDate(n.date), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(n.title, style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(n.body, style = MaterialTheme.typography.bodyMedium)
            n.bullets.forEach { b ->
                Row(Modifier.padding(top = 6.dp)) {
                    Icon(Icons.Outlined.TaskAlt, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(b, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (n.actionLabel != null) {
                Spacer(Modifier.height(10.dp))
                FilledTonalButton(onClick = onAction) { Text(n.actionLabel) }
            }
        }
    }
}

/**
 * At most one popup per app session, never on the first launch, and only for a popup item not yet read
 * (the website's growth rules). Closing or acting on it marks it read.
 */
@Composable
fun NewsPopup(model: AppModel, go: Nav) {
    val s by model.settings.collectAsStateWithLifecycle()
    val items = visibleNews(model)
    var shown by remember { mutableStateOf<News?>(null) }
    var invite by remember { mutableStateOf(false) }
    val st = s ?: return
    LaunchedEffect(st.launches, st.token) {
        if (model.popupShown || st.launches < 2 || shown != null) return@LaunchedEffect
        val next = items.firstOrNull { it.popup && it.id !in st.newsRead } ?: return@LaunchedEffect
        model.popupShown = true
        shown = next
    }
    shown?.let { n ->
        AlertDialog(
            onDismissRequest = { model.markNews(listOf(n.id)); shown = null },
            icon = { Icon(n.icon, null) },
            title = { Text(n.title) },
            text = {
                Column {
                    Text(n.body)
                    n.bullets.forEach { b -> Text("• $b", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp)) }
                }
            },
            confirmButton = {
                if (n.actionLabel != null) TextButton(onClick = {
                    model.markNews(listOf(n.id)); shown = null
                    runAction(n, go) { invite = true }
                }) { Text(n.actionLabel) }
            },
            dismissButton = { TextButton(onClick = { model.markNews(listOf(n.id)); shown = null }) { Text("Not now") } },
        )
    }
    if (invite) InviteDialog(model, go) { invite = false }
}

const val INVITE_LINK = "https://amarcircular.com/?utm_source=invite&utm_medium=android"

/** Invite colleagues: the phone's share sheet, WhatsApp, email or a copied link (the website's invite, no token). */
@Composable
fun InviteDialog(model: AppModel, go: Nav, onClose: () -> Unit) {
    val context = LocalContext.current
    val clip = LocalClipboardManager.current
    val snack = LocalSnack.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val orgs by model.orgs.collectAsStateWithLifecycle()
    val org = orgs.firstOrNull()
    val text = "I track Bangladesh Bank, BSEC and NBR circulars on Amar Circular: every new one summarised, with what to do and by when." +
        (org?.let { " Join ${it.name} there." } ?: "") + " It's free: $INVITE_LINK"
    fun open(i: Intent) { runCatching { context.startActivity(i) } }
    AlertDialog(
        onDismissRequest = onClose,
        icon = { Icon(Icons.Outlined.Groups, null) },
        title = { Text("Invite colleagues") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Send them the link. Once they register, " + (if (org != null) "add them to ${org.name} from Team." else "create your team workspace to work together."),
                    style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { open(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=" + Uri.encode(text.replace("utm_medium=android", "utm_medium=whatsapp"))))) },
                    modifier = Modifier.fillMaxWidth()) { Text("WhatsApp") }
                OutlinedButton(onClick = {
                    open(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).putExtra(Intent.EXTRA_SUBJECT, "Bangladesh Bank circulars, one place for our team")
                        .putExtra(Intent.EXTRA_TEXT, text.replace("utm_medium=android", "utm_medium=email")))
                }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Email, null); Spacer(Modifier.width(8.dp)); Text("Email") }
                OutlinedButton(onClick = {
                    open(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Invite with"))
                }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Share, null); Spacer(Modifier.width(8.dp)); Text("Other apps") }
                TextButton(onClick = {
                    clip.setText(AnnotatedString(INVITE_LINK.replace("utm_medium=android", "utm_medium=copy")))
                    scope.launch { snack.showSnackbar("Link copied") }
                }) { Icon(Icons.Outlined.ContentCopy, null); Spacer(Modifier.width(8.dp)); Text("Copy link") }
            }
        },
        confirmButton = {
            if (org != null) TextButton(onClick = { onClose(); go.ws("team/${org.id}/-") }) { Text("Add to team") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Close") } },
    )
}
