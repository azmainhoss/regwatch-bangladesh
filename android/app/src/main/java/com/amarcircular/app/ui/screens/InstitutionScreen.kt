package com.amarcircular.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Domain
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amarcircular.app.data.ApiError
import com.amarcircular.app.data.Kind
import com.amarcircular.app.ui.AppModel
import com.amarcircular.app.ui.LocalSnack
import com.amarcircular.app.ui.Nav
import kotlinx.coroutines.launch

fun kindIcon(code: String): ImageVector = when (code) {
    "CONVENTIONAL_BANK" -> Icons.Outlined.AccountBalance
    "ISLAMIC_BANK" -> Icons.Outlined.Mosque
    "STATE_OWNED_BANK" -> Icons.Outlined.Domain
    "SPECIALIZED_BANK" -> Icons.Outlined.Agriculture
    "FOREIGN_BANK" -> Icons.Outlined.Public
    "NBFI" -> Icons.Outlined.Apartment
    "MFS_PSP" -> Icons.Outlined.PhoneAndroid
    "MONEY_CHANGER" -> Icons.Outlined.CurrencyExchange
    "AUDITOR" -> Icons.Outlined.FactCheck
    "COMPANY", "IMPORTER_EXPORTER", "CORPORATE" -> Icons.Outlined.LocalShipping
    else -> Icons.Outlined.MoreHoriz
}

/** "Institution type": one tap on a tile. Banks also say whether they have AD branches. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstitutionScreen(model: AppModel, go: Nav) {
    val audience by model.audience.collectAsStateWithLifecycle()
    var kinds by remember { mutableStateOf(audience?.kinds.orEmpty()) }
    var pick by remember { mutableStateOf(audience?.institution_type) }
    var hasAd by remember { mutableStateOf(audience?.has_ad ?: false) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val snack = LocalSnack.current
    LaunchedEffect(Unit) { if (kinds.isEmpty()) kinds = runCatching { model.api.kinds() }.getOrDefault(emptyList()) }
    val bank = kinds.firstOrNull { it.code == pick }?.bank == true

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Institution type") },
            navigationIcon = { IconButton(onClick = { go.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        LazyVerticalGrid(
            GridCells.Fixed(3), Modifier.weight(1f), contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text("Pick yours to see what applies to you first.", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
            }
            items(kinds, key = { it.code }) { k -> KindTile(k, pick == k.code) { pick = k.code } }
            if (bank) item(span = { GridItemSpan(maxLineSpan) }) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(MaterialTheme.shapes.medium).clickable { hasAd = !hasAd }.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CurrencyExchange, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.size(12.dp))
                    Text("We have AD branches", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Switch(hasAd, { hasAd = it })
                }
            }
        }
        Button(
            onClick = {
                busy = true
                scope.launch {
                    try { model.setInstitution(pick, if (bank) hasAd else null); go.back() }
                    catch (e: ApiError) { snack.showSnackbar(e.message ?: "Couldn't save.") }
                    busy = false
                }
            },
            enabled = pick != null && !busy,
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).height(52.dp),
        ) { Text("Save") }
    }
}

@Composable
private fun KindTile(k: Kind, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier.fillMaxWidth().height(108.dp).clip(MaterialTheme.shapes.medium).clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(kindIcon(k.code), null, Modifier.size(30.dp),
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Text(k.label.substringBefore(" (").substringBefore(" / finance"), style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center, maxLines = 2)
        }
    }
}
