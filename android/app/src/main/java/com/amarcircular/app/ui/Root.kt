package com.amarcircular.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.amarcircular.app.ui.screens.AskScreen
import com.amarcircular.app.ui.screens.AuthScreen
import com.amarcircular.app.ui.screens.CircularScreen
import com.amarcircular.app.ui.screens.CompareScreen
import com.amarcircular.app.ui.screens.WorkspaceScreen
import com.amarcircular.app.ui.screens.NewsScreen
import com.amarcircular.app.ui.screens.AboutScreen
import com.amarcircular.app.ui.screens.InboxScreen
import com.amarcircular.app.ui.screens.EmailSettingsScreen
import com.amarcircular.app.ui.screens.NewsPopup
import com.amarcircular.app.ui.screens.GuidesScreen
import com.amarcircular.app.ui.screens.GuideScreen
import com.amarcircular.app.ui.screens.WsScreen
import com.amarcircular.app.ui.screens.HomeScreen
import com.amarcircular.app.ui.screens.InstitutionScreen
import com.amarcircular.app.ui.screens.MeScreen
import com.amarcircular.app.ui.screens.OnboardingScreen
import com.amarcircular.app.ui.screens.PageScreen
import com.amarcircular.app.ui.screens.SavedScreen
import com.amarcircular.app.ui.screens.SearchScreen
import com.amarcircular.app.ui.screens.SectionScreen

val LocalSnack = staticCompositionLocalOf { SnackbarHostState() }

private data class Tab(val route: String, val label: String, val on: ImageVector, val off: ImageVector, val beta: Boolean = false)

private val teamTab = Tab("workspace", "Team", Icons.Filled.Groups, Icons.Outlined.Groups)

