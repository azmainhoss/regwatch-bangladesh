package com.amarcircular.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AssignmentInd
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amarcircular.app.data.ApiError
import com.amarcircular.app.data.Assignment
import com.amarcircular.app.data.Doc
import com.amarcircular.app.ui.AppModel
import com.amarcircular.app.ui.BrowseItem
import com.amarcircular.app.ui.LocalSnack
import com.amarcircular.app.ui.LocalStatus
import com.amarcircular.app.ui.Nav
import com.amarcircular.app.ui.components.DocRow
import com.amarcircular.app.ui.components.EmptyState
import com.amarcircular.app.ui.components.ErrorState
import com.amarcircular.app.ui.components.RegisterState
import com.amarcircular.app.ui.components.SkeletonRows
import com.amarcircular.app.ui.dueLabel
import com.amarcircular.app.ui.niceDate
import com.amarcircular.app.ui.rowRef
import com.amarcircular.app.ui.shortTitle
import kotlinx.coroutines.launch

private const val ASSIGNED = "assigned"

/** Lists: Read later, Favourites, the reader's own lists (shared with the website) and what was assigned. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedScreen(model: AppModel, go: Nav) {
    val settings by model.settings.collectAsStateWithLifecycle()
    val version by model.savedVersion.collectAsStateWithLifecycle()
    val lists by model.lists.collectAsStateWithLifecycle()
    val signedIn = settings?.token != null
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    var docs by remember { mutableStateOf<List<Doc>?>(null) }
    var assigned by remember { mutableStateOf<List<Assignment>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<String?>(null) } // "new" or a list id to rename / delete
    val scope = rememberCoroutineScope()
    val snack = LocalSnack.current
    val current = lists.firstOrNull { it.id == picked } ?: if (picked == ASSIGNED) null else lists.firstOrNull { it.kind == "READ_LATER" }

    LaunchedEffect(signedIn) { if (signedIn && lists.isEmpty()) model.loadAccount() }
    LaunchedEffect(signedIn, version, reload, picked, current?.id) {
        if (!signedIn) return@LaunchedEffect
        error = null
        try {
            if (picked == ASSIGNED) assigned = model.api.assignments("all")
            else if (current != null) {
                docs = null
                docs = model.api.feed(listId = current.id, limit = 100).items
            }
        } catch (e: ApiError) { error = e.message }
        refreshing = false
    }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 20.dp, end = 8.dp, top = 12.dp)) {
            Text("Lists", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
            if (signedIn && current?.kind == "CUSTOM") IconButton(onClick = { dialog = current.id }) { Icon(Icons.Outlined.Edit, "Rename or delete list") }
            if (signedIn) IconButton(onClick = { dialog = "new" }) { Icon(Icons.Outlined.Add, "New list") }
        }
        if (!signedIn) {
            RegisterState(Icons.Outlined.Lock, "Keep circulars for later",
                "Register free to save circulars, make your own lists and find them on any device. It takes 20 seconds.",
                onRegister = { go.needAccount("read_later") }, onSignIn = { go.auth("signin") })
            return@Column
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(lists, key = { it.id }) { li ->
                FilterChip(current?.id == li.id && picked != ASSIGNED, { picked = li.id },
                    label = { Text(listName(li.kind, li.name) + "  ${li.document_ids.size}", maxLines = 1) })
            }
            item(key = ASSIGNED) {
                FilterChip(picked == ASSIGNED, { picked = ASSIGNED }, label = { Text("Assigned") },
                    leadingIcon = { Icon(Icons.Outlined.AssignmentInd, null, Modifier.size(18.dp)) })
            }
        }
        PullToRefreshBox(refreshing, onRefresh = { refreshing = true; reload++; model.loadAccount() }, Modifier.fillMaxSize()) {
            if (picked == ASSIGNED) AssignedList(model, go, assigned, error, onRetry = { reload++ }) { a, done ->
                scope.launch {
                    try {
                        val n = model.api.setAssignment(a.id, if (done) "DONE" else "OPEN")
                        assigned = assigned?.map { if (it.id == n.id) n else it }
                    } catch (e: ApiError) { snack.showSnackbar(e.message ?: "Couldn't save") }
                }
            } else {
                // Read once: the list's rows are laid out later, after a list switch may have cleared `docs`.
                val shown = docs
                when {
                    shown == null && error != null -> ErrorState(error!!, onRetry = { reload++ })
                    shown == null -> SkeletonRows(5)
                    else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                        if (shown.isEmpty()) item {
                            EmptyState(Icons.Outlined.BookmarkAdd, "Nothing here yet",
                                if (current?.kind == "READ_LATER") "Tap the bookmark on any circular to keep it here."
                                else "Open a circular, tap ⋮ and choose Add to list.")
                        }
                        items(shown, key = { it.id }) { d ->
                            DocRow(d) {
                                model.setBrowse(shown.map { BrowseItem(it.id, rowRef(it.reference_number, it.department_code, it.issuer_code, it.document_type)) })
                                go.circular(d.id)
                            }
                        }
                    }
                }
            }
        }
    }

    dialog?.let { which ->
        val editing = lists.firstOrNull { it.id == which }
        var name by remember(which) { mutableStateOf(editing?.name ?: "") }
        var confirmDelete by remember(which) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(if (editing == null) "New list" else if (confirmDelete) "Delete “${editing.name}”?" else "Rename list") },
            text = {
                if (confirmDelete) Text("The circulars stay in the library; only this list goes.")
                else OutlinedTextField(name, { name = it.take(120) }, singleLine = true, label = { Text("Name") })
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        val err = when {
                            editing == null -> model.createList(name)
                            confirmDelete -> model.deleteList(editing.id).also { if (it == null) picked = null }
                            else -> model.renameList(editing.id, name)
                        }
                        if (err != null) snack.showSnackbar(err)
                        else if (editing == null) model.lists.value.lastOrNull { it.kind == "CUSTOM" }?.let { picked = it.id }
                        dialog = null
                    }
                }, enabled = confirmDelete || name.isNotBlank()) { Text(if (confirmDelete) "Delete" else "Save") }
            },
            dismissButton = {
                Row {
                    if (editing != null && !confirmDelete) TextButton(onClick = { confirmDelete = true }) { Text("Delete list", color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = { dialog = null }) { Text("Cancel") }
                }
            },
        )
    }
}

/** Circulars assigned to the reader and by the reader, open ones first; tick to mark done. */
@Composable
private fun AssignedList(
    model: AppModel, go: Nav, items: List<Assignment>?, error: String?, onRetry: () -> Unit, onToggle: (Assignment, Boolean) -> Unit,
) {
    val me by model.me.collectAsStateWithLifecycle()
    when {
        items == null && error != null -> ErrorState(error, onRetry = onRetry)
        items == null -> SkeletonRows(4)
        items.isEmpty() -> EmptyState(Icons.Outlined.AssignmentInd, "Nothing assigned",
            "Open a circular, tap ⋮ and choose Assign to team to send it to a colleague.")
        else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            val mine = items.filter { it.assignee_user_id == me?.id }.sortedBy { it.status }
            val byMe = items.filter { it.assignee_user_id != me?.id }.sortedBy { it.status }
            listOf("For you" to mine, "By you" to byMe).forEach { (title, list) ->
                if (list.isNotEmpty()) {
                    item { Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp)) }
                    items(list, key = { it.id }) { a -> AssignmentRow(a, mine = a.assignee_user_id == me?.id, go, onToggle) }
                }
            }
        }
    }
}

@Composable
private fun AssignmentRow(a: Assignment, mine: Boolean, go: Nav, onToggle: (Assignment, Boolean) -> Unit) {
    val done = a.status == "DONE"
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.Top) {
        IconButton(onClick = { onToggle(a, !done) }) {
            Icon(if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, if (done) "Mark open" else "Mark done",
                tint = if (done) LocalStatus.current.ok else MaterialTheme.colorScheme.outline)
        }
        Column(Modifier.weight(1f).padding(top = 8.dp)) {
            TextButton(onClick = { go.circular(a.document_id) }, contentPadding = PaddingValues(0.dp)) {
                Text(listOfNotNull(a.reference_number, shortTitle(a.title, a.reference_number)).joinToString(": "),
                    style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
            }
            Text(
                (if (mine) "From ${a.assigned_by_name}" else "To ${a.assignee_name}") + "  ·  " + niceDate(a.created_at) +
                    (dueLabel(a.due_date)?.let { "  ·  $it" } ?: ""),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            a.note?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(4.dp))
                Text("“$it”", style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    HorizontalDivider(Modifier.padding(start = 64.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
}
