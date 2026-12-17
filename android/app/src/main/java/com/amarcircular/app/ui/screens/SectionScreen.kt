package com.amarcircular.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import com.amarcircular.app.data.ApiError
import com.amarcircular.app.data.Flag
import com.amarcircular.app.data.Point
import com.amarcircular.app.data.Timeline
import com.amarcircular.app.data.LinkStatus
import com.amarcircular.app.data.Series
import com.amarcircular.app.ui.AppModel
import com.amarcircular.app.ui.LocalSnack
import com.amarcircular.app.ui.LocalStatus
import com.amarcircular.app.ui.Nav
import com.amarcircular.app.ui.audienceName
import com.amarcircular.app.ui.components.EmptyState
import com.amarcircular.app.ui.components.ErrorState
import com.amarcircular.app.ui.components.LockCard
import com.amarcircular.app.ui.components.LockedState
import com.amarcircular.app.ui.components.RegisterWall
import com.amarcircular.app.ui.components.forceLook
import com.amarcircular.app.ui.niceDate
import com.amarcircular.app.ui.shortRef
import com.amarcircular.app.ui.shortTitle
import com.amarcircular.app.ui.splitHeading
import com.amarcircular.app.ui.readableDates
import kotlinx.coroutines.launch

/** One part of a circular per page; swipe or tap an icon to move between parts. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectionScreen(model: AppModel, go: Nav, id: String, start: String) {
    var loaded by remember { mutableStateOf(CircularCache.peek(id)) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(id) { if (loaded == null) try { loaded = CircularCache.load(model.api, id) } catch (e: ApiError) { error = e.message } }
    val l = loaded
    val st by model.settings.collectAsStateWithLifecycle()
    val settingsNow = st ?: return
    val signedIn = settingsNow.token != null
    val canRead = model.canRead(settingsNow, id)
    Column(Modifier.fillMaxSize()) {
        val sectionsTop = remember(l) { l?.let { sectionsOf(it) }.orEmpty() }
        var current by remember { mutableStateOf(start) }
        TopAppBar(
            title = {
                Column {
                    Text(sectionsTop.firstOrNull { it.key == current }?.label ?: "", style = MaterialTheme.typography.titleLarge, maxLines = 1)
                    Text(l?.doc?.reference_number?.let { shortRef(it, l.doc.department_code) } ?: "",
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            navigationIcon = { IconButton(onClick = { go.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        if (!canRead) {
            RegisterWall(onRegister = { go.auth("register") }, onSignIn = { go.auth("signin") }, onBack = { go.back() })
            return@Column
        }
        if (l == null) { error?.let { ErrorState(it, onRetry = {}) }; return@Column }
        val sections = remember(l) { sectionsOf(l) }
        val pager = rememberPagerState(initialPage = sections.indexOfFirst { it.key == start }.coerceAtLeast(0)) { sections.size }
        val scope = rememberCoroutineScope()
        LaunchedEffect(pager.currentPage) { current = sections[pager.currentPage].key }
        // Every part fits on one row: an icon each, and the name under the one that is open.
        PrimaryTabRow(selectedTabIndex = pager.currentPage, containerColor = MaterialTheme.colorScheme.background) {
            sections.forEachIndexed { i, s ->
                val sel = pager.currentPage == i
                Tab(
                    selected = sel, onClick = { scope.launch { pager.animateScrollToPage(i) } },
                    icon = { Icon(s.icon, s.label) },
                    modifier = Modifier.height(56.dp),
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalPager(pager, Modifier.fillMaxSize().navigationBarsPadding(), beyondViewportPageCount = 1, verticalAlignment = Alignment.Top) { page ->
            val s = sections[page]
            val locked = if (signedIn) null else lockedFeature(s.key)
            when {
                locked != null -> LockedPage(locked, go)
                s.key == "history" -> HistoryPage(model, go, id)
                s.key == "pages" -> PagesPage(model, go, l)
                s.key == "who" -> WhoPage(model, go, id, s.points.orEmpty(), l, signedIn)
                else -> PointsPage(s, l, go, signedIn)
            }
        }
    }
}

/** A part of the circular that needs an account (dates, source pages), for a visitor. */
@Composable
private fun LockedPage(feature: String, go: Nav) {
    val text = when (feature) {
        "dates" -> "Register free to see when this circular takes effect and every deadline in it. It takes 20 seconds."
        else -> "Register free to open the source pages, with each point marked on the page it comes from. It takes 20 seconds."
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) { LockCard(text, onRegister = { go.needAccount(feature) }) }
}

@Composable
private fun PageChip(page: Int?, verified: Boolean, l: Loaded, go: Nav, signedIn: Boolean) {
    if (page == null) return
    val v = versionId(l) ?: return
    AssistChip(
        onClick = { if (signedIn) go.page(l.doc.id, v, page, pageCount(l)) else go.needAccount("source_pages") },
        label = { Text("p. $page") },
        leadingIcon = {
            if (verified) Icon(Icons.Filled.CheckCircle, "Checked against the page", Modifier.size(16.dp), tint = LocalStatus.current.ok)
            else Icon(Icons.Outlined.Description, null, Modifier.size(16.dp))
        },
        colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = null,
        modifier = Modifier.height(30.dp),
    )
}

