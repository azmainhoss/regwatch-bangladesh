package com.amarcircular.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amarcircular.app.BuildConfig
import com.amarcircular.app.data.ApiError
import com.amarcircular.app.ui.AppModel
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.AssignmentInd
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import com.amarcircular.app.ui.rowRef
import com.amarcircular.app.ui.components.RegulatorTag
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.OutlinedButton
import com.amarcircular.app.ui.LocalSnack
import com.amarcircular.app.ui.LocalStatus
import com.amarcircular.app.ui.Nav
import com.amarcircular.app.ui.components.DeptBadge
import com.amarcircular.app.ui.components.ErrorState
import com.amarcircular.app.ui.components.FreeBar
import com.amarcircular.app.ui.components.LockCard
import com.amarcircular.app.ui.components.RegisterWall
import com.amarcircular.app.ui.components.ReadyMark
import com.amarcircular.app.ui.components.forceLook
import com.amarcircular.app.ui.components.isReady
import com.amarcircular.app.ui.deptLook
import com.amarcircular.app.ui.fullDate
import com.amarcircular.app.ui.shortTitle
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CircularScreen(model: AppModel, go: Nav, id: String) {
    var loaded by remember { mutableStateOf(CircularCache.peek(id)) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    val saved by model.saved.collectAsStateWithLifecycle()
    val settings by model.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snack = LocalSnack.current
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    /** Which panel is open: email, assign, lists or compare. */
    var panel by remember { mutableStateOf<String?>(null) }
    val st = settings ?: return
    val signedIn = st.token != null
    // Visitors: AppModel.FREE_LIMIT circulars in full, then the Register wall. Read from shared state, so signing in
    // or registering from the wall opens this circular the moment the reader comes back.
    val canRead = model.canRead(st, id)

    LaunchedEffect(id, retry) {
        error = null
        try { loaded = CircularCache.load(model.api, id) } catch (e: ApiError) { error = e.message }
    }

    val l = loaded
    // Counted once it has opened in full; re-opening one already counted is free.
    LaunchedEffect(id, signedIn, l != null, canRead) { if (!signedIn && l != null && canRead) model.countFreeView(id) }
    val ref = l?.doc?.reference_number
    val webUrl = l?.circular?.path?.takeIf { it.isNotBlank() }?.let { BuildConfig.WEB_BASE + it }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {},
            navigationIcon = { IconButton(onClick = { go.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            actions = {
                if (l != null && canRead) {
                    // Favourites star (owner, 17 Dec: star beside the bookmark, as on the website).
                    val lists by model.lists.collectAsStateWithLifecycle()
                    val fav = lists.firstOrNull { it.kind == "FAVOURITES" }
                    val isFav = fav != null && id in fav.document_ids
                    IconButton(onClick = {
                        if (!signedIn) { go.needAccount("lists"); return@IconButton }
                        scope.launch {
                            val f = fav ?: run { model.loadAccount().join(); model.lists.value.firstOrNull { it.kind == "FAVOURITES" } }
                            val err = if (f == null) "Couldn't save. Try again." else model.setInList(f.id, id, !isFav)
                            snack.currentSnackbarData?.dismiss()
                            snack.showSnackbar(err ?: if (!isFav) "Added to Favourites" else "Removed from Favourites")
                        }
                    }) {
                        Icon(if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            if (isFav) "Remove from Favourites" else "Add to Favourites",
                            tint = if (isFav) com.amarcircular.app.ui.BrandGold else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val isSaved = id in saved
                    IconButton(onClick = {
                        if (!signedIn) { go.needAccount("read_later"); return@IconButton }
                        scope.launch {
                            val ok = model.toggleSave(id)
                            snack.currentSnackbarData?.dismiss()
                            snack.showSnackbar(if (!ok) "Couldn't save. Try again." else if (id in model.saved.value) "Saved to Read later" else "Removed from Read later")
                        }
                    }) {
                        Icon(if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            if (isSaved) "Remove from Read later" else "Save to Read later",
                            tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        val text = listOfNotNull(ref, shortTitle(l.doc.title, ref), webUrl).joinToString("\n")
                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
                    }) { Icon(Icons.Outlined.Share, "Share") }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "More") }
                        DropdownMenu(menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text("Add to list") }, leadingIcon = { Icon(Icons.AutoMirrored.Outlined.PlaylistAdd, null) },
                                onClick = { menu = false; if (signedIn) panel = "lists" else go.needAccount("lists") },
                            )
                            DropdownMenuItem(
                                text = { Text("Email") }, leadingIcon = { Icon(Icons.Outlined.Email, null) },
                                onClick = { menu = false; if (signedIn) panel = "email" else go.needAccount("email") },
                            )
                            DropdownMenuItem(
                                text = { Text("Assign to team") }, leadingIcon = { Icon(Icons.Outlined.AssignmentInd, null) },
                                onClick = { menu = false; if (signedIn) panel = "assign" else go.needAccount("assign") },
                            )
                            DropdownMenuItem(
                                text = { Text("Add to register") }, leadingIcon = { Icon(Icons.Outlined.Checklist, null) },
                                onClick = { menu = false; if (signedIn) panel = "register" else go.needAccount("assign") },
                            )
                            DropdownMenuItem(
                                text = { Text("Compare") }, leadingIcon = { Icon(Icons.AutoMirrored.Outlined.CompareArrows, null) },
                                onClick = { menu = false; panel = "compare" },
                            )
                            DropdownMenuItem(
                                text = { Text("Original PDF") },
                                leadingIcon = { Icon(Icons.Outlined.PictureAsPdf, null) },
                                onClick = {
                                    menu = false
                                    if (!signedIn) { go.needAccount("pdf"); return@DropdownMenuItem }
                                    val url = l.doc.source_url ?: model.api.pdf(id)
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                },
                            )
                            if (webUrl != null) DropdownMenuItem(
                                text = { Text("Open on the web") },
                                leadingIcon = { Icon(Icons.Outlined.Language, null) },
                                onClick = { menu = false; context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webUrl))) },
                            )
                        }
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )

        when {
            !canRead -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
                if (l != null) {
                    Header(l, showPills = false)
                    SourceCard(l, signedIn, onPdf = { url -> context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) },
                        onNeedAccount = { go.needAccount("pdf") }, onAbout = { go.about() }, pdfUrl = model.api.pdf(id))
                }
                RegisterWall(
                    onRegister = { go.auth("register") }, onSignIn = { go.auth("signin") }, onBack = { go.back() },
                )
            }
            l == null && error != null -> ErrorState(error!!, onRetry = { retry++ })
            l == null -> Box(Modifier.fillMaxSize()) { DetailSkeleton() }
            else -> {
                val sections = sectionsOf(l)
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
                    Header(l)
                    SourceCard(l, signedIn, onPdf = { url -> context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) },
                        onNeedAccount = { go.needAccount("pdf") }, onAbout = { go.about() }, pdfUrl = model.api.pdf(id))
                    if (!signedIn) FreeBar(model.freeLeft(st), onRegister = { go.auth("register") }, Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp))
                    Spacer(Modifier.height(8.dp))
                    if (signedIn) MindMap(l, sections) { go.section(id, it) }
                    else PartsList(l, sections, onOpen = { go.section(id, it) }, onLocked = { go.needAccount(it) })
                    l.circular?.summary?.firstOrNull()?.let { first ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(MaterialTheme.shapes.medium)
                                .clickable { go.section(id, "summary") },
                        ) {
                            Row(Modifier.padding(16.dp)) {
                                Icon(Icons.Outlined.Lightbulb, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(12.dp))
                                Text(first.text, style = MaterialTheme.typography.bodyMedium, maxLines = 5, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    FilledTonalButton(
                        onClick = { if (signedIn) go.ask(id, ref) else go.needAccount("ask") },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(52.dp),
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Ask about this circular")
                    }
                    NewerOlder(model, id, go)
                }
            }
        }
    }
    l?.let { CircularPanels(model, go, it, panel, onClose = { panel = null }) { msg -> scope.launch { snack.currentSnackbarData?.dismiss(); snack.showSnackbar(msg) } } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CircularPanels(model: AppModel, go: Nav, l: Loaded, panel: String?, onClose: () -> Unit, say: (String) -> Unit) {
    if (panel == null) return
    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        when (panel) {
            "email" -> EmailSheet(model, l) { onClose(); say(it) }
            "assign" -> AssignSheet(model, l, onWorkspace = { onClose(); go.workspace() }) { onClose(); say(it) }
            "lists" -> ListsSheet(model, l.doc.id, say)
            "register" -> RegisterSheet(model, l.doc.id, onDone = { onClose(); say(it) }, onWorkspace = { onClose(); go.workspace() })
            "compare" -> CompareSheet(model, l, onPick = { left, right -> onClose(); go.compare(left, right) })
        }
    }
}

