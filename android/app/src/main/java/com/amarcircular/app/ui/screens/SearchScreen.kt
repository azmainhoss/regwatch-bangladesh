package com.amarcircular.app.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.amarcircular.app.data.ApiError
import com.amarcircular.app.data.SearchHit
import com.amarcircular.app.ui.AppModel
import com.amarcircular.app.ui.BrowseItem
import com.amarcircular.app.ui.rowRef
import com.amarcircular.app.ui.components.RegulatorTag
import com.amarcircular.app.data.SearchFilters
import com.amarcircular.app.data.FeedCounts
import com.amarcircular.app.data.Choice
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import com.amarcircular.app.ui.Nav
import com.amarcircular.app.ui.components.DeptBadge
import com.amarcircular.app.ui.components.EmptyState
import com.amarcircular.app.ui.components.ErrorState
import com.amarcircular.app.ui.components.ReadyMark
import com.amarcircular.app.ui.components.SkeletonRows
import com.amarcircular.app.ui.niceDate
import com.amarcircular.app.ui.shortRef
import com.amarcircular.app.ui.shortTitle
import kotlinx.coroutines.delay

private fun looksLikeQuestion(q: String): Boolean {
    val t = q.trim().lowercase()
    return t.endsWith("?") || t.split(Regex("\\s+")).size >= 5 ||
        listOf("what", "how", "when", "who", "which", "is ", "can ", "does ", "do ", "কী", "কি ", "কিভাবে", "কখন").any { t.startsWith(it) }
}

