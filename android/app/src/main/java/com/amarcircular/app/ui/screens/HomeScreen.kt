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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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

private val periods = listOf(null to "All", "today" to "Today", "week" to "Week", "month" to "Month")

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
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    periods.forEachIndexed { i, (code, label) ->
                        val n = when (code) { "today" -> counts?.today; "week" -> counts?.week; "month" -> counts?.month; else -> null }
                        SegmentedButton(
                            selected = period == code,
                            onClick = { period = code },
                            shape = SegmentedButtonDefaults.itemShape(i, periods.size),
                            icon = {},
                            label = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(label, maxLines = 1)
                                    if (n != null && n > 0) {
                                        Spacer(Modifier.width(4.dp))
                                        Text("$n", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            },
                        )
                    }
                }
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
