package com.amarcircular.app.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amarcircular.app.data.ApiError
import com.amarcircular.app.data.AuditEvent
import com.amarcircular.app.data.Item
import com.amarcircular.app.data.ItemDetail
import com.amarcircular.app.data.MeInOrg
import com.amarcircular.app.data.Member
import com.amarcircular.app.data.MyOrg
import com.amarcircular.app.data.OrgDept
import com.amarcircular.app.data.Register
import com.amarcircular.app.data.Report
import com.amarcircular.app.data.WTask
import com.amarcircular.app.ui.AppModel
import com.amarcircular.app.ui.LocalSnack
import com.amarcircular.app.ui.LocalStatus
import com.amarcircular.app.ui.Nav
import com.amarcircular.app.ui.components.EmptyState
import com.amarcircular.app.ui.components.ErrorState
import com.amarcircular.app.ui.components.RegisterState
import com.amarcircular.app.ui.components.SkeletonRows
import com.amarcircular.app.ui.fullDate
import com.amarcircular.app.ui.niceDate
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneOffset

/** What the website's workspace pitch lists (frontend/services/growth.ts TEAM_TOOLS). */
val TEAM_TOOLS = listOf(
    "Registers: every requirement becomes a task with an owner, a department and a due date",
    "My tasks: each person sees what is theirs and what is overdue",
    "Evidence and sign-off: attach the proof, your head reviews and signs it off",
    "Board report: what came this month, what is done, what is overdue, on one page",
    "Audit trail: every step recorded, ready when the inspector asks",
)

/** Loads something for a screen, with a retry and pull-to-refresh. */
private class Load<T>(val value: T?, val error: String?, val retry: () -> Unit, val refreshing: Boolean)

