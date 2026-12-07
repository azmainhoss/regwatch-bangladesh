package com.amarcircular.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amarcircular.app.data.ApiError
import com.amarcircular.app.data.Doc
import com.amarcircular.app.ui.AppModel
import com.amarcircular.app.ui.Nav
import com.amarcircular.app.ui.components.RegisterState
import com.amarcircular.app.ui.components.DocRow
import com.amarcircular.app.ui.components.EmptyState
import com.amarcircular.app.ui.components.ErrorState
import com.amarcircular.app.ui.components.SkeletonRows

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedScreen(model: AppModel, go: Nav) {
    val settings by model.settings.collectAsStateWithLifecycle()
    val version by model.savedVersion.collectAsStateWithLifecycle()
    val signedIn = settings?.token != null
    var docs by remember { mutableStateOf<List<Doc>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }

    LaunchedEffect(signedIn, version, reload) {
        if (!signedIn) return@LaunchedEffect
        error = null
        try { docs = model.api.feed(saved = "READ_LATER", limit = 100).items } catch (e: ApiError) { error = e.message }
        refreshing = false
    }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        Text("Read later", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp))
        when {
            !signedIn -> RegisterState(Icons.Outlined.Lock, "Keep circulars for later",
                "Register free to save circulars and find them on any device. It takes 20 seconds.",
                onRegister = { go.needAccount("read_later") }, onSignIn = { go.auth("signin") })
            docs == null && error != null -> ErrorState(error!!, onRetry = { reload++ })
            docs == null -> SkeletonRows(5)
            else -> PullToRefreshBox(refreshing, onRefresh = { refreshing = true; reload++ }, Modifier.fillMaxSize()) {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                    if (docs!!.isEmpty()) item {
                        EmptyState(Icons.Outlined.BookmarkAdd, "Nothing saved yet", "Tap the bookmark on any circular to keep it here.")
                    }
                    items(docs!!, key = { it.id }) { d -> DocRow(d) { go.circular(d.id) } }
                }
            }
        }
    }
}
