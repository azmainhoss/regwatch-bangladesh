package com.amarcircular.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.amarcircular.app.ui.AppModel

/** Features that need an account from the start, with the words the Register screen uses for each (as on the website). */
val ACCOUNT_FEATURES = mapOf(
    "ask" to "ask questions about a circular",
    "mind_map" to "see the mind map",
    "requirements" to "see every requirement in full, with its deadline",
    "dates" to "see the key dates and deadlines",
    "source_pages" to "open the source pages",
    "pdf" to "open the original PDF",
    "email" to "email a circular",
    "assign" to "assign a circular to your team",
    "read_later" to "save circulars to read later",
    "lists" to "make your own lists",
    "for_you" to "mark what applies to you",
)

/** A feature that needs an account, shown in its place. Tapping Register opens the sign-up screen. */
@Composable
fun LockCard(text: String, onRegister: () -> Unit, modifier: Modifier = Modifier) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp)) {
            Icon(Icons.Outlined.Lock, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(text, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                FilledTonalButton(onClick = onRegister) { Text("Register free") }
            }
        }
    }
}

/** A whole screen that needs an account (Amar Circular AI, Lists): Register first, Sign in second. */
@Composable
fun RegisterState(
    accent: ImageVector?, title: String, body: String, onRegister: () -> Unit, onSignIn: () -> Unit, modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Illustration(accent)
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onRegister, Modifier.height(48.dp)) { Text("Register free") }
        TextButton(onClick = onSignIn) { Text("Have an account? Sign in") }
    }
}

/** The free-circular hint above a circular a visitor is reading. */
@Composable
fun FreeBar(left: Int, onRegister: () -> Unit, modifier: Modifier = Modifier) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                (if (left > 0) "You can read $left more circular${if (left == 1) "" else "s"} free." else "This was your last free circular.") +
                    " Register free to read every circular.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = onRegister) { Text("Register") }
        }
    }
}

/**
 * Shown instead of a circular once a visitor has read their free ones. It has no way into the circular: only
 * Register, Sign in, or back to the list.
 */
@Composable
fun RegisterWall(onRegister: () -> Unit, onSignIn: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Illustration(Icons.Outlined.Lock, size = 132.dp)
        Spacer(Modifier.height(20.dp))
        Text("Register free to keep reading", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold), textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            "You have read ${AppModel.FREE_LIMIT} circulars free. Register to read every circular. It takes 20 seconds.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "You get the summary, what has changed, the requirements and the key dates, each linked to the page it comes from.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onRegister, Modifier.fillMaxWidth().height(52.dp)) { Text("Register") }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onSignIn, Modifier.fillMaxWidth().height(52.dp)) { Text("Sign in") }
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onBack) { Text("Back to the circular list") }
    }
}
