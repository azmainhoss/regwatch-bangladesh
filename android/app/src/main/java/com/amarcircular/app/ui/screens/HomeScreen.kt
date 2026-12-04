package com.amarcircular.app.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amarcircular.app.R
import com.amarcircular.app.data.ApiError
import com.amarcircular.app.data.Doc
import com.amarcircular.app.data.FeedCounts
import com.amarcircular.app.notify.Alerts
import com.amarcircular.app.ui.AppModel
import com.amarcircular.app.ui.Nav
import com.amarcircular.app.ui.components.DocRow
import com.amarcircular.app.ui.components.EmptyState
import com.amarcircular.app.ui.components.ErrorState
import com.amarcircular.app.ui.components.SkeletonRows
import com.amarcircular.app.ui.deptLook
import kotlinx.coroutines.launch


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(model: AppModel, go: Nav) {
    val settings by model.settings.collectAsStateWithLifecycle()
    val audience by model.audience.collectAsStateWithLifecycle()
    val signedIn = settings?.token != null
    val canForYou = signedIn && audience?.institution_type != null

    var period by rememberSaveable { mutableStateOf<String?>(null) }
    var dept by rememberSaveable { mutableStateOf<String?>(null) }
    var forYou by rememberSaveable { mutableStateOf(false) }
    var counts by remember { mutableStateOf<FeedCounts?>(null) }
    val items = remember { mutableStateListOf<Doc>() }
    val flags = remember { mutableStateMapOf<String, Boolean>() }
    var total by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var more by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()
    val context = LocalContext.current

    suspend fun loadFlags(docs: List<Doc>) {
        if (!signedIn) return
        runCatching { model.api.flags(docs.map { it.id }) }.getOrNull()?.forEach { (k, v) -> flags[k] = v.for_you }
    }

    LaunchedEffect(period, dept, forYou, reload, signedIn) {
        if (!refreshing) loading = true
        error = null
        try {
            val page = model.api.feed(period, dept, forYou && canForYou, limit = 30)
            items.clear(); items.addAll(page.items); total = page.total
            list.scrollToItem(0)
            loadFlags(page.items)
        } catch (e: ApiError) { error = e.message }
        loading = false; refreshing = false
    }
    LaunchedEffect(reload) { runCatching { counts = model.api.counts() } }

    val nearEnd by remember { derivedStateOf { (list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= list.layoutInfo.totalItemsCount - 5 } }
    LaunchedEffect(Unit) {
        snapshotFlow { nearEnd }.collect { end ->
            if (end && !loading && !more && items.size < total) {
                more = true
                runCatching { model.api.feed(period, dept, forYou && canForYou, limit = 30, offset = items.size) }
                    .onSuccess { p -> items.addAll(p.items.filter { n -> items.none { it.id == n.id } }); loadFlags(p.items) }
                more = false
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = { refreshing = true; reload++ },
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
    ) {
        LazyColumn(state = list, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item(key = "head") {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.brand_mark), null, Modifier.size(34.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Amar Circular", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                    val alertsOn = settings?.alerts == true && Alerts.allowed(context)
                    IconButton(onClick = { go.tab("me") }) {
                        Icon(
                            if (alertsOn) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                            contentDescription = if (alertsOn) "Alerts on" else "Alerts off",
                            tint = if (alertsOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        )
                    }
                }
            }
            item(key = "periods") {
                PeriodCards(period, counts) { period = it }
            }
            item(key = "depts") {
                val depts = counts?.departments?.take(12).orEmpty()
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (canForYou) item {
                        FilterChip(
                            selected = forYou, onClick = { forYou = !forYou },
                            label = { Text("For you") },
                            leadingIcon = { Icon(Icons.Filled.Star, null, Modifier.size(18.dp), tint = com.amarcircular.app.ui.LocalStatus.current.forYou) },
                        )
                    }
                    items(depts, key = { it.code }) { d ->
                        val look = deptLook(d.code)
                        FilterChip(
                            selected = dept == d.code,
                            onClick = { dept = if (dept == d.code) null else d.code },
                            label = { Text(d.code) },
                            leadingIcon = { Icon(look.icon, look.name, Modifier.size(FilterChipDefaults.IconSize)) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            }
            when {
                loading && items.isEmpty() -> item { SkeletonRows() }
                error != null && items.isEmpty() -> item { ErrorState(error!!, onRetry = { reload++ }) }
                items.isEmpty() -> item {
                    EmptyState(Icons.Outlined.Inbox, "Nothing here yet",
                        when (period) { "today" -> "No new circulars today."; else -> "No circulars match this filter." },
                        action = "Show all", onAction = { period = null; dept = null; forYou = false })
                }
                else -> {
                    items(items, key = { it.id }) { d ->
                        DocRow(d, forYou = flags[d.id] == true) { go.circular(d.id) }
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
}


/** Today / This week / This month / All circulars, tinted like the website's cards. The chosen one turns solid green. */
@Composable
private fun PeriodCards(period: String?, counts: FeedCounts?, onPick: (String?) -> Unit) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    fun c(light: Int, night: Int) = Color(if (dark) night else light)
    val cards = listOf(
        PeriodCard("today", "Today", counts?.today, c(0xFFFCE9E7.toInt(), 0xFF381A19.toInt()), c(0xFFB02626.toInt(), 0xFFEE8078.toInt())),
        PeriodCard("week", "This week", counts?.week, c(0xFFE8EFFB.toInt(), 0xFF182339.toInt()), c(0xFF2456A6.toInt(), 0xFF84ACEC.toInt())),
        PeriodCard("month", "This month", counts?.month, c(0xFFFBF2DC.toInt(), 0xFF322711.toInt()), c(0xFF925C00.toInt(), 0xFFE4B058.toInt())),
        PeriodCard(null, "All circulars", counts?.library, c(0xFFE5F4EB.toInt(), 0xFF172C20.toInt()), c(0xFF157345.toInt(), 0xFF6EC48E.toInt())),
    )
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val rows = if (wide) listOf(cards) else cards.chunked(2)
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { card -> PeriodTile(card, period == card.code, Modifier.weight(1f)) { onPick(card.code) } }
            }
        }
    }
}

private class PeriodCard(val code: String?, val label: String, val count: Int?, val tint: Color, val accent: Color)

@Composable
private fun PeriodTile(card: PeriodCard, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val bg = if (selected) scheme.primary else card.tint
    val fg = if (selected) scheme.onPrimary else scheme.onSurface
    Surface(
        onClick = onClick,
        modifier = modifier.height(60.dp).semantics { this.selected = selected },
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = if (selected) null else BorderStroke(1.dp, card.accent.copy(alpha = 0.18f)),
    ) {
        Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(card.label, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(
                card.count?.let { "%,d".format(it) } ?: "–",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = if (selected) fg else card.accent,
            )
        }
    }
}
