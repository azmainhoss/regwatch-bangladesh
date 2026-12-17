package com.amarcircular.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amarcircular.app.BuildConfig
import com.amarcircular.app.data.ApiError
import com.amarcircular.app.data.TeamMember
import com.amarcircular.app.ui.AppModel
import com.amarcircular.app.ui.fullDate
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneOffset

private val EMAIL = Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""")

/** Teammates in the reader's workspaces, without the reader, one row per person. Empty with no workspace. */
@Composable
private fun rememberTeam(model: AppModel): Pair<List<TeamMember>?, String?> {
    val me by model.me.collectAsStateWithLifecycle()
    var team by remember { mutableStateOf<List<TeamMember>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(me?.id) {
        try { team = model.api.team().filter { it.user_id != me?.id }.distinctBy { it.user_id } } catch (e: ApiError) { error = e.message; team = emptyList() }
    }
    return team to error
}

@Composable
private fun SheetTitle(title: String, sub: String? = null) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * Email a circular (the website's Email): addresses typed in and teammates picked, a note, the PDF attached.
 * When the server cannot send mail, the phone's mail app opens with the same summary and link.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmailSheet(model: AppModel, l: Loaded, onDone: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val (team, _) = rememberTeam(model)
    var to by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var pdf by remember { mutableStateOf(true) }
    val picked = remember { mutableStateListOf<String>() }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val typed = to.split(',', ';', ' ', '\n').map { it.trim() }.filter { it.isNotEmpty() }
    val bad = typed.filterNot { EMAIL.matches(it) }
    val all = (typed + picked).map { it.lowercase() }.distinct()
    val ref = l.doc.reference_number
    val web = l.circular?.path?.takeIf { it.isNotBlank() }?.let { BuildConfig.WEB_BASE + it }

    fun mailApp() {
        val body = buildString {
            if (note.isNotBlank()) append(note.trim()).append("\n\n")
            append(listOfNotNull(ref, com.amarcircular.app.ui.shortTitle(l.doc.title, ref)).joinToString(": ")).append("\n")
            l.circular?.summary?.take(4)?.forEach { append("• ").append(it.text).append("\n") }
            web?.let { append("\n").append(it) }
        }
        val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + all.joinToString(",")))
            .putExtra(Intent.EXTRA_SUBJECT, ref ?: com.amarcircular.app.ui.shortTitle(l.doc.title, null))
            .putExtra(Intent.EXTRA_TEXT, body)
        context.startActivity(Intent.createChooser(i, "Email with"))
    }

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SheetTitle("Email this circular", "They get the summary, the key points and a link" + if (pdf) ", with the PDF attached." else ".")
        OutlinedTextField(to, { to = it; error = null }, Modifier.fillMaxWidth(), label = { Text("To (email addresses)") },
            placeholder = { Text("name@bank.com, …") }, isError = bad.isNotEmpty(),
            supportingText = { if (bad.isNotEmpty()) Text("Check: ${bad.joinToString(", ")}") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
        if (!team.isNullOrEmpty()) {
            Text("Your team", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                team.forEach { m ->
                    FilterChip(m.email in picked, { if (m.email in picked) picked.remove(m.email) else picked.add(m.email) },
                        label = { Text(m.name.ifBlank { m.email }) })
                }
            }
        }
        OutlinedTextField(note, { note = it.take(2000) }, Modifier.fillMaxWidth(), label = { Text("Note (optional)") }, minLines = 2, maxLines = 5)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Attach the PDF", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Switch(pdf, { pdf = it })
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { mailApp() }, enabled = !busy, modifier = Modifier.weight(1f).height(48.dp)) { Text("My mail app") }
            Button(
                onClick = {
                    busy = true; error = null
                    scope.launch {
                        try {
                            val r = model.api.email(l.doc.id, all.take(20), note, pdf)
                            onDone(r.message.ifBlank { "Sent to ${r.sent}" })
                        } catch (e: ApiError) {
                            if (e.status == 409) { mailApp(); onDone("Opened your mail app") } else error = e.message
                        }
                        busy = false
                    }
                },
                enabled = all.isNotEmpty() && bad.isEmpty() && !busy, modifier = Modifier.weight(1f).height(48.dp),
            ) { if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Send") }
        }
    }
}

/** Assign to team: pick colleagues from your workspace, a note and a due date; they get it on their list and by email. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AssignSheet(model: AppModel, l: Loaded, onWorkspace: () -> Unit, onDone: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val (team, teamError) = rememberTeam(model)
    val picked = remember { mutableStateListOf<String>() }
    var note by remember { mutableStateOf("") }
    var due by remember { mutableStateOf<String?>(null) }
    var picking by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SheetTitle("Assign to team", "Each person sees it in their Assigned list and gets an email.")
        when {
            team == null -> CircularProgressIndicator(Modifier.size(24.dp))
            team.isEmpty() -> {
                Text(teamError ?: "Assigning works inside your bank's workspace. Create one, or ask your admin to add you, then add colleagues.",
                    style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onWorkspace) { Icon(Icons.Outlined.Groups, null); Spacer(Modifier.width(8.dp)); Text("Open team workspace") }
            }
            else -> {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    team.forEach { m ->
                        FilterChip(m.user_id in picked, { if (m.user_id in picked) picked.remove(m.user_id) else picked.add(m.user_id) },
                            label = { Text(m.name.ifBlank { m.email }) })
                    }
                }
                OutlinedTextField(note, { note = it.take(2000) }, Modifier.fillMaxWidth(), label = { Text("Note (optional)") }, minLines = 2, maxLines = 5)
                OutlinedButton(onClick = { picking = true }) {
                    Icon(Icons.Outlined.Event, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                    Text(due?.let { "Due " + fullDate(it) } ?: "Add a due date (optional)")
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(
                    onClick = {
                        busy = true; error = null
                        scope.launch {
                            try {
                                val r = model.api.assign(l.doc.id, picked.toList(), note, due)
                                onDone("Assigned to ${r.created}" + if (r.emailed > 0) " · emailed ${r.emailed}" else "")
                            } catch (e: ApiError) { error = e.message }
                            busy = false
                        }
                    },
                    enabled = picked.isNotEmpty() && !busy, modifier = Modifier.fillMaxWidth().height(48.dp),
                ) { if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Assign") }
            }
        }
    }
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
            dismissButton = { TextButton(onClick = { due = null; picking = false }) { Text("No date") } },
        ) { DatePicker(state) }
    }
}

/** Add to list: Read later, Favourites and the reader's own lists, each a tick; a new list can be made here. */
@Composable
fun ListsSheet(model: AppModel, docId: String, onMessage: (String) -> Unit) {
    val lists by model.lists.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (lists.isEmpty()) model.loadAccount() }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
    ) {
        SheetTitle("Add to list")
        Spacer(Modifier.height(8.dp))
        lists.forEach { li ->
            val inIt = docId in li.document_ids
            Row(
                Modifier.fillMaxWidth().clickable(enabled = !busy) {
                    busy = true
                    scope.launch { model.setInList(li.id, docId, !inIt)?.let(onMessage); busy = false }
                }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(inIt, null)
                Spacer(Modifier.width(8.dp))
                Text(listName(li.kind, li.name), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text("${li.document_ids.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(name, { name = it.take(120) }, Modifier.weight(1f), label = { Text("New list") }, singleLine = true)
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                busy = true
                scope.launch {
                    val err = model.createList(name)
                    if (err != null) onMessage(err) else {
                        model.lists.value.lastOrNull { it.kind == "CUSTOM" && it.name == name.trim() }?.let { model.setInList(it.id, docId, true) }
                        name = ""
                    }
                    busy = false
                }
            }, enabled = name.isNotBlank() && !busy) { Icon(Icons.Outlined.Add, "Make list") }
        }
    }
}

fun listName(kind: String, name: String) = when (kind) { "READ_LATER" -> "Read later"; "FAVOURITES" -> "Favourites"; else -> name }
