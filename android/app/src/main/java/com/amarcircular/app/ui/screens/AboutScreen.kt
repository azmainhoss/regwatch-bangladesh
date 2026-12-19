package com.amarcircular.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.amarcircular.app.BuildConfig
import com.amarcircular.app.ui.Nav
import com.amarcircular.app.ui.components.RegulatorTag

/**
 * Google Play's Misleading Claims policy (government information, 19 Dec 2026): an app that shows government
 * information must say plainly it is not a government app and name the official source of what it shows.
 * The same words are at the top of the store description (android/play-store/listing.md).
 */
const val DISCLAIMER = "Amar Circular is an independent app. It is not a government app and does not represent " +
    "Bangladesh Bank, BSEC, NBR or any government body."

/** The official pages Amar Circular reads (the same ones the server checks every hour). */
data class OfficialSource(val code: String, val name: String, val what: String, val url: String)

val OFFICIAL_SOURCES = listOf(
    OfficialSource("BB", "Bangladesh Bank", "Circulars and circular letters",
        "https://www.bb.org.bd/en/index.php/mediaroom/circular"),
    OfficialSource("BSEC", "Bangladesh Securities and Exchange Commission", "Acts, rules, regulations, directives and orders",
        "https://www.sec.gov.bd/act-rules-and-regulations"),
    OfficialSource("NBR", "National Board of Revenue", "SROs, general orders, instructions and circulars",
        "https://nbr.gov.bd/regulations/sros/income-tax-sros/eng"),
)

/** The regulator's official list page, for a document with no link of its own. */
fun officialPage(issuer: String?): OfficialSource = OFFICIAL_SOURCES.firstOrNull { it.code == (issuer ?: "BB").uppercase() } ?: OFFICIAL_SOURCES[0]

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(go: Nav) {
    val context = LocalContext.current
    fun open(url: String) = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("About and sources") },
            navigationIcon = { IconButton(onClick = { go.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer) {
                Row(Modifier.padding(16.dp)) {
                    Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Spacer(Modifier.width(12.dp))
                    Text(DISCLAIMER, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
            Text("Where the information comes from", style = MaterialTheme.typography.titleMedium)
            Text(
                "Every circular, directive and order in the app is copied from the regulator's own public website. " +
                    "Each one keeps a link to its official source and the original PDF, so you can always check the original.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OFFICIAL_SOURCES.forEach { s ->
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable { open(s.url) }) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RegulatorTag(s.code, always = true)
                            Spacer(Modifier.width(8.dp))
                            Text(s.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, "Open", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(s.what, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(s.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Text("What Amar Circular adds", style = MaterialTheme.typography.titleMedium)
            Text(
                "Plain-language summaries, duties, dates and links between circulars, written by Amar Circular. They help you " +
                    "find and read circulars faster. They are not legal advice and not an official reference: always check the " +
                    "original circular before making a decision.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text("Contact: privacy@amarcircular.com", style = MaterialTheme.typography.bodyMedium)
            Text("Privacy policy", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { open(BuildConfig.WEB_BASE + "/privacy") })
            Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
        }
    }
}
