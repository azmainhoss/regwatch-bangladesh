package com.amarcircular.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amarcircular.app.R
import com.amarcircular.app.data.ApiError
import com.amarcircular.app.data.Choice
import com.amarcircular.app.data.Doc
import com.amarcircular.app.data.FeedCounts
import com.amarcircular.app.data.GridCircular
import com.amarcircular.app.notify.Alerts
import com.amarcircular.app.ui.AppModel
import com.amarcircular.app.ui.BrowseItem
import com.amarcircular.app.ui.rowRef
import com.amarcircular.app.ui.shortTitle
import com.amarcircular.app.ui.components.RegulatorTag
import com.amarcircular.app.ui.LocalStatus
import com.amarcircular.app.ui.Nav
import com.amarcircular.app.ui.components.DocRow
import com.amarcircular.app.ui.components.EmptyState
import com.amarcircular.app.ui.components.ErrorState
import com.amarcircular.app.ui.components.SkeletonRows
import com.amarcircular.app.ui.deptLook
import java.time.LocalDate

/** What the list shows. Every tile in the filter row sets one of these; More adds department, topic, month or all. */
private object View {
    const val ALL = "all"; const val TODAY = "today"; const val WEEK = "week"; const val MONTH = "month"
    const val FOR_YOU = "foryou"; const val DEADLINES = "deadlines"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(model: AppModel, go: Nav) {
    val settings by model.settings.collectAsStateWithLifecycle()
    val audience by model.audience.collectAsStateWithLifecycle()
    val signedIn = settings?.token != null
    val institution = audience?.institution_type
    val canForYou = signedIn && institution != null

    var view by rememberSaveable { mutableStateOf(View.ALL) }
    var dept by rememberSaveable { mutableStateOf<String?>(null) }
    var topic by rememberSaveable { mutableStateOf<String?>(null) }
    /** BB, BSEC or NBR; null shows every regulator (the website's regulator switch). */
    var reg by rememberSaveable { mutableStateOf<String?>(null) }
    if (view == View.FOR_YOU && !canForYou) view = View.ALL

    var counts by remember { mutableStateOf<FeedCounts?>(null) }
    var forYouCount by remember { mutableStateOf<Int?>(null) }
    /** Upcoming deadline per circular id (this year's circulars). */
    var due by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    /** The circulars with an upcoming deadline that the Deadlines tile shows: For you ones when an institution type is set. */
    var deadlines by remember { mutableStateOf<List<GridCircular>?>(null) }

    val items = remember { mutableStateListOf<Doc>() }
    val flags = remember { mutableStateMapOf<String, Boolean>() }
    var total by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var more by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var sheet by remember { mutableStateOf(false) }
    val list = rememberLazyListState()
    val context = LocalContext.current
    val period = when (view) { View.TODAY -> "today"; View.WEEK -> "week"; View.MONTH -> "month"; else -> null }

    suspend fun loadFlags(docs: List<Doc>) {
        if (!signedIn) return
        runCatching { model.api.flags(docs.map { it.id }) }.getOrNull()?.forEach { (k, v) -> flags[k] = v.for_you }
    }

    LaunchedEffect(view, dept, topic, reg, reload, signedIn, institution) {
        if (view == View.DEADLINES) { loading = false; refreshing = false; return@LaunchedEffect }
        if (!refreshing) loading = true
        error = null
        try {
            val page = model.api.feed(period, dept, view == View.FOR_YOU, limit = 30, topic = topic, regulator = reg)
            items.clear(); items.addAll(page.items); total = page.total
            list.scrollToItem(0)
            loadFlags(page.items)
        } catch (e: ApiError) { error = e.message }
        loading = false; refreshing = false
    }
    LaunchedEffect(reload, reg) { runCatching { counts = model.api.counts(reg) } }
    /** Every regulator with its count; always over all of them, whatever is picked (as the API gives it). */
    var regulators by remember { mutableStateOf<List<Choice>>(emptyList()) }
    LaunchedEffect(counts) { counts?.regulators?.takeIf { it.isNotEmpty() }?.let { regulators = it } }
    LaunchedEffect(reload, canForYou, institution) {
        forYouCount = if (canForYou) runCatching { model.api.feed(forYou = true, limit = 1).total }.getOrNull() else null
    }
    LaunchedEffect(reload, signedIn, institution) {
        val grid = runCatching { model.api.grid() }.getOrNull() ?: return@LaunchedEffect
        val today = LocalDate.now().toString()
        val upcoming = grid.circulars.filter { (it.deadline ?: "") >= today }
        due = upcoming.associate { it.id to it.deadline!! }
        val mine = if (canForYou) {
            runCatching { model.api.flags(upcoming.map { it.id }) }.getOrNull()
                ?.let { f -> upcoming.filter { f[it.id]?.for_you == true } } ?: upcoming
        } else upcoming
        deadlines = mine.sortedBy { it.deadline }
    }

    val nearEnd by remember { derivedStateOf { (list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= list.layoutInfo.totalItemsCount - 5 } }
    LaunchedEffect(Unit) {
        snapshotFlow { nearEnd }.collect { end ->
            if (end && view != View.DEADLINES && !loading && !more && items.size < total) {
                more = true
                runCatching { model.api.feed(period, dept, view == View.FOR_YOU, limit = 30, offset = items.size, topic = topic, regulator = reg) }
                    .onSuccess { p -> items.addAll(p.items.filter { n -> items.none { it.id == n.id } }); loadFlags(p.items) }
                more = false
            }
        }
    }

    fun pickTile(v: String) {
        view = if (view == v) View.ALL else v
        if (view == View.DEADLINES) { dept = null; topic = null }
    }
    fun pickTopic(code: String?) {
        topic = code
        if (code != null) { model.noteTopics(listOf(code)); if (view == View.DEADLINES) view = View.ALL }
    }
    fun open(d: Doc) {
        model.noteTopics(d.topics)
        model.setBrowse(items.map { BrowseItem(it.id, rowRef(it.reference_number, it.department_code, it.issuer_code, it.document_type)) })
        go.circular(d.id)
    }
    fun pickReg(code: String?) {
        if (reg == code) return
        reg = code; dept = null; topic = null
        if (view == View.DEADLINES) view = View.ALL
    }

    val topicChoices = remember(counts, settings?.topicHits) {
        val hits = settings?.topicHits.orEmpty()
        counts?.topics.orEmpty().filter { it.code != "OTHER" }
            .sortedWith(compareByDescending<Choice> { hits[it.code] ?: 0 }.thenByDescending { it.count })
            .take(8)
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = { refreshing = true; reload++ },
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
    ) {
        LazyColumn(state = list, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item(key = "head") {
                val alertsOn = settings?.alerts == true && Alerts.allowed(context)
                val unread by model.unread.collectAsStateWithLifecycle()
                Header(
                    newsDot = unreadNews(model) > 0, unread = if (signedIn) unread else 0,
                    onNews = { go.news() },
                    pill = when {
                        canForYou -> shortInstitution(institution!!, audience?.institution_label)
                        else -> "Your institution type"
                    },
                    deadlineCount = if (canForYou) deadlines?.size else null,
                    alertsOn = alertsOn,
                    onPill = { if (signedIn) go.institution() else go.auth("signin") },
                    onSearch = { go.search() },
                    // Signed in: the bell opens the alerts inbox (the website's bell); the phone-alert switch stays in Profile.
                    onBell = { if (signedIn) go.inbox() else go.tab("me") },
                )
            }
            if (regulators.size > 1) item(key = "regs") {
                RegulatorRow(regulators, reg, ::pickReg)
            }
            item(key = "tiles") {
                FilterTiles(
                    view = view, canForYou = canForYou, counts = counts, forYouCount = forYouCount,
                    deadlineCount = deadlines?.size, showDeadlines = reg == null || reg == "BB", moreLabel = moreLabel(view, dept, topic.takeIf { t -> topicChoices.none { it.code == t } }, counts),
                    onPick = ::pickTile, onMore = { sheet = true },
                )
            }
            if (topicChoices.isNotEmpty()) item(key = "topics") {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(topicChoices, key = { it.code }) { t ->
                        FilterChip(
                            selected = topic == t.code,
                            onClick = { pickTopic(if (topic == t.code) null else t.code) },
                            label = { Text(t.label, maxLines = 1) },
                        )
                    }
                }
            }
            item(key = "rule") {
                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            }
            if (view == View.DEADLINES) {
                val ds = deadlines
                when {
                    ds == null -> item { SkeletonRows() }
                    ds.isEmpty() -> item {
                        EmptyState(Icons.Outlined.EventAvailable, "No deadlines ahead",
                            if (canForYou) "Nothing addressed to you has a date coming up." else "No circular this year has a date coming up.")
                    }
                    else -> items(ds, key = { it.id }) { g ->
                        val d = g.asDoc()
                        DocRow(d, forYou = canForYou, due = g.deadline) {
                            model.setBrowse(ds.map { BrowseItem(it.id, it.ref ?: shortTitle(it.title, null)) })
                            go.circular(d.id)
                        }
                    }
                }
            } else when {
                loading && items.isEmpty() -> item { SkeletonRows() }
                error != null && items.isEmpty() -> item { ErrorState(error!!, onRetry = { reload++ }) }
                items.isEmpty() -> item {
                    EmptyState(Icons.Outlined.Inbox, "Nothing here yet",
                        if (view == View.TODAY && dept == null && topic == null) "No new circulars today." else "No circulars match this filter.",
                        action = "Show all", onAction = { view = View.ALL; dept = null; topic = null; reg = null })
                }
                else -> {
                    items(items, key = { it.id }) { d ->
                        DocRow(d, forYou = flags[d.id] == true, due = due[d.id]) { open(d) }
                    }
                    if (more) item {
                        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                        }
                    }
                }
            }
        }
    }

