package com.amarcircular.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.amarcircular.app.R
import com.amarcircular.app.data.Doc
import com.amarcircular.app.ui.BrandGold
import com.amarcircular.app.ui.LocalStatus
import com.amarcircular.app.ui.deptLook
import com.amarcircular.app.ui.dueLabel
import com.amarcircular.app.ui.isFresh
import com.amarcircular.app.ui.niceDate
import com.amarcircular.app.ui.shortRef
import com.amarcircular.app.ui.shortTitle

/** The department's icon on its own tinted disc. */
@Composable
fun DeptBadge(code: String?, size: Dp = 44.dp) {
    val look = deptLook(code)
    Box(
        Modifier.size(size).clip(CircleShape).background(look.hue.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(look.icon, contentDescription = look.name, tint = tintFor(look.hue), modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
private fun tintFor(hue: Color): Color {
    val dark = MaterialTheme.colorScheme.surface.luminanceApprox() < 0.5f
    return if (dark) lerpToWhite(hue, 0.45f) else hue
}

private fun Color.luminanceApprox() = 0.2126f * red + 0.7152f * green + 0.0722f * blue
private fun lerpToWhite(c: Color, t: Float) = Color(c.red + (1 - c.red) * t, c.green + (1 - c.green) * t, c.blue + (1 - c.blue) * t)

/** In force / amended / replaced / repealed, as an icon with a colour. Null when nothing unusual. */
data class ForceLook(val icon: ImageVector, val color: Color, val label: String)

@Composable
fun forceLook(status: String?): ForceLook? {
    val s = LocalStatus.current
    return when (status) {
        "AMENDED", "PARTIALLY_AMENDED" -> ForceLook(Icons.Outlined.EditNote, s.warn, "Amended")
        "REPLACED", "SUPERSEDED" -> ForceLook(Icons.Outlined.SwapHoriz, s.warn, "Replaced")
        "REPEALED", "WITHDRAWN", "EXPIRED", "ENDED" -> ForceLook(Icons.Outlined.Block, s.bad, if (status == "ENDED" || status == "EXPIRED") "Ended" else "Repealed")
        else -> null
    }
}

fun isReady(status: String) = status == "PUBLISHED_MACHINE_VERIFIED" || status == "PUBLISHED_HUMAN_REVIEWED"

@Composable
fun ReadyMark(publicationStatus: String, size: Dp = 18.dp) {
    if (isReady(publicationStatus)) {
        Icon(Icons.Filled.CheckCircle, "Ready", tint = LocalStatus.current.ok, modifier = Modifier.size(size))
    } else if (publicationStatus == "PUBLISHED_MACHINE_PROCESSED") {
        Icon(Icons.Outlined.HourglassTop, "Analysing", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(size))
    }
}

/** One circular in a list: department icon, plain title, short number and date, and status marks. */
@Composable
fun DocRow(doc: Doc, forYou: Boolean = false, due: String? = null, onClick: () -> Unit) {
    val force = forceLook(doc.in_force_status)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box {
            DeptBadge(doc.department_code)
            if (isFresh(doc.created_at)) {
                Box(Modifier.align(Alignment.TopEnd).offset(x = 2.dp, y = (-2).dp).size(12.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface).padding(2.dp).clip(CircleShape).background(BrandGold)
                    .semantics { contentDescription = "New" })
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                shortTitle(doc.title, doc.reference_number),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = if (force != null) Modifier.alpha(0.72f) else Modifier,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    shortRef(doc.reference_number, doc.department_code) +
                        (if (doc.publication_date.isNotBlank()) "  ·  " + niceDate(doc.publication_date) else ""),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                )
                dueLabel(due)?.let { label ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Event, null, tint = LocalStatus.current.warn, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = LocalStatus.current.warn, maxLines = 1)
                    }
                }
                if (forYou) Icon(Icons.Filled.Star, "For you", tint = LocalStatus.current.forYou, modifier = Modifier.size(15.dp))
                force?.let { Icon(it.icon, it.label, tint = it.color, modifier = Modifier.size(16.dp)) }
                ReadyMark(doc.publication_status, 15.dp)
            }
        }
    }
}

/** Kinds of empty, waiting and error pictures, all built on the Amar Circular mark. */
@Composable
fun Illustration(accent: ImageVector?, modifier: Modifier = Modifier, size: Dp = 168.dp) {
    val ring = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
    val ring2 = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(ring2, radius = this.size.minDimension / 2)
            drawCircle(ring, radius = this.size.minDimension / 2.9f)
            drawCircle(ring, radius = this.size.minDimension / 2.05f, style = Stroke(width = 1.5f.dp.toPx()))
            drawCircle(BrandGold, radius = 4.dp.toPx(), center = Offset(this.size.width * 0.14f, this.size.height * 0.30f))
        }
        Image(painterResource(R.drawable.brand_mark), null, Modifier.size(size * 0.56f))
        if (accent != null) {
            Surface(
                shape = CircleShape, color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-size * 0.14f), y = (-size * 0.14f)).size(size * 0.3f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(accent, null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(size * 0.16f))
                }
            }
        }
    }
}

@Composable
fun EmptyState(
    accent: ImageVector?, title: String, body: String? = null,
    action: String? = null, onAction: (() -> Unit)? = null, modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Illustration(accent)
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (body != null) {
            Spacer(Modifier.height(6.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        if (action != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            FilledTonalButton(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) =
    EmptyState(Icons.Outlined.WifiOff, "Couldn't load", message, "Try again", onRetry, modifier)

/** A feature the reader's plan does not include (HTTP 402): a lock and a way to see the plans, not an error. */
@Composable
fun LockedState(message: String, modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    EmptyState(
        Icons.Outlined.Lock, "Part of Pro", message.substringBefore(" See amarcircular.com"), "See plans",
        { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(com.amarcircular.app.BuildConfig.WEB_BASE + "/plans"))) },
        modifier,
    )
}

/** Placeholder rows while the list loads. */
@Composable
fun SkeletonRows(n: Int = 7) {
    val t = rememberInfiniteTransition(label = "sk")
    val a by t.animateFloat(0.35f, 0.7f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a")
    val c = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    Column(Modifier.alpha(a)) {
        repeat(n) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(c))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Box(Modifier.fillMaxWidth(0.9f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(c))
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth(0.45f).height(10.dp).clip(RoundedCornerShape(4.dp)).background(c))
                }
            }
        }
    }
}
