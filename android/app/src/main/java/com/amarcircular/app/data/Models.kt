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
    /** BB, BSEC or NBR; null is Bangladesh Bank (as on the website). */
    val issuer_code: String? = null,
    val issuer_name: String? = null,
    val in_force_by_id: String? = null,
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
    val regulators: List<Choice> = emptyList(),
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
    val issuer_code: String? = null,
    val document_type: String = "",
    val current_version_id: String? = null,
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

@Serializable data class Matches(val query: String = "", val matches: List<Citation> = emptyList())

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
    val regulators: List<String> = emptyList(),
    val regulators_chosen: Boolean = false,
    val interests: List<Interest> = emptyList(),
    val not_interested: List<Interest> = emptyList(),
)

@Serializable data class Interest(val tag: String, val label: String = "", val weight: Int = 0)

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

// ---------------------------------------------------------------------------------------------- links and compare

@Serializable
data class LinkRead(
    val id: String,
    val relationship_type: String = "",
    val verification_status: String = "",
    val supporting_quote: String = "",
    val page_number: Int? = null,
    val source: DocRef? = null,
    val target: DocRef? = null,
    val target_reference_hint: String? = null,
)

@Serializable
data class LinkStatus(
    val document_id: String = "",
    val in_force_status: String? = null,
    val in_force_by: DocRef? = null,
    val current_version: DocRef? = null,
    val verified_incoming: List<LinkRead> = emptyList(),
    val outgoing: List<LinkRead> = emptyList(),
)

@Serializable data class SeriesRef(val id: String, val reference_number: String? = null, val year: Int? = null)
@Serializable
data class Series(val series: String? = null, val year: Int? = null, val ended: Boolean = false,
                  val previous: SeriesRef? = null, val next: SeriesRef? = null)

@Serializable
data class CompareSide(val version_id: String = "", val document_id: String = "", val reference_number: String? = null,
                       val title: String = "", val page_count: Int = 0, val pages_compared: Int = 0)
@Serializable data class CompareWord(val op: String = "equal", val text: String = "")
@Serializable
data class CompareOp(val op: String = "equal", val left_text: String? = null, val right_text: String? = null,
                     val left_page: Int? = null, val right_page: Int? = null, val words: List<CompareWord> = emptyList())
@Serializable data class CompareStats(val equal: Int = 0, val insert: Int = 0, val delete: Int = 0, val replace: Int = 0)
@Serializable
data class CompareResult(val left: CompareSide = CompareSide(), val right: CompareSide = CompareSide(), val truncated: Boolean = false,
                         val stats: CompareStats = CompareStats(), val ops: List<CompareOp> = emptyList())

// ---------------------------------------------------------------------------------------------- share

@Serializable
data class TeamMember(val user_id: String, val name: String = "", val email: String = "",
                      val organization_id: String = "", val organization_name: String = "")
@Serializable data class SendResult(val sent: Int = 0, val message: String = "")
@Serializable
data class Assignment(
    val id: String, val document_id: String = "", val reference_number: String? = null, val title: String = "",
    val publication_date: String? = null, val assigned_by_user_id: String = "", val assignee_user_id: String = "",
    val assigned_by_name: String = "", val assignee_name: String = "", val note: String? = null,
    val due_date: String? = null, val status: String = "OPEN", val created_at: String = "",
)
@Serializable
data class AssignResult(val created: Int = 0, val emailed: Int = 0, val email_off: Boolean = false,
                        val assignments: List<Assignment> = emptyList())

// ---------------------------------------------------------------------------------------------- alerts

@Serializable data class AlertChannel(val in_app: Boolean = true, val email: String = "OFF")
@Serializable data class AlertGroup(val id: String, val label: String = "", val description: String = "")
@Serializable data class CodeName(val code: String, val name: String = "")
@Serializable
data class AlertOptions(val groups: List<AlertGroup> = emptyList(), val department_codes: List<CodeName> = emptyList(),
                        val document_types: List<String> = emptyList())
@Serializable
data class AlertPrefs(
    val channels: Map<String, AlertChannel> = emptyMap(),
    val email_enabled: Boolean = true,
    val library_department_codes: List<String> = emptyList(),
    val library_document_types: List<String> = emptyList(),
    val library_keywords: List<String> = emptyList(),
    val lock_version: Int? = null,
    val email_configured: Boolean = true,
    val digest_time: String? = null,
    val options: AlertOptions = AlertOptions(),
)
@Serializable data class AlertDoc(val id: String, val reference_number: String? = null, val title: String = "")
@Serializable
data class AlertItem(
    val id: String, val kind: String = "", val group: String = "", val severity: String = "",
    val organization_name: String? = null, val title: String = "", val body: String = "", val detail: String? = null,
    val link: String = "", val document: AlertDoc? = null, val read_at: String? = null, val created_at: String = "",
)
@Serializable data class AlertPage(val alerts: List<AlertItem> = emptyList(), val next_before: String? = null, val unread_count: Int = 0)
@Serializable data class AlertSummary(val unread_count: Int = 0)
@Serializable data class AlertMarked(val unread_count: Int = 0)

