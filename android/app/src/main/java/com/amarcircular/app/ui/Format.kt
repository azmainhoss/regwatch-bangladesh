package com.amarcircular.app.ui

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** "FEPD-1 Circular No. 45: Monitoring of ..." → "Monitoring of ...". */
fun shortTitle(title: String, reference: String?): String {
    val t = title.trim()
    if (reference != null && t.startsWith(reference)) return t.removePrefix(reference).trimStart(':', ' ', '-').ifBlank { t }
    val i = t.indexOf(": ")
    return if (i in 1..60) t.substring(i + 2).ifBlank { t } else t
}

/** "FEPD-1 Circular No. 45" → "FEPD-1 · 45". Keeps the number readers search by, drops the boilerplate. */
fun shortRef(reference: String?, dept: String?): String {
    if (reference.isNullOrBlank()) return dept ?: ""
    val m = Regex("""^(.*?)\s+(Circular Letter|Circular|Order|Notification|Guideline[s]?|Letter|Notice|Master Circular)\s*(No\.?)?\s*(.*)$""", RegexOption.IGNORE_CASE)
        .find(reference) ?: return reference
    val (who, kind, _, num) = m.destructured
    val k = when (kind.lowercase()) { "circular letter" -> "CL"; "circular" -> ""; else -> kind }
    return listOf(who, k, num).filter { it.isNotBlank() }.joinToString(" ").trim()
}

private val dayMonth = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val full = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

fun niceDate(iso: String): String = runCatching {
    val d = LocalDate.parse(iso.take(10))
    val days = ChronoUnit.DAYS.between(d, LocalDate.now())
    when {
        days == 0L -> "Today"
        days == 1L -> "Yesterday"
        days in 2..6 -> "${days}d ago"
        d.year == LocalDate.now().year -> d.format(dayMonth)
        else -> d.format(full)
    }
}.getOrDefault(iso)

/** "Due 15 Mar" this year, "Due 15 Mar 2027" later; null for a date already past or unreadable. */
fun dueLabel(iso: String?): String? = runCatching {
    val d = LocalDate.parse(iso!!.take(10))
    if (d.isBefore(LocalDate.now())) null else "Due " + d.format(if (d.year == LocalDate.now().year) dayMonth else full)
}.getOrNull()

fun fullDate(iso: String): String = runCatching { LocalDate.parse(iso.take(10)).format(full) }.getOrDefault(iso)

fun isFresh(createdAt: String?): Boolean = runCatching {
    ChronoUnit.HOURS.between(java.time.LocalDateTime.parse(createdAt!!.take(19)), java.time.LocalDateTime.now(java.time.ZoneOffset.UTC)) < 36
}.getOrDefault(false)

/** AUTHORIZED_DEALER → Authorised dealers (the words the web app uses). */
fun audienceName(code: String): String = when (code.uppercase()) {
    "AUTHORIZED_DEALER" -> "Authorised dealers"
    "SCHEDULED_BANK", "ALL_SCHEDULED_BANKS", "BANK" -> "Scheduled banks"
    "ISLAMIC_BANK" -> "Islamic banks"
    "NBFI", "FINANCE_COMPANY" -> "Finance companies (NBFIs)"
    "MFS", "MFS_PROVIDER", "MFS_PSP", "PSP" -> "MFS / payment providers"
    "MONEY_CHANGER" -> "Money changers"
    "STATE_OWNED_BANK" -> "State-owned banks"
    "SPECIALIZED_BANK" -> "Specialised banks"
    "FOREIGN_BANK" -> "Foreign banks"
    else -> code.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
}

private val isoDay = Regex("""\b(\d{4}-\d{2}-\d{2})\b""")

/** "2026-12-03" inside point text reads as "3 Dec 2026". */
fun readableDates(text: String): String = isoDay.replace(text) { fullDate(it.value) }

/** Splits "Do this: details" into a bold heading and the rest. */
fun splitHeading(text: String): Pair<String?, String> {
    val i = text.indexOf(": ")
    return if (i in 4..90 && !text.substring(0, i).contains(". ")) text.substring(0, i) to text.substring(i + 2) else null to text
}