@Composable
private fun <T> rememberLoad(vararg keys: Any?, block: suspend () -> T): Load<T> {
    var value by remember { mutableStateOf<T?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }
    LaunchedEffect(tick, *keys) {
        error = null
        try { value = block() } catch (e: ApiError) { error = e.message }
        refreshing = false
    }
    return Load(value, error, { refreshing = true; tick++ }, refreshing)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WsScaffold(title: String, go: Nav, actions: @Composable () -> Unit = {}, body: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = { IconButton(onClick = { go.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            actions = { actions() },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        Box(Modifier.fillMaxSize().navigationBarsPadding()) { body() }
    }
}

/** Status words and colours, as on the website's workspace. */
@Composable
private fun statusLook(s: String): Pair<String, Color> {
    val st = LocalStatus.current
    return when (s) {
        "NOT_STARTED" -> "Not started" to MaterialTheme.colorScheme.outline
        "IN_PROGRESS" -> "In progress" to Color(0xFF2E6C96)
        "EVIDENCE_SUBMITTED" -> "Awaiting sign-off" to st.warn
        "COMPLIANT" -> "Compliant" to st.ok
        "EXEMPTED" -> "Exempted" to MaterialTheme.colorScheme.outline
        "OVERDUE" -> "Overdue" to st.bad
        "PENDING" -> "To do" to MaterialTheme.colorScheme.outline
        "SUBMITTED" -> "Submitted" to st.warn
        "APPROVED" -> "Approved" to st.ok
        "REJECTED" -> "Rejected" to st.bad
        "CANCELLED" -> "Cancelled" to MaterialTheme.colorScheme.outline
        else -> s.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() } to MaterialTheme.colorScheme.outline
    }
}

@Composable
private fun StatusPill(s: String) {
    val (label, color) = statusLook(s)
    Box(Modifier.clip(CircleShape).background(color.copy(alpha = 0.12f)).padding(horizontal = 8.dp, vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = color)
    }
}

private fun roleName(r: String) = when (r) {
    "ORG_ADMIN" -> "Admin"; "COMPLIANCE_HEAD" -> "Compliance head"; "COMPLIANCE_OFFICER" -> "Compliance officer"
    "DEPARTMENT_LEAD" -> "Department lead"; "REVIEWER" -> "Reviewer"; "ANALYST" -> "Analyst"; "AUDITOR" -> "Auditor"
    "VIEWER" -> "Viewer"; else -> r
}

// ------------------------------------------------------------------------------------------------ home

/** Team workspace home: the bank's registers, my tasks, what waits for review, the report, the audit log and the team. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceScreen(model: AppModel, go: Nav) {
    val settings by model.settings.collectAsStateWithLifecycle()
    if (settings?.token == null) {
        WsScaffold("Team workspace", go) {
            RegisterState(Icons.Outlined.Groups, "Work on circulars as a team",
                "Register free, then create your bank's workspace or ask your admin to add you.",
                onRegister = { go.needAccount("assign") }, onSignIn = { go.auth("signin") })
        }
        return
    }
    val orgs = rememberLoad { model.api.myOrgs() }
    val org = orgs.value?.firstOrNull()
    when {
        orgs.value == null && orgs.error != null -> WsScaffold("Team workspace", go) { ErrorState(orgs.error, onRetry = orgs.retry) }
        orgs.value == null -> WsScaffold("Team workspace", go) { SkeletonRows(4) }
        org == null -> WsScaffold("Team workspace", go) { CreateWorkspace(model) { orgs.retry(); model.loadAccount() } }
        else -> WorkspaceHome(model, go, org)
    }
}

@Composable
private fun CreateWorkspace(model: AppModel, onMade: () -> Unit) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    LazyColumn(Modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Stop tracking circulars in spreadsheets", style = MaterialTheme.typography.titleLarge) }
        items(TEAM_TOOLS) { t ->
            Row { Icon(Icons.Outlined.TaskAlt, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(10.dp)); Text(t) }
        }
        item {
            Text("If your bank already has a workspace, ask its admin to add your email instead.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            OutlinedTextField(name, { name = it.take(200); error = null }, Modifier.fillMaxWidth(), label = { Text("Your bank or team name") }, singleLine = true)
        }
        error?.let { e -> item { Text(e, color = MaterialTheme.colorScheme.error) } }
        item {
            Button(onClick = {
                busy = true
                scope.launch { try { model.api.createOrg(name.trim()); onMade() } catch (e: ApiError) { error = e.message }; busy = false }
            }, enabled = name.isNotBlank() && !busy, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Create workspace") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkspaceHome(model: AppModel, go: Nav, org: MyOrg) {
    val me by model.me.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snack = LocalSnack.current
    val data = rememberLoad(org.id) {
        val meIn = model.api.meInOrg(org.id)
        Triple(meIn, model.api.registers(org.id), model.api.tasks(org.id, status = null).tasks)
    }
    var newRegister by remember { mutableStateOf(false) }
    WsScaffold(org.name, go, actions = {
        if (data.value?.first?.permissions?.manage_registers == true) IconButton(onClick = { newRegister = true }) { Icon(Icons.Outlined.Add, "New register") }
    }) {
        val v = data.value
        when {
            v == null && data.error != null -> ErrorState(data.error, onRetry = data.retry)
            v == null -> SkeletonRows(5)
            else -> PullToRefreshBox(data.refreshing, onRefresh = data.retry, Modifier.fillMaxSize()) {
                val (meIn, registers, tasks) = v
                val p = meIn.permissions
                val myOpen = tasks.count { it.assigned_to_user_id == me?.id && it.status in listOf("PENDING", "IN_PROGRESS", "REJECTED") }
                val toReview = tasks.count { it.status == "SUBMITTED" && it.assigned_to_user_id != me?.id && me?.id !in it.uploader_ids }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Text("You: ${roleName(meIn.membership.role)}", style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Tile(Icons.Outlined.Checklist, "My tasks", "$myOpen open", Modifier.weight(1f)) { go.ws("tasks/${org.id}/-") }
                            if (p.review_tasks || p.sign_off_items) Tile(Icons.Outlined.FactCheck, "To review", "$toReview waiting", Modifier.weight(1f)) { go.ws("review/${org.id}/-") }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Tile(Icons.Outlined.Assessment, "Report", "Where duties stand", Modifier.weight(1f)) { go.ws("report/${org.id}/-") }
                            Tile(Icons.Outlined.Groups, "Team", "Members and departments", Modifier.weight(1f)) { go.ws("team/${org.id}/-") }
                        }
                    }
                    item { Tile(Icons.Outlined.History, "Audit log", "Every change, who and when", Modifier.fillMaxWidth()) { go.ws("audit/${org.id}/-") } }
                    item { Text("Registers", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
                    if (registers.isEmpty()) item {
                        Text("No registers yet. Open a circular, tap ⋮ and choose Add to register to turn its duties into a checklist.",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items(registers, key = { it.id }) { r -> RegisterCard(r) { go.ws("register/${org.id}/${r.id}") } }
                }
            }
        }
    }
    if (newRegister) {
        var title by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { newRegister = false },
            title = { Text("New register") },
            text = { OutlinedTextField(title, { title = it.take(255) }, singleLine = true, label = { Text("Title") }) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        try { model.api.createRegister(org.id, title.trim()); data.retry() } catch (e: ApiError) { snack.showSnackbar(e.message ?: "") }
                        newRegister = false
                    }
                }, enabled = title.isNotBlank()) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { newRegister = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Tile(icon: ImageVector, title: String, sub: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.clip(MaterialTheme.shapes.medium).clickable(onClick = onClick)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun RegisterCard(r: Register, onClick: () -> Unit) {
    val c = r.item_counts
    val st = LocalStatus.current
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = onClick)) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.FolderOpen, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Text(r.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.size(18.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "${c.total} duties · ${c.compliant} compliant · ${c.in_progress + c.not_started} open" +
                    (if (c.overdue > 0) " · ${c.overdue} overdue" else "") + (if (c.evidence_submitted > 0) " · ${c.evidence_submitted} to sign off" else ""),
                style = MaterialTheme.typography.bodySmall, color = if (c.overdue > 0) st.bad else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ------------------------------------------------------------------------------------------------ the sub-screens

/** ws/{kind}/{org}/{x}: register items, my tasks, review, report, audit log, team, one item. */
@Composable
fun WsScreen(model: AppModel, go: Nav, kind: String, org: String, x: String) {
    when (kind) {
        "register" -> RegisterItems(model, go, org, x)
        "item" -> ItemScreen(model, go, org, x)
        "tasks" -> MyTasks(model, go, org)
        "review" -> ReviewList(model, go, org)
        "report" -> ReportScreen(model, go, org)
        "audit" -> AuditScreen(model, go, org)
        "team" -> TeamScreen(model, go, org)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RegisterItems(model: AppModel, go: Nav, org: String, rid: String) {
    val data = rememberLoad(org, rid) { model.api.registers(org).firstOrNull { it.id == rid } to model.api.items(org, rid).items }
    var filter by remember { mutableStateOf<String?>(null) }
    WsScaffold(data.value?.first?.title ?: "Register", go) {
        val v = data.value
        when {
            v == null && data.error != null -> ErrorState(data.error, onRetry = data.retry)
            v == null -> SkeletonRows(6)
            else -> PullToRefreshBox(data.refreshing, onRefresh = data.retry, Modifier.fillMaxSize()) {
                val shown = v.second.filter { filter == null || it.display_status == filter }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                    item {
                        FlowRow(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(filter == null, { filter = null }, label = { Text("All ${v.second.size}") })
                            listOf("OVERDUE", "NOT_STARTED", "IN_PROGRESS", "EVIDENCE_SUBMITTED", "COMPLIANT", "EXEMPTED").forEach { s ->
                                val n = v.second.count { it.display_status == s }
                                if (n > 0) FilterChip(filter == s, { filter = if (filter == s) null else s }, label = { Text("${statusLook(s).first} $n") })
                            }
                        }
                    }
                    if (shown.isEmpty()) item { EmptyState(Icons.Outlined.Checklist, "No duties here", null) }
                    items(shown, key = { it.id }) { i -> ItemRow(i) { go.ws("item/$org/${i.id}") } }
                }
            }
        }
    }
}

@Composable
private fun ItemRow(i: Item, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(i.obligation_title ?: i.requirement_description ?: "Duty", style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusPill(i.display_status.ifBlank { i.status })
            Text(
                listOfNotNull(
                    i.source.reference_number,
                    i.effective_deadline?.let { "due " + fullDate(it) } ?: i.deadline_description,
                    i.assigned_lead?.let { it.full_name ?: it.email },
                ).joinToString(" · "),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
}

/** One duty: what it asks, where it comes from, its status and the moves allowed, notes, tasks and evidence. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemScreen(model: AppModel, go: Nav, org: String, iid: String) {
    val me by model.me.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snack = LocalSnack.current
    val context = LocalContext.current
    val data = rememberLoad(org, iid) { model.api.item(org, iid) to model.api.meInOrg(org) }
    var ask by remember { mutableStateOf<String?>(null) } // a move that needs words: EXEMPTED, REJECT, task review ids
    var addTask by remember { mutableStateOf(false) }
    var uploadFor by remember { mutableStateOf<String?>(null) }

    fun run(block: suspend () -> Unit) = scope.launch {
        try { block(); data.retry() } catch (e: ApiError) { snack.currentSnackbarData?.dismiss(); snack.showSnackbar(e.message ?: "Couldn't save") }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val task = uploadFor ?: return@rememberLauncherForActivityResult
        uploadFor = null
        if (uri == null) return@rememberLauncherForActivityResult
        run {
            val cr = context.contentResolver
            val name = cr.query(uri, null, null, null, null)?.use { c ->
                val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME); if (c.moveToFirst() && i >= 0) c.getString(i) else null
            } ?: "evidence"
            val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
            if (bytes.size > 25 * 1024 * 1024) throw ApiError(413, "The file is over 25 MB.")
            model.api.uploadEvidence(org, task, name, cr.getType(uri) ?: "application/octet-stream", bytes, null)
            snack.showSnackbar("Evidence uploaded")
        }
    }

    WsScaffold("Duty", go) {
        val v = data.value
        when {
            v == null && data.error != null -> ErrorState(data.error, onRetry = data.retry)
            v == null -> SkeletonRows(5)
            else -> {
                val (detail, meIn) = v
                val i = detail.item
                val p = meIn.permissions
                val role = meIn.membership.role
                val isLead = i.assigned_lead?.id == me?.id
                val editor = p.edit_any_item || role == "DEPARTMENT_LEAD" || (role == "ANALYST" && isLead)
                PullToRefreshBox(data.refreshing, onRefresh = data.retry, Modifier.fillMaxSize()) {
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            StatusPill(i.display_status.ifBlank { i.status })
                            Spacer(Modifier.height(6.dp))
                            Text(i.obligation_title ?: "Duty", style = MaterialTheme.typography.titleLarge)
                            i.requirement_description?.let { Spacer(Modifier.height(6.dp)); Text(it, style = MaterialTheme.typography.bodyMedium) }
                            Spacer(Modifier.height(6.dp))
                            Text(listOfNotNull(
                                i.effective_deadline?.let { "Due " + fullDate(it) } ?: i.deadline_description,
                                i.assigned_lead?.let { "Lead: " + (it.full_name ?: it.email) },
                            ).joinToString("  ·  "), style = MaterialTheme.typography.labelLarge, color = if (i.is_overdue) LocalStatus.current.bad else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        i.source.document_id?.let { docId ->
                            item {
                                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable { go.circular(docId) }) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text("From " + (i.source.reference_number ?: i.source.title ?: "the circular") + (i.source.page_number?.let { ", page $it" } ?: ""),
                                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        i.source.quote?.let { Text("“${it.trim()}”", style = MaterialTheme.typography.bodySmall, maxLines = 5, overflow = TextOverflow.Ellipsis) }
                                    }
                                }
                            }
                        }
                        // The moves the server allows (it checks again and explains any refusal).
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                when (i.status) {
                                    "NOT_STARTED" -> if (editor) FilledTonalButton(onClick = { run { model.api.moveItem(org, i.id, "IN_PROGRESS", null, i.lock_version) } }) { Text("Start work") }
                                    "IN_PROGRESS" -> if (editor) FilledTonalButton(onClick = { run { model.api.moveItem(org, i.id, "EVIDENCE_SUBMITTED", null, i.lock_version) } }) { Text("Send for sign-off") }
                                    "EVIDENCE_SUBMITTED" -> if (p.sign_off_items && i.submitted_for_signoff_by?.id != me?.id) {
                                        Button(onClick = { run { model.api.signOff(org, i.id, true, "") } }) { Text("Sign off") }
                                        OutlinedButton(onClick = { ask = "reject" }) { Text("Reject") }
                                    }
                                    "EXEMPTED" -> if (p.exempt_and_reopen) OutlinedButton(onClick = { run { model.api.moveItem(org, i.id, "NOT_STARTED", null, i.lock_version) } }) { Text("Reopen") }
                                }
                                if (p.exempt_and_reopen && i.status !in listOf("EXEMPTED", "COMPLIANT")) TextButton(onClick = { ask = "exempt" }) { Text("Exempt") }
                            }
                        }
                        item { NotesBox(i, editor) { notes -> run { model.api.saveNotes(org, i.id, notes, i.lock_version); snack.showSnackbar("Notes saved") } } }
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Tasks", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                if (editor) TextButton(onClick = { addTask = true }) { Icon(Icons.Outlined.Add, null); Text("Add task") }
                            }
                        }
                        if (detail.tasks.isEmpty()) item { Text("No tasks yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        items(detail.tasks.filter { it.status != "CANCELLED" }, key = { it.id }) { t ->
                            val mine = t.assigned_to_user_id == me?.id
                            val canReview = (p.review_tasks || (role == "DEPARTMENT_LEAD")) && !mine && me?.id !in t.uploader_ids
                            TaskCard(t, detail,
                                onStart = if ((mine || editor) && t.status in listOf("PENDING", "REJECTED")) ({ run { model.api.setTaskStatus(org, t.id, "IN_PROGRESS", t.lock_version) } }) else null,
                                onUpload = if ((mine || editor) && t.status in listOf("PENDING", "IN_PROGRESS", "REJECTED") && role !in listOf("AUDITOR", "VIEWER"))
                                    ({ uploadFor = t.id; picker.launch(arrayOf("application/pdf", "image/*", "text/*",
                                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) }) else null,
                                onApprove = if (canReview && t.status == "SUBMITTED") ({ run { model.api.reviewTask(org, t.id, "APPROVED", "") } }) else null,
                                onChanges = if (canReview && t.status == "SUBMITTED") ({ ask = "changes:" + t.id }) else null,
                            )
                        }
                    }
                }
                ask?.let { what ->
                    var words by remember(what) { mutableStateOf("") }
                    AlertDialog(
                        onDismissRequest = { ask = null },
                        title = { Text(when { what == "exempt" -> "Exempt this duty"; what == "reject" -> "Reject sign-off"; else -> "Ask for changes" }) },
                        text = { OutlinedTextField(words, { words = it.take(2000) }, label = { Text("Reason") }, minLines = 2) },
                        confirmButton = {
                            TextButton(onClick = {
                                val w = words.trim()
                                when {
                                    what == "exempt" -> run { model.api.moveItem(org, i.id, "EXEMPTED", w, i.lock_version) }
                                    what == "reject" -> run { model.api.signOff(org, i.id, false, w) }
                                    else -> run { model.api.reviewTask(org, what.removePrefix("changes:"), "CHANGES_REQUESTED", w) }
                                }
                                ask = null
                            }, enabled = words.isNotBlank()) { Text("Save") }
                        },
                        dismissButton = { TextButton(onClick = { ask = null }) { Text("Cancel") } },
                    )
                }
                if (addTask) {
                    var title by remember { mutableStateOf("") }
                    var due by remember { mutableStateOf<String?>(null) }
                    var picking by remember { mutableStateOf(false) }
                    AlertDialog(
                        onDismissRequest = { addTask = false },
                        title = { Text("Add task") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(title, { title = it.take(255) }, label = { Text("What needs doing") })
                                OutlinedButton(onClick = { picking = true }) { Text(due?.let { "Due " + fullDate(it) } ?: "Pick a due date") }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { run { model.api.createTask(org, i.id, title.trim(), due!!, me?.id) }; addTask = false },
                                enabled = title.isNotBlank() && due != null) { Text("Add") }
                        },
                        dismissButton = { TextButton(onClick = { addTask = false }) { Text("Cancel") } },
                    )
                    if (picking) {
                        val state = rememberDatePickerState()
                        DatePickerDialog(
                            onDismissRequest = { picking = false },
                            confirmButton = {
                                TextButton(onClick = {
                                    state.selectedDateMillis?.let { due = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString() }
                                    picking = false
                                }) { Text("OK") }
                            },
                        ) { DatePicker(state) }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesBox(i: Item, editable: Boolean, onSave: (String) -> Unit) {
    var notes by remember(i.id, i.notes) { mutableStateOf(i.notes.orEmpty()) }
    Column {
        Text("Notes", style = MaterialTheme.typography.titleMedium)
        if (editable) {
            OutlinedTextField(notes, { notes = it.take(5000) }, Modifier.fillMaxWidth(), minLines = 2, maxLines = 6)
            if (notes != i.notes.orEmpty()) TextButton(onClick = { onSave(notes) }) { Text("Save notes") }
        } else Text(i.notes?.ifBlank { null } ?: "No notes.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TaskCard(
    t: WTask, d: ItemDetail,
    onStart: (() -> Unit)?, onUpload: (() -> Unit)?, onApprove: (() -> Unit)?, onChanges: (() -> Unit)?,
) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                StatusPill(if (t.is_overdue && t.status !in listOf("APPROVED", "CANCELLED")) "OVERDUE" else t.status)
            }
            Text(listOfNotNull(t.assigned_to?.let { it.full_name ?: it.email }, t.due_date?.let { "due " + fullDate(it) },
                "${t.evidence_count} file" + if (t.evidence_count == 1) "" else "s").joinToString(" · "),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            d.evidence.filter { it.task_id == t.id && it.withdrawn_at == null }.forEach { e ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Icon(Icons.Outlined.AttachFile, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(e.original_filename + (e.submitted_by?.let { " · " + (it.full_name ?: it.email) } ?: ""), style = MaterialTheme.typography.bodySmall,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (onStart != null || onUpload != null || onApprove != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                onStart?.let { TextButton(onClick = it) { Text("Start") } }
                onUpload?.let { TextButton(onClick = it) { Icon(Icons.Outlined.AttachFile, null, Modifier.size(18.dp)); Text("Upload evidence") } }
                onApprove?.let { TextButton(onClick = it) { Text("Approve") } }
                onChanges?.let { TextButton(onClick = it) { Text("Ask for changes") } }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyTasks(model: AppModel, go: Nav, org: String) {
    val data = rememberLoad(org) { model.api.tasks(org, assignee = "me").tasks }
    WsScaffold("My tasks", go) {
        val v = data.value
        when {
            v == null && data.error != null -> ErrorState(data.error, onRetry = data.retry)
            v == null -> SkeletonRows(5)
            v.isEmpty() -> EmptyState(Icons.Outlined.Checklist, "No tasks for you", "Tasks your team gives you show here.")
            else -> PullToRefreshBox(data.refreshing, onRefresh = data.retry, Modifier.fillMaxSize()) {
                val open = v.filter { it.status in listOf("PENDING", "IN_PROGRESS", "REJECTED") }.sortedBy { it.due_date }
                val rest = v.filter { it !in open && it.status != "CANCELLED" }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                    taskSection("To do", open, go, org)
                    taskSection("Submitted or done", rest, go, org)
                }
            }
        }
    }
}

private fun LazyListScope.taskSection(title: String, list: List<WTask>, go: Nav, org: String) {
    if (list.isEmpty()) return
    item { Text(title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp)) }
    items(list, key = { it.id }) { t ->
        Column(Modifier.fillMaxWidth().clickable { go.ws("item/$org/${t.compliance_item_id}") }.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(t.title, style = MaterialTheme.typography.titleSmall)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(if (t.is_overdue && t.status !in listOf("APPROVED")) "OVERDUE" else t.status)
                t.due_date?.let { Text("due " + fullDate(it), style = MaterialTheme.typography.labelMedium) }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    }
}

/** What waits for this reader: tasks with evidence to review and duties to sign off (never their own work). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviewList(model: AppModel, go: Nav, org: String) {
    val me by model.me.collectAsStateWithLifecycle()
    val data = rememberLoad(org) {
        Triple(model.api.tasks(org, status = "SUBMITTED").tasks, model.api.items(org).items.filter { it.status == "EVIDENCE_SUBMITTED" }, model.api.meInOrg(org))
    }
    WsScaffold("To review", go) {
        val v = data.value
        when {
            v == null && data.error != null -> ErrorState(data.error, onRetry = data.retry)
            v == null -> SkeletonRows(5)
            else -> {
                val tasks = v.first.filter { it.assigned_to_user_id != me?.id && me?.id !in it.uploader_ids }
                val items = if (v.third.permissions.sign_off_items) v.second.filter { it.submitted_for_signoff_by?.id != me?.id } else emptyList()
                if (tasks.isEmpty() && items.isEmpty()) EmptyState(Icons.Outlined.FactCheck, "Nothing to review", "Evidence your team submits shows here.")
                else PullToRefreshBox(data.refreshing, onRefresh = data.retry, Modifier.fillMaxSize()) {
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                        taskSection("Evidence to review", tasks, go, org)
                        if (items.isNotEmpty()) item { Text("Duties to sign off", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 16.dp, top = 14.dp)) }
                        items(items, key = { it.id }) { i -> ItemRow(i) { go.ws("item/$org/${i.id}") } }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportScreen(model: AppModel, go: Nav, org: String) {
    val data = rememberLoad(org) { model.api.report(org) }
    WsScaffold("Report", go) {
        val r: Report? = data.value
        when {
            r == null && data.error != null -> ErrorState(data.error, onRetry = data.retry)
            r == null -> SkeletonRows(5)
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item { Text("As of ${fullDate(r.as_of)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                item {
                    val t = r.totals
                    val st = LocalStatus.current
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Stat("Duties", t.total, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            Stat("Compliant", t.compliant, st.ok, Modifier.weight(1f))
                            Stat("Overdue", t.overdue, st.bad, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Stat("Open", t.open, MaterialTheme.colorScheme.outline, Modifier.weight(1f))
                            Stat("To sign off", t.evidence_submitted, st.warn, Modifier.weight(1f))
                            Stat("Exempted", t.exempted, MaterialTheme.colorScheme.outline, Modifier.weight(1f))
                        }
                    }
                }
                if (r.by_department.isNotEmpty()) {
                    item { Text("By department", style = MaterialTheme.typography.titleMedium) }
                    items(r.by_department) { d ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(d.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text("${d.compliant}/${d.total} compliant" + if (d.overdue > 0) " · ${d.overdue} overdue" else "",
                                style = MaterialTheme.typography.labelMedium, color = if (d.overdue > 0) LocalStatus.current.bad else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (r.overdue_items.isNotEmpty()) {
                    item { Text("Overdue", style = MaterialTheme.typography.titleMedium) }
                    items(r.overdue_items, key = { "o" + it.id }) { i -> ItemRow(i) { go.ws("item/$org/${i.id}") } }
                }
                if (r.upcoming_items.isNotEmpty()) {
                    item { Text("Coming up", style = MaterialTheme.typography.titleMedium) }
                    items(r.upcoming_items, key = { "u" + it.id }) { i -> ItemRow(i) { go.ws("item/$org/${i.id}") } }
                }
            }
        }
    }
}

@Composable
private fun Stat(label: String, n: Int, color: Color, modifier: Modifier) {
    Surface(shape = MaterialTheme.shapes.medium, color = color.copy(alpha = 0.08f), modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text("$n", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = color)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun AuditScreen(model: AppModel, go: Nav, org: String) {
    val scope = rememberCoroutineScope()
    val events = remember { mutableStateOf<List<AuditEvent>?>(null) }
    var next by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(tick) {
        try { val p = model.api.audit(org); events.value = p.events; next = p.next_before } catch (e: ApiError) { error = e.message }
    }
    WsScaffold("Audit log", go) {
        val v = events.value
        when {
            v == null && error != null -> ErrorState(error!!, onRetry = { tick++ })
            v == null -> SkeletonRows(6)
            v.isEmpty() -> EmptyState(Icons.Outlined.History, "No changes yet", null)
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(v, key = { it.id }) { e ->
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text(e.action.lowercase().replace('_', ' ').replace('.', ' ').replaceFirstChar { it.uppercase() } +
                            " · " + e.entity_type.lowercase().replace('_', ' '), style = MaterialTheme.typography.bodyMedium)
                        Text(listOfNotNull(e.actor?.let { it.full_name ?: it.email }, niceDate(e.created_at)).joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
                if (next != null) item {
                    TextButton(onClick = {
                        scope.launch { runCatching { model.api.audit(org, next) }.onSuccess { p -> events.value = v + p.events; next = p.next_before } }
                    }, modifier = Modifier.padding(16.dp)) { Text("Load older") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TeamScreen(model: AppModel, go: Nav, org: String) {
    val scope = rememberCoroutineScope()
    val snack = LocalSnack.current
    val data = rememberLoad(org) { Triple(model.api.members(org), model.api.orgDepts(org), model.api.meInOrg(org)) }
    var adding by remember { mutableStateOf(false) }
    WsScaffold("Team", go, actions = {
        if (data.value?.third?.permissions?.manage_members == true) IconButton(onClick = { adding = true }) { Icon(Icons.Outlined.Add, "Add a colleague") }
    }) {
        val v = data.value
        when {
            v == null && data.error != null -> ErrorState(data.error, onRetry = data.retry)
            v == null -> SkeletonRows(5)
            else -> PullToRefreshBox(data.refreshing, onRefresh = data.retry, Modifier.fillMaxSize()) {
                val (members, depts, _) = v
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                    item { Text("Members", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp)) }
                    items(members, key = { it.id }) { m: Member ->
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text(m.user.full_name ?: m.user.email, style = MaterialTheme.typography.titleSmall)
                            Text(listOfNotNull(roleName(m.role), depts.firstOrNull { it.id == m.department_id }?.name, m.user.email,
                                m.status.takeIf { it != "ACTIVE" }?.lowercase()).joinToString(" · "),
                                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (depts.isNotEmpty()) {
                        item { Text("Departments", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp)) }
                        items(depts, key = { it.id }) { d: OrgDept ->
                            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                                Text(d.name, style = MaterialTheme.typography.titleSmall)
                                Text(listOfNotNull(d.head?.let { "Head: " + (it.full_name ?: it.email) }, "${d.member_count} people", "${d.open_item_count} open duties").joinToString(" · "),
                                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
    if (adding) {
        var email by remember { mutableStateOf("") }
        var role by remember { mutableStateOf("ANALYST") }
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text("Add a colleague") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(email, { email = it.trim() }, label = { Text("Their email") }, singleLine = true)
                    Text("They need an Amar Circular account first.", style = MaterialTheme.typography.bodySmall)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ANALYST", "COMPLIANCE_OFFICER", "REVIEWER", "VIEWER").forEach { r ->
                            FilterChip(role == r, { role = r }, label = { Text(roleName(r)) })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        try { model.api.addMember(org, email, role); snack.showSnackbar("Added"); data.retry(); adding = false }
                        catch (e: ApiError) {
                            snack.showSnackbar(if (e.status == 404) "No account uses that email yet. Invite them from Profile → Invite colleagues." else e.message ?: "")
                        }
                    }
                }, enabled = email.contains('@')) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { adding = false }) { Text("Cancel") } },
        )
    }
}

/** Add to register: turns a circular's duties into checklist items in one of the bank's registers (or a new one). */
@Composable
fun RegisterSheet(model: AppModel, docId: String, onDone: (String) -> Unit, onWorkspace: () -> Unit) {
    val scope = rememberCoroutineScope()
    val data = rememberLoad(docId) {
        val org = model.api.myOrgs().firstOrNull()
        org to (org?.let { model.api.registers(it.id) } ?: emptyList())
    }
    var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Add to register", style = MaterialTheme.typography.titleMedium)
        Text("Every duty in this circular becomes a checklist item your team can work on.", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        val v = data.value
        when {
            v == null && data.error != null -> Text(data.error, color = MaterialTheme.colorScheme.error)
            v == null -> CircularProgressIndicator(Modifier.size(24.dp))
            v.first == null -> Button(onClick = onWorkspace) { Text("Create your team workspace first") }
            else -> {
                val org = v.first!!
                fun add(block: suspend () -> String) {
                    busy = true
                    scope.launch {
                        try {
                            val raw = block()
                            val n = Regex("\"items\"\\s*:\\s*\\[").find(raw)?.let { raw.substring(it.range.last).count { c -> c == '{' } }
                            onDone(if (n != null) "Added to the register" else "Added")
                        } catch (e: ApiError) { onDone(e.message ?: "Couldn't add") }
                        busy = false
                    }
                }
                v.second.filter { it.is_active }.forEach { r ->
                    OutlinedButton(onClick = { add { model.api.addToRegister(org.id, r.id, docId) } }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Text(r.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Button(onClick = { add { model.api.registerFromDoc(org.id, docId) } }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text("New register from this circular")
                }
            }
        }
    }
}
