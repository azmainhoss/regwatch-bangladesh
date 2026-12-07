package com.amarcircular.app.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class Version(val id: String, val page_count: Int? = null)

/** A circular as the feed and search return it. */
@Serializable
data class Doc(
    val id: String,
    val reference_number: String? = null,
    val title: String = "",
    val title_bn: String? = null,
    val document_type: String = "",
    val publication_date: String = "",
    val publication_status: String = "",
    val in_force_status: String? = null,
    val in_force_by_reference: String? = null,
    val department_code: String? = null,
    val current_version_id: String? = null,
    val topics: List<String> = emptyList(),
    val created_at: String? = null,
    val source_url: String? = null,
    val versions: List<Version> = emptyList(),
)

@Serializable data class FeedPage(val total: Int = 0, val items: List<Doc> = emptyList())
@Serializable data class Choice(val code: String, val label: String = "", val count: Int = 0)

@Serializable
data class FeedCounts(
    val today: Int = 0,
    val week: Int = 0,
    val month: Int = 0,
    val read_later: Int = 0,
    val library: Int = 0,
    val departments: List<Choice> = emptyList(),
    val topics: List<Choice> = emptyList(),
)

@Serializable data class PathEntry(val path: String, val lastmod: String? = null)
@Serializable data class Point(val text: String, val page: Int? = null, val verified: Boolean = false)

/** The reader payload: summary, requirements, dates, who it applies to, with the page each point comes from. */
@Serializable
data class Circular(
    val id: String,
    val path: String = "",
    val reference_number: String? = null,
    val title: String = "",
    val title_bn: String? = null,
    val department: String? = null,
    val publication_date: String = "",
    val status_label: String? = null,
    val summary: List<Point> = emptyList(),
    val changes: List<Point> = emptyList(),
    val requirements: List<Point> = emptyList(),
    val dates: List<Point> = emptyList(),
    val applies_to: List<Point> = emptyList(),
    val exemptions: List<Point> = emptyList(),
    val pages: Int? = null,
    val source_url: String? = null,
)

@Serializable
data class DocRef(
    val id: String,
    val reference_number: String? = null,
    val title: String = "",
    val publication_date: String = "",
    val current_version_id: String? = null,
    val in_force_status: String? = null,
)

@Serializable
data class TimelineItem(
    val document: DocRef,
    val is_selected: Boolean = false,
    val is_current: Boolean = false,
    val changes: List<JsonElement> = emptyList(),
)

@Serializable
data class Timeline(
    val document_id: String = "",
    val in_force_status: String? = null,
    val in_force_by: DocRef? = null,
    val items: List<TimelineItem> = emptyList(),
)

@Serializable
data class Snippet(val page_number: Int = 0, val text: String = "", val matches: List<List<Int>> = emptyList())

@Serializable
data class SearchHit(
    val document_id: String,
    val reference_number: String? = null,
    val title: String = "",
    val publication_date: String = "",
    val publication_status: String = "",
    val department_code: String? = null,
    val snippets: List<Snippet> = emptyList(),
)

@Serializable data class SearchResponse(val total: Int = 0, val results: List<SearchHit> = emptyList())

@Serializable
data class Citation(
    val document_title: String = "",
    val reference_number: String? = null,
    val page_number: Int = 0,
    val verbatim_excerpt: String = "",
    val document_id: String? = null,
)

@Serializable
data class Answer(
    val query: String = "",
    val answer: String = "",
    val is_grounded: Boolean = false,
    val citations: List<Citation> = emptyList(),
    val caveats: List<String> = emptyList(),
)

@Serializable data class User(val id: String, val email: String = "", val full_name: String? = null, val phone_number: String? = null)
@Serializable data class TokenResponse(val access_token: String, val expires_in_seconds: Long = 0, val user: User)

@Serializable data class Kind(val code: String, val label: String = "", val bank: Boolean = false)

@Serializable
data class AudienceMe(
    val institution_type: String? = null,
    val institution_label: String? = null,
    val has_ad: Boolean? = null,
    val kinds: List<Kind> = emptyList(),
)

@Serializable
data class Flag(val for_you: Boolean = false, val reason: String = "", val mark: Int = 0, val applies_to: List<String> = emptyList())

@Serializable
data class SavedList(val id: String, val name: String = "", val kind: String = "", val document_ids: List<String> = emptyList())

/** One of this year's circulars on the website's applies grid: who it is addressed to and its latest dated deadline. */
@Serializable
data class GridCircular(
    val id: String,
    val path: String? = null,
    val ref: String? = null,
    val title: String = "",
    val published: String? = null,
    val ents: List<String> = emptyList(),
    val mand: Int = 0,
    val deadline: String? = null,
)

@Serializable data class GridOut(val year: Int = 0, val library: Int = 0, val circulars: List<GridCircular> = emptyList())