/**
 * What a visitor sees in place of the mind map: the parts of the circular as rows. The ones that need an account
 * (dates and the source pages) carry a lock and open Register; a note says the mind map needs an account too.
 */
@Composable
private fun PartsList(l: Loaded, sections: List<Section>, onOpen: (String) -> Unit, onLocked: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
            Column {
                sections.forEach { s ->
                    val lockedAs = lockedFeature(s.key)
                    val count = s.points?.size ?: if (s.key == "pages") pageCount(l) else 0
                    Row(
                        Modifier.fillMaxWidth().clickable { if (lockedAs != null) onLocked(lockedAs) else onOpen(s.key) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(s.icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(14.dp))
                        Text(partName(s), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        if (lockedAs != null) Icon(Icons.Outlined.Lock, "Needs an account", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        else if (count > 0) Text("$count", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        LockCard("Register free to see the whole circular as one mind map. It takes 20 seconds.", onRegister = { onLocked("mind_map") })
        Spacer(Modifier.height(8.dp))
    }
}

private fun partName(s: Section) = when (s.key) {
    "summary" -> "Gist"; "requirements" -> "What to do"; "dates" -> "Key dates"; "who" -> "Who it applies to"
    "changes" -> "What has changed"; "exemptions" -> "Exceptions"; "history" -> "History"; "pages" -> "Source pages"
    else -> s.label
}

@Composable
private fun Header(l: Loaded, showPills: Boolean = true) {
    val ref = l.doc.reference_number
    val force = forceLook(l.doc.in_force_status)
    Column(Modifier.padding(horizontal = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DeptBadge(l.doc.department_code, 40.dp, issuer = l.doc.issuer_code)
            Spacer(Modifier.width(12.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RegulatorTag(l.doc.issuer_code)
                    if ((l.doc.issuer_code ?: "BB") != "BB") Spacer(Modifier.width(6.dp))
                    Text(ref ?: rowRef(null, l.doc.department_code, l.doc.issuer_code, l.doc.document_type).ifBlank { deptLook(l.doc.department_code).name },
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CalendarToday, null, Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(4.dp))
                    Text(fullDate(l.doc.publication_date), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(shortTitle(l.doc.title, ref), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold))
        l.doc.title_bn?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!showPills) return@Column
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (force != null) Pill(force.label, force.color) { Icon(force.icon, null, Modifier.size(15.dp), tint = force.color) }
            else Pill("In force", LocalStatus.current.ok) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(LocalStatus.current.ok))
            }
            if (isReady(l.doc.publication_status)) Pill("Ready", LocalStatus.current.ok) { ReadyMark(l.doc.publication_status, 15.dp) }
            else if (l.doc.publication_status == "PUBLISHED_MACHINE_PROCESSED") Pill("Analysing", MaterialTheme.colorScheme.outline) { ReadyMark(l.doc.publication_status, 15.dp) }
        }
    }
}

@Composable
private fun Pill(label: String, color: androidx.compose.ui.graphics.Color, icon: @Composable () -> Unit) {
    Row(
        Modifier.clip(CircleShape).background(color.copy(alpha = 0.10f)).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon(); Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** The circular in the middle, its parts around it. Each part shows how many points it holds; tap to open it. */
@Composable
private fun MindMap(l: Loaded, sections: List<Section>, onOpen: (String) -> Unit) {
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }
    val line = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val look = deptLook(l.doc.department_code)
    BoxWithConstraints(Modifier.fillMaxWidth().height(344.dp)) {
        val density = LocalDensity.current
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val cx = w / 2; val cy = h / 2 - with(density) { 10.dp.toPx() }
        // Room for a node (52dp) above the label (about 22dp) at every edge.
        val radius = minOf(w / 2 - with(density) { 46.dp.toPx() }, h / 2 - with(density) { 60.dp.toPx() })
        val n = sections.size
        val start = -Math.PI / 2
        val pos = sections.indices.map { i ->
            val a = start + 2 * Math.PI * i / n
            Offset((cx + radius * grow.value * cos(a)).toFloat(), (cy + radius * grow.value * sin(a)).toFloat())
        }
        Canvas(Modifier.fillMaxSize()) {
            pos.forEach { p ->
                drawLine(line, Offset(cx, cy), p, strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))
            }
            drawCircle(line.copy(alpha = 0.10f), radius = radius * grow.value, center = Offset(cx, cy))
        }
        // Centre: the circular itself
        val center = 76.dp
        Surface(
            shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, shadowElevation = 2.dp,
            modifier = Modifier.offset(
                x = with(density) { (cx).toDp() } - center / 2, y = with(density) { (cy).toDp() } - center / 2,
            ).size(center),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(look.icon, look.name, Modifier.size(36.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        sections.forEachIndexed { i, s ->
            val p = pos[i]
            val nodeW = 84.dp
            Column(
                Modifier.offset(x = with(density) { p.x.toDp() } - nodeW / 2, y = with(density) { p.y.toDp() } - 26.dp)
                    .width(nodeW).clip(MaterialTheme.shapes.small).clickable { onOpen(s.key) }.padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.size(52.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(s.icon, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    val count = s.points?.size ?: if (s.key == "pages") pageCount(l) else 0
                    if (count > 0) {
                        Box(
                            Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-4).dp).size(22.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("$count", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiaryContainer, textAlign = TextAlign.Center)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(s.label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
    }
}

@Composable
private fun DetailSkeleton() {
    val c = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
    Column(Modifier.padding(20.dp)) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(c))
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth(0.9f).height(22.dp).clip(MaterialTheme.shapes.small).background(c))
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(0.6f).height(22.dp).clip(MaterialTheme.shapes.small).background(c))
        Spacer(Modifier.height(40.dp))
        Box(Modifier.size(200.dp).align(Alignment.CenterHorizontally).clip(CircleShape).background(c))
    }
}

/**
 * Newer / Older: the circular above and below this one in the list it was opened from (the website's K / J).
 * Hidden when it was opened from elsewhere (a link, an alert, Ask).
 */
@Composable
private fun NewerOlder(model: AppModel, id: String, go: Nav) {
    val list by model.browse.collectAsStateWithLifecycle()
    val i = list.indexOfFirst { it.id == id }
    if (i < 0 || list.size < 2) return
    val newer = list.getOrNull(i - 1)
    val older = list.getOrNull(i + 1)
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick = { newer?.let { go.swapCircular(it.id) } }, enabled = newer != null, modifier = Modifier.weight(1f).height(56.dp)) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text("Newer", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(newer?.label ?: "None", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        OutlinedButton(onClick = { older?.let { go.swapCircular(it.id) } }, enabled = older != null, modifier = Modifier.weight(1f).height(56.dp)) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text("Older", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(older?.label ?: "None", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.size(18.dp))
        }
    }
}

/**
 * Where this circular comes from (Google Play, government information): the regulator, a link to its official
 * source, the original PDF (Amar Circular's exact copy, which also opens where the regulator's site blocks
 * visitors from abroad), and the note that the app is independent.
 */
@Composable
private fun SourceCard(l: Loaded, signedIn: Boolean, onPdf: (String) -> Unit, onNeedAccount: () -> Unit, onAbout: () -> Unit, pdfUrl: String) {
    val src = officialPage(l.doc.issuer_code)
    val official = l.doc.source_url?.takeIf { it.startsWith("http") } ?: l.circular?.source_url?.takeIf { it.startsWith("http") } ?: src.url
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Source: ", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(src.name, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 4.dp)) {
                Text("Official source", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onPdf(official) })
                Text("Original PDF", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { if (signedIn) onPdf(pdfUrl) else onNeedAccount() })
            }
            Text("Independent app, not a government app. About and sources",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp).clickable(onClick = onAbout))
        }
    }
}
