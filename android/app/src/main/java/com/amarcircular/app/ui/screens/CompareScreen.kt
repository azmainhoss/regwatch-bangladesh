package com.amarcircular.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.amarcircular.app.data.ApiError
import com.amarcircular.app.data.CompareOp
import com.amarcircular.app.data.CompareResult
import com.amarcircular.app.data.SearchHit
import com.amarcircular.app.ui.AppModel
import com.amarcircular.app.ui.LocalStatus
import com.amarcircular.app.ui.Nav
import com.amarcircular.app.ui.components.EmptyState
import com.amarcircular.app.ui.components.ErrorState
import com.amarcircular.app.ui.niceDate
import com.amarcircular.app.ui.shortTitle
import kotlinx.coroutines.delay

private data class Pick(val label: String, val sub: String, val left: String, val right: String)

/**
 * What this circular can be compared with (the website's Compare buttons): the circulars it replaces or amends,
 * its own earlier version, or any circular found by search. The older one always goes on the left.
 */
@Composable
fun CompareSheet(model: AppModel, l: Loaded, onPick: (String, String) -> Unit) {
    val mine = versionId(l)
    var picks by remember { mutableStateOf<List<Pick>?>(null) }
    var q by rememberSaveable { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<SearchHit>>(emptyList()) }
    LaunchedEffect(l.doc.id) {
        val out = mutableListOf<Pick>()
        val vs = l.doc.versions
        if (vs.size >= 2) out += Pick("Its earlier version", "Version ${vs.size - 1} against the newest", vs[vs.size - 2].id, vs.last().id)
        runCatching { model.api.linkStatus(l.doc.id) }.getOrNull()?.outgoing.orEmpty()
            .filter { it.relationship_type in listOf("REPLACES", "SUPERSEDES", "AMENDS", "REPEALS") && it.target?.current_version_id != null }
            .sortedBy { listOf("REPLACES", "SUPERSEDES", "AMENDS", "REPEALS").indexOf(it.relationship_type) }
            .distinctBy { it.target!!.id }.take(3)
            .forEach { link ->
                val t = link.target!!
                val verb = when (link.relationship_type) { "AMENDS" -> "It amends"; "REPEALS" -> "It repeals"; else -> "It replaces" }
                if (mine != null) out += Pick("$verb ${t.reference_number ?: shortTitle(t.title, null)}", shortTitle(t.title, t.reference_number), t.current_version_id!!, mine)
            }
        picks = out
    }
    LaunchedEffect(q) {
        if (q.trim().length < 2) { hits = emptyList(); return@LaunchedEffect }
        delay(350)
        hits = runCatching { model.api.search(q.trim()).results.filter { it.document_id != l.doc.id && it.current_version_id != null } }.getOrDefault(emptyList())
    }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Compare with…", style = MaterialTheme.typography.titleMedium)
        Text("See word by word what was added, removed or changed.", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        when {
            picks == null -> CircularProgressIndicator(Modifier.size(24.dp))
            else -> picks!!.forEach { p -> PickRow(Icons.Outlined.History, p.label, p.sub) { onPick(p.left, p.right) } }
        }
        OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), singleLine = true, leadingIcon = { Icon(Icons.Outlined.Search, null) },
            label = { Text("Another circular (number or words)") })
        hits.take(8).forEach { h ->
            PickRow(Icons.AutoMirrored.Outlined.CompareArrows, h.reference_number ?: shortTitle(h.title, null),
                niceDate(h.publication_date) + " · " + shortTitle(h.title, h.reference_number)) {
                val older = h.publication_date < l.doc.publication_date
                if (mine != null) { if (older) onPick(h.current_version_id!!, mine) else onPick(mine, h.current_version_id!!) }
            }
        }
    }
}

@Composable
private fun PickRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String, onClick: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = onClick)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Two versions side by side as one reading: changed passages only by default, removed words struck, added ones marked. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompareScreen(model: AppModel, go: Nav, left: String, right: String) {
    var r by remember { mutableStateOf<CompareResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    var onlyChanges by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(retry) { error = null; try { r = model.api.compare(left, right) } catch (e: ApiError) { error = e.message } }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Compare") },
            navigationIcon = { IconButton(onClick = { go.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        val c = r
        when {
            c == null && error != null -> ErrorState(error!!, onRetry = { retry++ })
            c == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            else -> {
                val st = LocalStatus.current
                val ops = if (onlyChanges) c.ops.filter { it.op != "equal" } else c.ops
                LazyColumn(Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Side("Older", c.left.reference_number ?: shortTitle(c.left.title, null), st.bad) { go.circular(c.left.document_id) }
                        Spacer(Modifier.height(6.dp))
                        Side("Newer", c.right.reference_number ?: shortTitle(c.right.title, null), st.ok) { go.circular(c.right.document_id) }
                        Spacer(Modifier.height(10.dp))
                        Text("${c.stats.replace} changed · ${c.stats.insert} added · ${c.stats.delete} removed passages" +
                            if (c.truncated) " (first 300 pages)" else "", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                            FilterChip(onlyChanges, { onlyChanges = true }, label = { Text("Changes only") })
                            FilterChip(!onlyChanges, { onlyChanges = false }, label = { Text("Whole text") })
                        }
                    }
                    if (ops.isEmpty()) item { EmptyState(null, "No differences", "The two texts read the same.") }
                    items(ops) { op -> OpView(op) }
                }
            }
        }
    }
}

@Composable
private fun Side(label: String, title: String, color: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(MaterialTheme.shapes.extraSmall).background(color))
        Spacer(Modifier.width(8.dp))
        Text("$label: ", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun OpView(op: CompareOp) {
    val st = LocalStatus.current
    val page = listOfNotNull(op.left_page?.let { "old p. $it" }, op.right_page?.let { "new p. $it" }).joinToString(" · ")
    val tint = when (op.op) { "insert" -> st.ok; "delete" -> st.bad; "replace" -> st.warn; else -> MaterialTheme.colorScheme.outline }
    Surface(shape = MaterialTheme.shapes.medium, color = if (op.op == "equal") MaterialTheme.colorScheme.background else tint.copy(alpha = 0.06f)) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            if (op.op != "equal") Text(
                when (op.op) { "insert" -> "Added"; "delete" -> "Removed"; else -> "Changed" } + if (page.isNotEmpty()) "  ·  $page" else "",
                style = MaterialTheme.typography.labelMedium, color = tint,
            )
            val text = buildAnnotatedString {
                if (op.words.isNotEmpty()) op.words.forEach { w ->
                    when (w.op) {
                        "insert" -> withStyle(SpanStyle(background = st.ok.copy(alpha = 0.18f), color = MaterialTheme.colorScheme.onSurface)) { append(w.text) }
                        "delete" -> withStyle(SpanStyle(background = st.bad.copy(alpha = 0.14f), textDecoration = TextDecoration.LineThrough)) { append(w.text) }
                        else -> append(w.text)
                    }
                } else when (op.op) {
                    "insert" -> withStyle(SpanStyle(background = st.ok.copy(alpha = 0.18f))) { append(op.right_text.orEmpty()) }
                    "delete" -> withStyle(SpanStyle(background = st.bad.copy(alpha = 0.14f), textDecoration = TextDecoration.LineThrough)) { append(op.left_text.orEmpty()) }
                    else -> append(op.right_text ?: op.left_text.orEmpty())
                }
            }
            Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        }
    }
    if (op.op == "equal") HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
}