@OptIn(ExperimentalMaterial3Api::class)
/** One box: words find circulars, a question gets an answer from the circulars with the pages it came from. */
@Composable
fun SearchScreen(model: AppModel, go: Nav) {
    var q by rememberSaveable { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<SearchHit>?>(null) }
    var total by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var filters by remember { mutableStateOf(SearchFilters()) }
    var sheet by remember { mutableStateOf(false) }
    var counts by remember { mutableStateOf<FeedCounts?>(null) }
    // Regulators come from the all-regulator counts; the department list is Bangladesh Bank's own.
    var bbDepts by remember { mutableStateOf<List<Choice>>(emptyList()) }
    LaunchedEffect(Unit) {
        runCatching { counts = model.api.counts() }
        runCatching { bbDepts = model.api.counts("BB").departments }
    }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(q, filters) {
        val t = q.trim()
        if (t.length < 2) { hits = null; error = null; return@LaunchedEffect }
        delay(350)
        loading = true; error = null
        try { model.api.search(t, f = filters).let { hits = it.results; total = it.total } } catch (e: ApiError) { error = e.message }
        loading = false
    }

    // Opened from the search icon on Home: the keyboard is ready straight away (once, not after coming back).
    var focused by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (!focused) { focused = true; runCatching { focus.requestFocus() } } }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
      Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { keyboard?.hide(); go.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        OutlinedTextField(
            value = q, onValueChange = { q = it },
            modifier = Modifier.weight(1f).focusRequester(focus),
            placeholder = { Text("Search or ask a question") },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            trailingIcon = {
                Row {
                    if (q.isNotEmpty()) IconButton(onClick = { q = "" }) { Icon(Icons.Outlined.Close, "Clear") }
                    IconButton(onClick = { keyboard?.hide(); sheet = true }) {
                        BadgedBox(badge = { if (filters.active > 0) Badge { Text("${filters.active}") } }) {
                            Icon(Icons.Outlined.Tune, "Filters", tint = if (filters.active > 0) MaterialTheme.colorScheme.primary else LocalContentColor.current)
                        }
                    }
                }
            },
            singleLine = true, shape = CircleShape,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                keyboard?.hide()
                if (looksLikeQuestion(q)) go.ask(q = q.trim())
            }),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedBorderColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        )
      }
        val t = q.trim()
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (t.length >= 2) item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (looksLikeQuestion(t)) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 8.dp).clip(MaterialTheme.shapes.medium)
                        .clickable { keyboard?.hide(); go.ask(q = t) },
                ) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Text("Ask Amar Circular AI: “$t”", style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            when {
                t.length < 2 -> item {
                    EmptyState(Icons.Outlined.TravelExplore, "Find any circular",
                        "Try a number like “BRPD 15”, a topic like “remittance”, or ask a question.")
                }
                loading && hits == null -> item { SkeletonRows(5) }
                error != null -> item { ErrorState(error!!, onRetry = { val s = q; q = ""; q = s }) }
                hits?.isEmpty() == true -> item { EmptyState(Icons.Outlined.SearchOff, "No circulars found", "Try fewer or different words.") }
                else -> {
                    item {
                        Text("$total found", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                    }
                    items(hits.orEmpty(), key = { it.document_id }) { h ->
                        HitRow(h) {
                            model.setBrowse(hits.orEmpty().map { BrowseItem(it.document_id, rowRef(it.reference_number, it.department_code, it.issuer_code, it.document_type)) })
                            go.circular(h.document_id)
                        }
                        HorizontalDivider(Modifier.padding(start = 74.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
    if (sheet) {
        ModalBottomSheet(onDismissRequest = { sheet = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            FiltersSheet(filters, counts, bbDepts, onChange = { filters = it }, onDone = { sheet = false })
        }
    }
}

/** The website's search filters: who issued it or department, when, type, status and order. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FiltersSheet(f: SearchFilters, counts: FeedCounts?, bbDepts: List<Choice>, onChange: (SearchFilters) -> Unit, onDone: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Filter results", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (f.active > 0) TextButton(onClick = { onChange(SearchFilters()) }) { Text("Clear") }
            TextButton(onClick = onDone) { Text("Done") }
        }
        Label("Issued by")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(f.regulator == null && f.department == null, { onChange(f.copy(regulator = null, department = null)) }, label = { Text("All") })
            val regs = counts?.regulators.orEmpty().ifEmpty { listOf(Choice("BB", "Bangladesh Bank"), Choice("BSEC", "BSEC"), Choice("NBR", "NBR")) }
            regs.forEach { r ->
                FilterChip(f.regulator == r.code, { onChange(f.copy(regulator = if (f.regulator == r.code) null else r.code, department = null)) },
                    label = { Text(if (r.code == "BB") "Bangladesh Bank" else r.label.ifBlank { r.code }) })
            }
        }
        val depts = bbDepts
        if (depts.isNotEmpty()) {
            Label("Bangladesh Bank department")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                depts.take(24).forEach { d ->
                    FilterChip(f.department == d.code, { onChange(f.copy(department = if (f.department == d.code) null else d.code, regulator = null)) },
                        label = { Text(d.code) })
                }
            }
        }
        Label("Published")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(null to "Any time", "30d" to "Last 30 days", "12m" to "Last 12 months", "3y" to "Last 3 years", "year" to "This year").forEach { (k, l) ->
                FilterChip(f.`when` == k, { onChange(f.copy(`when` = k)) }, label = { Text(l) })
            }
        }
        Label("Type")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(null to "All", "CIRCULAR" to "Circular", "CIRCULAR_LETTER" to "Circular letter", "GUIDELINE" to "Guideline",
                "NOTIFICATION" to "Notification", "POLICY" to "Policy").forEach { (k, l) ->
                FilterChip(f.docType == k, { onChange(f.copy(docType = k)) }, label = { Text(l) })
            }
        }
        Label("Status")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(null to "All", "PUBLISHED_MACHINE_VERIFIED" to "Ready").forEach { (k, l) ->
                FilterChip(f.status == k, { onChange(f.copy(status = k)) }, label = { Text(l) })
            }
        }
        Label("Sort by")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("relevance" to "Best match", "newest" to "Newest first").forEach { (k, l) ->
                FilterChip(f.sort == k, { onChange(f.copy(sort = k)) }, label = { Text(l) })
            }
        }
    }
}

@Composable
private fun Label(text: String) = Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(top = 6.dp))

@Composable
private fun HitRow(h: SearchHit, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp)) {
        DeptBadge(h.department_code, issuer = h.issuer_code)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(shortTitle(h.title, h.reference_number), style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RegulatorTag(h.issuer_code)
                Text(rowRef(h.reference_number, h.department_code, h.issuer_code, h.document_type) + "  ·  " + niceDate(h.publication_date),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ReadyMark(h.publication_status, 14.dp)
            }
            h.snippets.firstOrNull()?.let { s ->
                Spacer(Modifier.height(6.dp))
                val hl = MaterialTheme.colorScheme.tertiaryContainer
                Text(
                    buildAnnotatedString {
                        var pos = 0
                        s.matches.filter { it.size == 2 }.sortedBy { it[0] }.forEach { (a, b) ->
                            if (a < pos || b > s.text.length) return@forEach
                            append(tidy(s.text.substring(pos, a)))
                            withStyle(SpanStyle(background = hl, fontWeight = FontWeight.SemiBold)) { append(s.text.substring(a, b)) }
                            pos = b
                        }
                        append(tidy(s.text.substring(pos)))
                    },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Contents-page dot leaders and line breaks read as noise in a one-line snippet. */
private fun tidy(t: String) = t.replace(Regex("[.…·_]{3,}"), " … ").replace(Regex("\\s+"), " ")