@Composable
private fun PointsPage(s: Section, l: Loaded, go: Nav, signedIn: Boolean) {
    // Visitors see each requirement's heading only; the full text, its deadline and its page need an account.
    val brief = !signedIn && s.key == "requirements"
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (brief) item {
            LockCard(
                "Register free to see each requirement in full: what to do, who must do it, the deadline and the page it comes from.",
                onRegister = { go.needAccount("requirements") },
            )
        }
        itemsIndexed(s.points.orEmpty()) { i, p -> PointCard(s, i, p, l, go, signedIn, brief) }
    }
}

@Composable
private fun PointCard(s: Section, i: Int, p: Point, l: Loaded, go: Nav, signedIn: Boolean, brief: Boolean = false) {
    val (head0, body0) = splitHeading(readableDates(p.text))
    // Brief: the heading alone, or the first words of the point when it has no heading.
    val head = if (brief) null else head0
    val body = if (!brief) body0 else (head0 ?: body0.substringBefore(". ").let { if (it.length > 90) it.take(88).trimEnd() + "…" else it })
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp)) {
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                if (s.key == "requirements") Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                else Icon(s.icon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    buildAnnotatedString {
                        if (head != null) { withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(head) }; append("\n") }
                        append(body)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (!brief) {
                    Spacer(Modifier.height(8.dp))
                    PageChip(p.page, p.verified, l, go, signedIn)
                }
            }
        }
    }
}