// ---------------------------------------------------------------------------------------------- workspace

@Serializable data class MyOrg(val id: String, val name: String = "", val entity_type: String = "", val role: String = "")
@Serializable data class UserMini(val id: String, val full_name: String? = null, val email: String = "")
@Serializable
data class Permissions(
    val manage_members: Boolean = false, val manage_departments: Boolean = false, val manage_registers: Boolean = false,
    val add_items: Boolean = false, val edit_any_item: Boolean = false, val exempt_and_reopen: Boolean = false,
    val sign_off_items: Boolean = false, val review_tasks: Boolean = false, val view_audit_log: Boolean = false,
    val export_report: Boolean = false, val download_evidence: Boolean = false,
)
@Serializable
data class Member(val id: String, val organization_id: String = "", val user: UserMini = UserMini(""), val role: String = "",
                  val department_id: String? = null, val status: String = "")
@Serializable data class MeInOrg(val membership: Member, val permissions: Permissions = Permissions())
@Serializable
data class OrgDept(val id: String, val name: String = "", val head: UserMini? = null, val member_count: Int = 0,
                   val open_item_count: Int = 0)
@Serializable
data class ItemCounts(val total: Int = 0, val not_started: Int = 0, val in_progress: Int = 0, val evidence_submitted: Int = 0,
                      val compliant: Int = 0, val exempted: Int = 0, val overdue: Int = 0, val flagged: Int = 0)
@Serializable
data class Register(val id: String, val title: String = "", val description: String? = null, val is_active: Boolean = true,
                    val item_counts: ItemCounts = ItemCounts(), val source_document_ids: List<String> = emptyList())
@Serializable
data class ItemSource(val document_id: String? = null, val reference_number: String? = null, val title: String? = null,
                      val page_number: Int? = null, val quote: String? = null, val in_force_status: String? = null,
                      val is_withdrawn: Boolean = false)
@Serializable data class TaskCounts(val total: Int = 0, val open: Int = 0, val submitted: Int = 0, val approved: Int = 0, val overdue: Int = 0)
@Serializable
data class Item(
    val id: String, val register_id: String = "", val internal_code: String? = null, val obligation_title: String? = null,
    val requirement_description: String? = null, val obligation_type: String? = null,
    val regulatory_deadline: String? = null, val deadline_description: String? = null, val internal_deadline: String? = null,
    val effective_deadline: String? = null, val status: String = "", val display_status: String = "",
    val is_overdue: Boolean = false, val days_left: Int? = null, val department_id: String? = null,
    val assigned_lead: UserMini? = null, val notes: String? = null, val exemption_reason: String? = null,
    val submitted_for_signoff_by: UserMini? = null, val source: ItemSource = ItemSource(),
    val task_counts: TaskCounts = TaskCounts(), val evidence_count: Int = 0, val lock_version: Int? = null,
)
@Serializable data class ItemPage(val items: List<Item> = emptyList(), val total: Int = 0)
@Serializable
data class WTask(
    val id: String, val compliance_item_id: String = "", val title: String = "", val description: String? = null,
    val assigned_to_user_id: String? = null, val assigned_to: UserMini? = null, val due_date: String? = null,
    val priority: String = "MEDIUM", val status: String = "", val is_overdue: Boolean = false, val days_left: Int? = null,
    val evidence_count: Int = 0, val uploader_ids: List<String> = emptyList(), val lock_version: Int? = null,
)
@Serializable data class TaskPage(val tasks: List<WTask> = emptyList(), val total: Int = 0)
@Serializable
data class Evidence(val id: String, val task_id: String = "", val original_filename: String = "", val file_size_bytes: Long = 0,
                    val notes: String? = null, val submitted_by: UserMini? = null, val created_at: String = "",
                    val withdrawn_at: String? = null)
@Serializable
data class ItemDetail(val item: Item, val tasks: List<WTask> = emptyList(), val evidence: List<Evidence> = emptyList())
@Serializable
data class AuditEvent(val id: String, val action: String = "", val entity_type: String = "", val entity_id: String = "",
                      val actor: UserMini? = null, val created_at: String = "")
@Serializable data class AuditPage(val events: List<AuditEvent> = emptyList(), val next_before: String? = null)
@Serializable
data class ReportTotals(val total: Int = 0, val open: Int = 0, val not_started: Int = 0, val in_progress: Int = 0,
                        val overdue: Int = 0, val evidence_submitted: Int = 0, val compliant: Int = 0, val exempted: Int = 0,
                        val flagged: Int = 0)
@Serializable
data class DeptRow(val name: String = "", val total: Int = 0, val open: Int = 0, val overdue: Int = 0,
                   val evidence_submitted: Int = 0, val compliant: Int = 0, val exempted: Int = 0)
@Serializable
data class Report(val as_of: String = "", val totals: ReportTotals = ReportTotals(), val by_department: List<DeptRow> = emptyList(),
                  val overdue_items: List<Item> = emptyList(), val upcoming_items: List<Item> = emptyList())
