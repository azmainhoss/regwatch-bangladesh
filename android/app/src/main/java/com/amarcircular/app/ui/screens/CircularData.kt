package com.amarcircular.app.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.ChangeCircle
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.ui.graphics.vector.ImageVector
import com.amarcircular.app.data.Api
import com.amarcircular.app.data.ApiError
import com.amarcircular.app.data.Circular
import com.amarcircular.app.data.Doc
import com.amarcircular.app.data.Point
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** A circular's reader payload plus its document record (version and page count). Kept for the session. */
data class Loaded(val doc: Doc, val circular: Circular?)

object CircularCache {
    private val map = HashMap<String, Loaded>()

    suspend fun load(api: Api, id: String, fresh: Boolean = false): Loaded {
        if (!fresh) map[id]?.let { return it }
        return coroutineScope {
            val doc = async { api.document(id) }
            val circ = async { try { api.circular(id) } catch (e: ApiError) { if (e.status == 0) throw e else null } }
            Loaded(doc.await(), circ.await()).also { map[id] = it }
        }
    }
    fun peek(id: String) = map[id]
}

data class Section(val key: String, val label: String, val icon: ImageVector, val points: List<Point>? = null)

/** The parts of a circular, in reading order. Point sections with nothing in them are left out. */
fun sectionsOf(l: Loaded): List<Section> {
    val c = l.circular
    val out = mutableListOf<Section>()
    if (c != null) {
        if (c.summary.isNotEmpty()) out += Section("summary", "Gist", Icons.Outlined.Lightbulb, c.summary)
        if (c.requirements.isNotEmpty()) out += Section("requirements", "To do", Icons.Outlined.TaskAlt, c.requirements)
        if (c.dates.isNotEmpty()) out += Section("dates", "Dates", Icons.Outlined.Event, c.dates)
        if (c.applies_to.isNotEmpty()) out += Section("who", "Who", Icons.Outlined.Groups, c.applies_to)
        if (c.changes.isNotEmpty()) out += Section("changes", "Changes", Icons.Outlined.ChangeCircle, c.changes)
        if (c.exemptions.isNotEmpty()) out += Section("exemptions", "Exempt", Icons.Outlined.RemoveCircleOutline, c.exemptions)
    }
    out += Section("history", "History", Icons.Outlined.Timeline)
    if (pageCount(l) > 0) out += Section("pages", "Pages", Icons.Outlined.AutoStories)
    return out
}

fun pageCount(l: Loaded): Int =
    l.circular?.pages ?: l.doc.versions.firstOrNull { it.id == l.doc.current_version_id }?.page_count
    ?: l.doc.versions.firstOrNull()?.page_count ?: 0

fun versionId(l: Loaded): String? = l.doc.current_version_id ?: l.doc.versions.firstOrNull()?.id

/** The account feature a section needs when the reader is signed out, or null when it is open to visitors. */
fun lockedFeature(key: String): String? = when (key) {
    "dates" -> "dates"
    "pages" -> "source_pages"
    else -> null
}