@Composable
private fun WhoPage(model: AppModel, go: Nav, id: String, points: List<Point>, l: Loaded, signedIn: Boolean) {
    val settings by model.settings.collectAsStateWithLifecycle()
    var flag by remember { mutableStateOf<Flag?>(null) }
    val scope = rememberCoroutineScope()
    val snack = LocalSnack.current
    LaunchedEffect(settings?.token) { if (settings?.token != null) flag = runCatching { model.api.flags(listOf(id))[id] }.getOrNull() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(points) { _, p ->
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Groups, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Text(audienceName(p.text), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    PageChip(p.page, p.verified, l, go, signedIn)
                }
            }
        }
        item {
            Spacer(Modifier.height(12.dp))
            Text("Does it apply to you?", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to "Applies to me", -1 to "Not for me").forEach { (v, label) ->
                    FilterChip(
                        selected = flag?.mark == v,
                        onClick = {
                            if (settings?.token == null) { go.needAccount("for_you"); return@FilterChip }
                            scope.launch {
                                try { flag = model.api.mark(id, if (flag?.mark == v) 0 else v) }
                                catch (e: ApiError) { snack.showSnackbar(e.message ?: "Couldn't save that.") }
                            }
                        },
                        label = { Text(label) },
                        leadingIcon = { Icon(if (v == 1) Icons.Outlined.ThumbUp else Icons.Outlined.ThumbDown, null, Modifier.size(18.dp)) },
                    )
                }
            }
            flag?.reason?.takeIf { it.isNotBlank() && flag?.for_you == true }?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun HistoryPage(model: AppModel, go: Nav, id: String) {
    var t by remember { mutableStateOf<Timeline?>(null) }
    var links by remember { mutableStateOf<LinkStatus?>(null) }
    var series by remember { mutableStateOf<Series?>(null) }
    var error by remember { mutableStateOf<ApiError?>(null) }
    var retry by remember { mutableStateOf(0) }
    LaunchedEffect(retry) {
        error = null
        try { t = model.api.timeline(id) } catch (e: ApiError) { error = e }
        links = runCatching { model.api.linkStatus(id) }.getOrNull()
        series = runCatching { model.api.series(id) }.getOrNull()
    }
    val tl = t
    // What this circular changes, and what changed or cited it (the website's History & links and "Changed by" trail).
    val out = links?.outgoing.orEmpty().filter { it.target != null || !it.target_reference_hint.isNullOrBlank() }
    val inc = links?.verified_incoming.orEmpty().filter { it.source != null && it.source.id != id }
    val yearly = series?.takeIf { it.series != null && (it.previous != null || it.next != null) }
    when {
        tl == null && error?.status == 402 -> LockedState(error!!.message.orEmpty())
        tl == null && error != null -> ErrorState(error!!.message.orEmpty(), onRetry = { retry++ })
        tl == null -> Box(Modifier.fillMaxSize())
        tl.items.size <= 1 && tl.in_force_by == null && out.isEmpty() && inc.isEmpty() && yearly == null ->
            EmptyState(Icons.Outlined.Timeline, "No links yet", "Nothing has changed or replaced this circular, and it cites no other circular.")
        else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 16.dp)) {
            tl.in_force_by?.let { by ->
                item {
                    val f = forceLook(tl.in_force_status)
                    Surface(
                        shape = MaterialTheme.shapes.medium, color = (f?.color ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.10f),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 12.dp).clip(MaterialTheme.shapes.medium)
                            .clickable { go.circular(by.id) },
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            f?.let { Icon(it.icon, null, tint = it.color) }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${f?.label ?: "Changed"} by", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(by.reference_number ?: shortTitle(by.title, null), style = MaterialTheme.typography.titleSmall)
                            }
                            Icon(Icons.Outlined.ArrowOutward, null)
                        }
                    }
                }
            }
            links?.current_version?.takeIf { it.id != id && it.id != tl.in_force_by?.id }?.let { cv ->
                item { LinkRow("Now in force", cv.reference_number ?: shortTitle(cv.title, null), null) { go.circular(cv.id) } }
            }
            yearly?.let { y ->
                item { HistoryLabel("${y.series} · ${y.year ?: ""}") }
                y.previous?.let { p -> item { LinkRow("Previous year", p.reference_number ?: "${p.year}", null) { go.circular(p.id) } } }
                y.next?.let { n -> item { LinkRow("Next year", n.reference_number ?: "${n.year}", null) { go.circular(n.id) } } }
            }
            if (out.isNotEmpty()) {
                item { HistoryLabel("This circular") }
                items(out, key = { "o" + it.id }) { l ->
                    val tgt = l.target
                    LinkRow(outVerb(l.relationship_type), tgt?.reference_number ?: l.target_reference_hint ?: shortTitle(tgt?.title.orEmpty(), null),
                        if (tgt == null) "Not in the library yet" else shortTitle(tgt.title, tgt.reference_number),
                        onClick = tgt?.let { { go.circular(it.id) } })
                }
            }
            if (inc.isNotEmpty()) {
                item { HistoryLabel("Changed or cited by") }
                items(inc, key = { "i" + it.id }) { l ->
                    val src = l.source!!
                    LinkRow(inVerb(l.relationship_type), src.reference_number ?: shortTitle(src.title, null),
                        shortTitle(src.title, src.reference_number)) { go.circular(src.id) }
                }
            }
            if (tl.items.size > 1) item { HistoryLabel("Timeline") }
            if (tl.items.size > 1) itemsIndexed(tl.items) { i, it ->
                val d = it.document
                val f = forceLook(d.in_force_status)
                val dot = when { it.is_selected -> MaterialTheme.colorScheme.primary; f != null -> f.color; else -> LocalStatus.current.ok }
                Row(
                    Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min)
                        .clickable(enabled = !it.is_selected) { go.circular(d.id) }.padding(horizontal = 20.dp),
                ) {
                    Box(Modifier.width(24.dp).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                        Box(Modifier.width(2.dp).fillMaxHeight().padding(top = if (i == 0) 22.dp else 0.dp, bottom = if (i == tl.items.lastIndex) 22.dp else 0.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant))
                        Box(Modifier.padding(top = 16.dp).size(if (it.is_selected) 14.dp else 10.dp).clip(CircleShape).background(dot))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
                        Text(niceDate(d.publication_date) + (f?.let { "  ·  ${it.label}" } ?: ""),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(d.reference_number ?: "", style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (it.is_selected) FontWeight.Bold else FontWeight.Medium),
                            color = if (it.is_selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        Text(shortTitle(d.title, d.reference_number), style = MaterialTheme.typography.bodySmall, maxLines = 2,
                            overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private fun outVerb(type: String) = when (type) {
    "AMENDS" -> "Amends"; "SUPERSEDES", "REPLACES" -> "Replaces"; "REPEALS" -> "Repeals"; "CLARIFIES" -> "Clarifies"
    "IMPLEMENTS" -> "Implements"; else -> "Refers to"
}
private fun inVerb(type: String) = when (type) {
    "AMENDS" -> "Amended by"; "SUPERSEDES", "REPLACES" -> "Replaced by"; "REPEALS" -> "Repealed by"; "CLARIFIES" -> "Clarified by"
    else -> "Cited by"
}

@Composable
private fun HistoryLabel(text: String) = Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 4.dp))

@Composable
private fun LinkRow(verb: String, ref: String, sub: String?, onClick: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = onClick != null) { onClick?.invoke() }.padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(verb, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(ref, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            sub?.takeIf { it.isNotBlank() && it != ref }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (onClick != null) Icon(Icons.Outlined.ArrowOutward, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PagesPage(model: AppModel, go: Nav, l: Loaded) {
    val v = versionId(l) ?: return
    val n = pageCount(l)
    LazyVerticalGrid(GridCells.Adaptive(150.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(n) { i ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth().aspectRatio(0.707f).clip(MaterialTheme.shapes.small)
                        .clickable { go.page(l.doc.id, v, i + 1, n) },
                ) {
                    SubcomposeAsyncImage(
                        model = model.api.pageImage(l.doc.id, v, i + 1, 60), contentDescription = "Page ${i + 1}",
                        contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                        loading = { Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)) },
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
