package com.amarcircular.app.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amarcircular.app.data.Answer
import com.amarcircular.app.data.ApiError
import com.amarcircular.app.ui.AppModel
import com.amarcircular.app.ui.Nav
import com.amarcircular.app.ui.components.RegisterState
import com.amarcircular.app.ui.components.EmptyState
import com.amarcircular.app.ui.shortRef
import kotlinx.coroutines.launch

/** One question: the matching page lines arrive at once (/research/matches), the written answer after. */
private data class Turn(val q: String, val a: Answer? = null, val error: String? = null,
                        val matches: List<com.amarcircular.app.data.Citation> = emptyList())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AskScreen(model: AppModel, go: Nav, docId: String?, ref: String?, initial: String, asTab: Boolean = false) {
    val settings by model.settings.collectAsStateWithLifecycle()
    val signedIn = settings?.token != null
    var input by rememberSaveable { mutableStateOf("") }
    val turns = remember { mutableStateListOf<Turn>() }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current

    fun ask(q: String) {
        if (q.isBlank() || busy) return
        keyboard?.hide()
        turns.add(Turn(q)); input = ""; busy = true
        val i = turns.lastIndex
        // Both at once, as on the website: the lines show while the answer is being written; a failed match is ignored.
        scope.launch {
            runCatching { model.api.matches(q, docId) }.getOrNull()?.matches?.let { m ->
                if (i < turns.size && turns[i].a == null && turns[i].error == null) turns[i] = turns[i].copy(matches = m)
            }
        }
        scope.launch {
            val done = try { Turn(q, model.api.ask(q, docId)) } catch (e: ApiError) { Turn(q, error = e.message) }
            turns[i] = done.copy(matches = turns[i].matches)
            busy = false
        }
    }
    LaunchedEffect(signedIn) { if (signedIn && initial.isNotBlank() && turns.isEmpty()) ask(initial) }

    Column(Modifier.fillMaxSize().imePadding()) {
        TopAppBar(
            title = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Amar Circular AI", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.width(8.dp))
                        com.amarcircular.app.ui.components.BetaPill()
                    }
                    if (ref != null) Text("About " + shortRef(ref, null), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            navigationIcon = { if (!asTab) IconButton(onClick = { go.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        if (!signedIn) {
            RegisterState(Icons.Outlined.Lock, "Register free to ask",
                "Ask questions about the circulars and get answers with the page each quote is on. It takes 20 seconds.",
                onRegister = { go.needAccount("ask") }, onSignIn = { go.auth("signin") })
            return@Column
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (turns.isEmpty()) item {
                EmptyState(Icons.Outlined.QuestionAnswer, if (docId != null) "Ask about this circular" else "Ask the circulars",
                    "For example: “What is the deadline?” or “Who must report?”")
            }
            items(turns) { t -> TurnView(t, go) }
        }
        Row(
            (if (asTab) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().navigationBarsPadding()).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = input,
                // Enter sends; the box still wraps long questions.
                onValueChange = { if (it.endsWith("\n")) ask(it.trim()) else input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Your question") }, shape = CircleShape, maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { ask(input) }),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedBorderColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            )
            Spacer(Modifier.width(8.dp))
            FilledIconButton(onClick = { ask(input) }, enabled = input.isNotBlank() && !busy, modifier = Modifier.size(52.dp)) {
                Icon(Icons.AutoMirrored.Filled.Send, "Ask")
            }
        }
    }
}

@Composable
private fun TurnView(t: Turn, go: Nav) {
    Column {
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.align(Alignment.End)) {
            Text(t.q, Modifier.padding(horizontal = 14.dp, vertical = 10.dp), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Spacer(Modifier.height(10.dp))
        when {
            t.error != null -> Text(t.error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            t.a == null -> {
                Thinking()
                if (t.matches.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Matching lines", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    t.matches.take(6).forEach { c -> CitationCard(c, go) }
                }
            }
            else -> {
                Row {
                    Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Text(t.a.answer.trim().replace(Regex("[ \\t]*\\n[ \\t]*"), " ").replace(Regex(" {2,}"), " "), style = MaterialTheme.typography.bodyMedium)
                }
                if (t.a.citations.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    if (!t.a.is_grounded) Text("Could not confirm this from the circulars. Check the pages below.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    t.a.citations.distinctBy { (it.document_id ?: it.document_title) + it.page_number }.take(6).forEach { c -> CitationCard(c, go) }
                }
            }
        }
    }
}

@Composable
private fun CitationCard(c: com.amarcircular.app.data.Citation, go: Nav) {
    Surface(
        shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).clip(MaterialTheme.shapes.small)
            .clickable(enabled = c.document_id != null) { c.document_id?.let { go.circular(it) } },
    ) {
        Row(Modifier.padding(12.dp)) {
            Icon(Icons.Outlined.Description, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("${c.reference_number ?: c.document_title} · p. ${c.page_number}",
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(c.verbatim_excerpt.replace(Regex("\\s+"), " ").trim(), style = MaterialTheme.typography.bodySmall, maxLines = 3,
                    overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Thinking() {
    val tr = rememberInfiniteTransition(label = "think")
    val a by tr.animateFloat(0.3f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "a")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(20.dp).alpha(a), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(10.dp))
        Text("Reading the circulars…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