private val baseTabs = listOf(
    Tab("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    // Owner, 17 Dec 2026: the AI is always "Amar Circular AI", with a Beta tag (as on the website).
    Tab("askai", "Amar Circular AI", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, beta = true),
    Tab("saved", "Lists", Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder),
    Tab("me", "Profile", Icons.Filled.Person, Icons.Outlined.Person),
)

fun enc(s: String): String = android.net.Uri.encode(s)

/** Where each screen goes. Keeps route strings in one place. */
class Nav(private val nav: NavHostController) {
    fun circular(id: String) = nav.navigate("circular/$id")
    /** Newer / Older: the next circular takes this one's place, so Back still returns to the list. */
    fun swapCircular(id: String) = nav.navigate("circular/$id") { popUpTo("circular/{id}") { inclusive = true } }
    fun section(id: String, name: String) = nav.navigate("section/$id/$name")
    fun page(id: String, version: String, page: Int, count: Int) = nav.navigate("page/$id/$version/$page/$count")
    fun auth(mode: String = "signin") = nav.navigate("auth/$mode")
    /** Opens Register for a feature that needs an account (a key of ACCOUNT_FEATURES); the screen says why. */
    fun needAccount(feature: String) = nav.navigate("auth/register?why=$feature")
    fun ask(docId: String? = null, ref: String? = null, q: String? = null) =
        nav.navigate("ask?doc=${docId.orEmpty()}&ref=${enc(ref.orEmpty())}&q=${enc(q.orEmpty())}")
    fun institution() = nav.navigate("institution")
    fun search() = nav.navigate("search")
    fun compare(left: String, right: String) = nav.navigate("compare/$left/$right")
    fun workspace() = nav.navigate("workspace")
    fun ws(path: String) = nav.navigate("ws/$path")
    fun inbox() = nav.navigate("inbox")
    fun emailSettings() = nav.navigate("emailsettings")
    fun news() = nav.navigate("news")
    fun guides() = nav.navigate("guides")
    fun about() = nav.navigate("about")
    fun guide(slug: String) = nav.navigate("guide/$slug")
    fun back() = nav.popBackStack()
    fun tab(route: String) = nav.navigate(route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun TabIcon(t: Tab, selected: Boolean) {
    if (!t.beta) { Icon(if (selected) t.on else t.off, contentDescription = t.label); return }
    androidx.compose.material3.BadgedBox(badge = {
        Box(Modifier.offset(x = 14.dp, y = (-2).dp)) { com.amarcircular.app.ui.components.BetaPill(small = true) }
    }) { Icon(if (selected) t.on else t.off, contentDescription = t.label + " (Beta)") }
}

@Composable
fun AmarRoot(openId: String?, onOpened: () -> Unit) {
    val model: AppModel = viewModel()
    val settings by model.settings.collectAsStateWithLifecycle()
    val s = settings ?: return
    AmarTheme(s.theme) {
        val snack = remember { SnackbarHostState() }
        CompositionLocalProvider(LocalSnack provides snack) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                if (!s.onboarded && openId == null) {
                    OnboardingScreen(onDone = { model.setOnboarded() })
                } else {
                    MainNav(model, openId, onOpened, snack)
                }
            }
        }
    }
}

@Composable
private fun MainNav(model: AppModel, openId: String?, onOpened: () -> Unit, snack: SnackbarHostState) {
    val nav = rememberNavController()
    val go = remember(nav) { Nav(nav) }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    // The bar steps aside while the keyboard is up (typing a question to Amar Circular AI).
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    val ime = WindowInsets.isImeVisible
    val orgs by model.orgs.collectAsStateWithLifecycle()
    // Readers in a team workspace get a Team tab (the website's Workspace), between Lists and Profile.
    val tabs = if (orgs.isNotEmpty()) baseTabs.take(3) + teamTab + baseTabs.drop(3) else baseTabs
    val showBar = route in tabs.map { it.route }

    LaunchedEffect(openId) {
        if (openId != null) { go.circular(openId); onOpened() }
    }

    // Phones in portrait get a bottom bar; anything 600dp or wider (landscape, tablets) gets a side rail.
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    Scaffold(
        snackbarHost = {
            // Above the phone's own navigation bar when the app's bottom bar is hidden.
            SnackbarHost(snack, if (showBar && !wide && !ime) Modifier else Modifier.navigationBarsPadding())
        },
        bottomBar = {
            AnimatedVisibility(showBar && !wide && !ime, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                NavigationBar {
                    tabs.forEach { t ->
                        val selected = route == t.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { go.tab(t.route) },
                            icon = { TabIcon(t, selected) },
                            label = { Text(t.label, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelSmall) },
                            alwaysShowLabel = true,
                        )
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets(0),
    ) { pad ->
        Row(
            Modifier.padding(bottom = pad.calculateBottomPadding())
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) {
            if (wide && showBar) {
                NavigationRail(Modifier.fillMaxHeight()) {
                    Spacer(Modifier.weight(1f))
                    tabs.forEach { t ->
                        val selected = route == t.route
                        NavigationRailItem(
                            selected = selected, onClick = { go.tab(t.route) },
                            icon = { TabIcon(t, selected) },
                            label = { Text(t.label, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelSmall) }, alwaysShowLabel = true,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
            // Lines stay a readable length on wide screens.
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = 840.dp).fillMaxSize()) {
            NavHost(
                nav, startDestination = "home",
                enterTransition = { slideInHorizontally(tween(260)) { it / 5 } + fadeIn(tween(260)) },
                exitTransition = { fadeOut(tween(160)) },
                popEnterTransition = { fadeIn(tween(220)) },
                popExitTransition = { slideOutHorizontally(tween(220)) { it / 5 } + fadeOut(tween(200)) },
            ) {
                composable("home", enterTransition = { fadeIn(tween(200)) }, exitTransition = { fadeOut(tween(150)) }) { HomeScreen(model, go) }
                composable("askai", enterTransition = { fadeIn(tween(200)) }, exitTransition = { fadeOut(tween(150)) }) {
                    AskScreen(model, go, null, null, "", asTab = true)
                }
                composable("search") { SearchScreen(model, go) }
                composable("saved", enterTransition = { fadeIn(tween(200)) }, exitTransition = { fadeOut(tween(150)) }) { SavedScreen(model, go) }
                composable("me", enterTransition = { fadeIn(tween(200)) }, exitTransition = { fadeOut(tween(150)) }) { MeScreen(model, go) }
                composable("circular/{id}") { CircularScreen(model, go, it.arguments!!.getString("id")!!) }
                composable("section/{id}/{name}") {
                    SectionScreen(model, go, it.arguments!!.getString("id")!!, it.arguments!!.getString("name")!!)
                }
                composable(
                    "page/{id}/{version}/{page}/{count}",
                    arguments = listOf(navArgument("page") { type = NavType.IntType }, navArgument("count") { type = NavType.IntType }),
                ) {
                    val a = it.arguments!!
                    PageScreen(model, go, a.getString("id")!!, a.getString("version")!!, a.getInt("page"), a.getInt("count"))
                }
                composable("auth/{mode}?why={why}", arguments = listOf(navArgument("why") { defaultValue = "" })) {
                    AuthScreen(model, go, it.arguments!!.getString("mode")!!, it.arguments!!.getString("why").orEmpty())
                }
                composable(
                    "ask?doc={doc}&ref={ref}&q={q}",
                    arguments = listOf(
                        navArgument("doc") { defaultValue = "" }, navArgument("ref") { defaultValue = "" },
                        navArgument("q") { defaultValue = "" },
                    ),
                ) {
                    val a = it.arguments!!
                    AskScreen(model, go, a.getString("doc").orEmpty().ifBlank { null }, a.getString("ref").orEmpty().ifBlank { null },
                        a.getString("q").orEmpty())
                }
                composable("institution") { InstitutionScreen(model, go) }
                composable("workspace") { WorkspaceScreen(model, go) }
                composable("news") { NewsScreen(model, go) }
                composable("about") { AboutScreen(go) }
                composable("inbox") { InboxScreen(model, go) }
                composable("emailsettings") { EmailSettingsScreen(model, go) }
                composable("guides") { GuidesScreen(go) }
                composable("guide/{slug}") { GuideScreen(model, go, it.arguments!!.getString("slug")!!) }
                composable("ws/{kind}/{org}/{x}") {
                    val a = it.arguments!!
                    WsScreen(model, go, a.getString("kind")!!, a.getString("org")!!, a.getString("x")!!)
                }
                composable("compare/{left}/{right}") { CompareScreen(model, go, it.arguments!!.getString("left")!!, it.arguments!!.getString("right")!!) }
            }
            }
            }
        }
    }
}