    NewsPopup(model, go)

    if (sheet) {
        ModalBottomSheet(onDismissRequest = { sheet = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            MoreSheet(
                view = view, dept = dept, topic = topic, counts = counts,
                onPeriod = { view = it; sheet = false },
                onDept = { dept = if (dept == it) null else it; if (view == View.DEADLINES) view = View.ALL; sheet = false },
                onTopic = { pickTopic(if (topic == it) null else it); sheet = false },
                onClear = { view = View.ALL; dept = null; topic = null; sheet = false },
                onGuides = { sheet = false; go.guides() },
            )
        }
    }
}

/** Department code from the web address "/circular/brpd/…". */
private fun GridCircular.asDoc() = Doc(
    id = id, reference_number = ref, title = title, publication_date = published.orEmpty(),
    department_code = path?.removePrefix("/circular/")?.substringBefore('/')?.uppercase(),
)

/** A short name for the pill, so the deadline count beside it stays readable. */
private fun shortInstitution(code: String, label: String?): String = when (code) {
    "CONVENTIONAL_BANK" -> "Bank"
    "ISLAMIC_BANK" -> "Islamic bank"
    "STATE_OWNED_BANK" -> "State bank"
    "SPECIALIZED_BANK" -> "Specialised bank"
    "FOREIGN_BANK" -> "Foreign bank"
    "NBFI" -> "NBFI"
    "MFS_PSP" -> "MFS / PSP"
    "MONEY_CHANGER" -> "Money changer"
    "AUDITOR" -> "Auditor"
    "COMPANY" -> "Company"
    else -> label ?: "Other"
}

/** What the More tile says when one of its filters is on. */
private fun moreLabel(view: String, dept: String?, topic: String?, counts: FeedCounts?): String? {
    val parts = listOfNotNull(
        "Month".takeIf { view == View.MONTH },
        dept,
        topic?.let { t -> counts?.topics?.firstOrNull { it.code == t }?.label ?: t },
    )
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

@Composable
private fun Header(
    pill: String, deadlineCount: Int?, alertsOn: Boolean,
    onPill: () -> Unit, onSearch: () -> Unit, onBell: () -> Unit,
    newsDot: Boolean, unread: Int, onNews: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(R.drawable.brand_mark), "Amar Circular", Modifier.size(32.dp))
        Spacer(Modifier.width(10.dp))
        Surface(
            onClick = onPill,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.weight(1f, fill = false).heightIn(min = 40.dp),
        ) {
            Row(Modifier.padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AccountBalance, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(pill, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false))
                if (deadlineCount != null && deadlineCount > 0) {
                    Text("  ·  ", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.outline)
                    Text(
                        "$deadlineCount due",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = LocalStatus.current.warn, maxLines = 1,
                    )
                }
                Icon(Icons.Outlined.ExpandMore, "Change institution type", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.weight(0.001f))
        IconButton(onClick = onSearch) { Icon(Icons.Outlined.Search, "Search") }
        IconButton(onClick = onNews) {
            BadgedBox(badge = { if (newsDot) Badge() }) { Icon(Icons.Outlined.Campaign, "What's new") }
        }
        IconButton(onClick = onBell) {
            BadgedBox(badge = { if (unread > 0) Badge { Text(if (unread > 99) "99+" else "$unread") } }) {
            Icon(
                if (alertsOn) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                contentDescription = if (alertsOn) "Alerts on" else "Alerts off",
                tint = if (alertsOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            )
            }
        }
    }
}

private class Tile(val view: String?, val label: String, val count: Int?, val tint: Color, val accent: Color, val icon: ImageVector? = null)

/** One row: Today · This week · For you · Deadlines · More. Each filters the list; tapping the chosen one again shows all. */
@Composable
private fun FilterTiles(
    view: String, canForYou: Boolean, counts: FeedCounts?, forYouCount: Int?, deadlineCount: Int?, showDeadlines: Boolean, moreLabel: String?,
    onPick: (String) -> Unit, onMore: () -> Unit,
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    fun c(light: Long, night: Long) = Color(if (dark) night else light)
    val tiles = buildList {
        add(Tile(View.TODAY, "Today", counts?.today, c(0xFFFCE9E7, 0xFF381A19), c(0xFFB02626, 0xFFEE8078)))
        add(Tile(View.WEEK, "This week", counts?.week, c(0xFFE5F4EB, 0xFF172C20), c(0xFF157345, 0xFF6EC48E)))
        if (canForYou) add(Tile(View.FOR_YOU, "For you", forYouCount, c(0xFFE8EFFB, 0xFF182339), c(0xFF2456A6, 0xFF84ACEC), Icons.Filled.HowToReg))
        if (showDeadlines) add(Tile(View.DEADLINES, "Deadlines", deadlineCount, c(0xFFFBF2DC, 0xFF322711), c(0xFF925C00, 0xFFE4B058)))
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        tiles.forEach { t -> TileBox(t, view == t.view, Modifier.weight(1f)) { onPick(t.view!!) } }
        val neutral = Tile(null, moreLabel ?: "More", null, MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant, Icons.Outlined.Tune)
        TileBox(neutral, moreLabel != null, Modifier.weight(1f), onMore)
    }
}

@Composable
private fun TileBox(t: Tile, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val fg = if (selected) scheme.onPrimary else scheme.onSurface
    Surface(
        onClick = onClick,
        modifier = modifier.height(62.dp).semantics { this.selected = selected; role = Role.Tab },
        shape = RoundedCornerShape(14.dp),
        color = if (selected) scheme.primary else t.tint,
        border = if (selected) null else BorderStroke(1.dp, t.accent.copy(alpha = 0.18f)),
    ) {
        Column(Modifier.padding(horizontal = 4.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {
            if (t.count == null && t.icon != null && t.view == null) {
                Icon(t.icon, null, Modifier.size(22.dp), tint = if (selected) fg else t.accent)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (t.icon != null) {
                        Icon(t.icon, null, Modifier.size(14.dp), tint = if (selected) fg else t.accent)
                        Spacer(Modifier.width(2.dp))
                    }
                    Text(
                        t.count?.let { if (it >= 1000) "%.1fk".format(it / 1000f).replace(".0k", "k") else "$it" } ?: "–",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) fg else t.accent, maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(t.label, style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1,
                overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
    }
}

/** Everything that does not fit the row: this month, all circulars, departments and topics. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoreSheet(
    view: String, dept: String?, topic: String?, counts: FeedCounts?,
    onPeriod: (String) -> Unit, onDept: (String) -> Unit, onTopic: (String) -> Unit, onClear: () -> Unit,
    onGuides: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Filter circulars", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (view != View.ALL || dept != null || topic != null) TextButton(onClick = onClear) { Text("Show all") }
        }
        SheetLabel("When")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(view == View.MONTH, { onPeriod(if (view == View.MONTH) View.ALL else View.MONTH) },
                label = { Text("This month" + (counts?.month?.let { "  $it" } ?: "")) })
            FilterChip(view == View.ALL, { onPeriod(View.ALL) },
                label = { Text("All circulars" + (counts?.library?.let { "  " + "%,d".format(it) } ?: "")) })
        }
        val depts = counts?.departments.orEmpty().take(12)
        if (depts.isNotEmpty()) {
            SheetLabel("Department")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                depts.forEach { d ->
                    val look = deptLook(d.code)
                    FilterChip(
                        selected = dept == d.code, onClick = { onDept(d.code) },
                        label = { Text(d.code) },
                        leadingIcon = { Icon(look.icon, look.name, Modifier.size(FilterChipDefaults.IconSize)) },
                    )
                }
            }
        }
        SheetLabel("Read")
        FilterChip(false, onGuides, label = { Text("Guides: loan rescheduling and more") })
        val topics = counts?.topics.orEmpty().filter { it.code != "OTHER" }.sortedByDescending { it.count }
        if (topics.isNotEmpty()) {
            SheetLabel("Topic")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                topics.forEach { t -> FilterChip(topic == t.code, { onTopic(t.code) }, label = { Text(t.label) }) }
            }
        }
    }
}

@Composable
private fun SheetLabel(text: String) =
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp))

/** All · Bangladesh Bank · BSEC · NBR, each with its count (the website's regulator switch). */
@Composable
private fun RegulatorRow(regs: List<Choice>, picked: String?, onPick: (String?) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 4.dp),
    ) {
        item(key = "all") {
            FilterChip(picked == null, { onPick(null) },
                label = { Text("All  " + "%,d".format(regs.sumOf { it.count }), maxLines = 1) })
        }
        items(regs, key = { it.code }) { r ->
            FilterChip(
                selected = picked == r.code, onClick = { onPick(if (picked == r.code) null else r.code) },
                label = { Text((if (r.code == "BB") "Bangladesh Bank" else r.label.ifBlank { r.code }) + "  " + "%,d".format(r.count), maxLines = 1) },
                leadingIcon = { RegulatorTag(r.code, always = true) },
            )
        }
    }
}
