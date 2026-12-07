package com.amarcircular.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.amarcircular.app.ui.AppModel
import com.amarcircular.app.ui.Nav
import com.amarcircular.app.ui.components.LockCard
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** The original page images. Swipe between pages; pinch or double-tap to zoom. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageScreen(model: AppModel, go: Nav, id: String, version: String, page: Int, count: Int) {
    val settings by model.settings.collectAsStateWithLifecycle()
    // The source pages need an account (as on the website).
    val signedOut = settings?.token == null
    val pager = rememberPagerState(initialPage = (page - 1).coerceIn(0, (count - 1).coerceAtLeast(0))) { count.coerceAtLeast(1) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)) {
        TopAppBar(
            title = { Text("${pager.currentPage + 1} / ${count.coerceAtLeast(1)}") },
            navigationIcon = { IconButton(onClick = { go.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        )
        if (signedOut) {
            Column(Modifier.padding(16.dp)) {
                LockCard("Register free to open the source pages, with each point marked on the page it comes from. It takes 20 seconds.",
                    onRegister = { go.needAccount("source_pages") })
            }
            return@Column
        }
        HorizontalPager(pager, Modifier.fillMaxSize().navigationBarsPadding()) { i ->
            var scale by remember { mutableFloatStateOf(1f) }
            var offset by remember { mutableStateOf(Offset.Zero) }
            val state = rememberTransformableState { z, pan, _ ->
                scale = (scale * z).coerceIn(1f, 5f)
                offset = if (scale == 1f) Offset.Zero else offset + pan
            }
            Box(
                Modifier.fillMaxSize().clipToBounds().padding(8.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { if (scale > 1f) { scale = 1f; offset = Offset.Zero } else scale = 2.5f })
                    }
                    .transformable(state, canPan = { scale > 1f }),
                contentAlignment = Alignment.Center,
            ) {
                SubcomposeAsyncImage(
                    model = model.api.pageImage(id, version, i + 1, 170),
                    contentDescription = "Page ${i + 1}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y
                    },
                    loading = { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(28.dp)) } },
                )
            }
        }
    }
}
