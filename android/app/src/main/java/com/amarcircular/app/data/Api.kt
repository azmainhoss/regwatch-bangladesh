package com.amarcircular.app.data

import com.amarcircular.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiError(val status: Int, message: String) : Exception(message)

/** The website's search filters (frontend/app/search). Department and regulator are never sent together. */
data class SearchFilters(
    val regulator: String? = null, val department: String? = null, val `when`: String? = null,
    val docType: String? = null, val status: String? = null, val sort: String = "relevance",
) {
    fun dateFrom(): String? {
        val now = java.time.LocalDate.now()
        return when (`when`) {
            "30d" -> now.minusDays(30); "12m" -> now.minusYears(1); "3y" -> now.minusYears(3)
            "year" -> now.withDayOfYear(1); else -> null
        }?.toString()
    }
    val active: Int get() = listOfNotNull(regulator ?: department, `when`, docType, status).size + if (sort != "relevance") 1 else 0
}

val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; explicitNulls = false }

/** The backend at amarcircular.com/api/v1. Every call runs off the main thread and throws [ApiError] on failure. */
class Api(private val token: () -> String?) {
    val base: String = BuildConfig.API_BASE.trimEnd('/')

    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val b = chain.request().newBuilder().header("User-Agent", "AmarCircular-Android/${BuildConfig.VERSION_NAME}")
            token()?.let { if (chain.request().url.toString().startsWith(base)) b.header("Authorization", "Bearer $it") }
            chain.proceed(b.build())
        }
        .build()

    private val jsonType = "application/json".toMediaType()

    fun url(path: String, query: Map<String, Any?> = emptyMap()): String {
        val u = "$base$path".toHttpUrl().newBuilder()
        query.forEach { (k, v) -> if (v != null && v.toString().isNotEmpty()) u.addQueryParameter(k, v.toString()) }
        return u.build().toString()
    }

    private suspend fun call(method: String, path: String, query: Map<String, Any?> = emptyMap(), body: JsonObject? = null): String =
        withContext(Dispatchers.IO) {
            val rb = body?.toString()?.toRequestBody(jsonType)
                ?: if (method == "PUT" || method == "POST") "".toRequestBody(jsonType) else null
            val req = Request.Builder().url(url(path, query)).method(method, rb).build()
            try {
                http.newCall(req).execute().use { res ->
                    val text = res.body?.string().orEmpty()
                    if (!res.isSuccessful) throw ApiError(res.code, readDetail(text) ?: defaultMessage(res.code))
                    text
                }
            } catch (e: IOException) {
                throw ApiError(0, "No connection. Check your internet and try again.")
            }
        }

    private fun defaultMessage(code: Int) = when (code) {
        401 -> "Please sign in."
        404 -> "Not found."
        429 -> "Too many tries. Wait a minute and try again."
        in 500..599 -> "The server is busy. Try again shortly."
        else -> "Something went wrong ($code)."
    }

    private fun readDetail(text: String): String? = runCatching {
        val d = json.parseToJsonElement(text).jsonObject["detail"] ?: return null
        (d as? JsonPrimitive)?.contentOrNull
            ?: d.jsonArray.joinToString("; ") { it.jsonObject["msg"]?.jsonPrimitive?.contentOrNull.orEmpty() }
    }.getOrNull()

    private suspend inline fun <reified T> get(path: String, query: Map<String, Any?> = emptyMap()): T =
        json.decodeFromString(call("GET", path, query))

    suspend fun feed(
        period: String? = null, department: String? = null, forYou: Boolean = false,
        saved: String? = null, limit: Int = 30, offset: Int = 0, topic: String? = null,
        regulator: String? = null, listId: String? = null,
    ): FeedPage = get(
        "/feed",
        mapOf("period" to period, "department" to department, "topic" to topic, "for_you" to if (forYou) "true" else null,
            "saved" to saved, "limit" to limit, "offset" to offset, "regulator" to regulator, "list_id" to listId),
    )

    suspend fun counts(regulator: String? = null): FeedCounts = get("/feed/counts", mapOf("regulator" to regulator))
    /** This year's circulars with who they apply to and their latest deadline (the website's home grid). */
    suspend fun grid(): GridOut = get("/public/grid")
    suspend fun pathOf(id: String): PathEntry = get("/public/circulars/by-id/$id")
    /** [path] is the web address, "/circular/<dept>/<slug>"; the API serves it at /public/circulars/<dept>/<slug>. */
    suspend fun circularAt(path: String): Circular = get("/public/circulars/" + path.removePrefix("/").removePrefix("circular/"))
    suspend fun circular(id: String): Circular = circularAt(pathOf(id).path)
    suspend fun timeline(id: String): Timeline = get("/relationships/document/$id/timeline")
    suspend fun document(id: String): Doc = get("/documents/$id")

    suspend fun search(q: String, offset: Int = 0, f: SearchFilters = SearchFilters()): SearchResponse =
        get("/documents/search", mapOf("q" to q, "sort" to f.sort, "limit" to 30, "offset" to offset,
            "department" to f.department, "regulator" to f.regulator, "date_from" to f.dateFrom(),
            "doc_type" to f.docType, "status" to f.status))

    /** The page lines that match a question, found at once while the written answer is prepared. */
    suspend fun matches(q: String, documentId: String?): Matches = json.decodeFromString(
        call("POST", "/research/matches", body = buildJsonObject {
            put("query", q); documentId?.let { put("document_id", it) }
        }),
    )

    suspend fun ask(q: String, documentId: String?): Answer = json.decodeFromString(
        call("POST", "/research/query", body = buildJsonObject {
            put("query", q); documentId?.let { put("document_id", it) }
        }),
    )

    suspend fun login(email: String, password: String): TokenResponse = json.decodeFromString(
        call("POST", "/auth/login", body = buildJsonObject { put("email", email); put("password", password) }),
    )

    /** Step 1 of sign-up: the account is made from email and password alone (name and details come later). */
    suspend fun register(email: String, password: String): TokenResponse = json.decodeFromString(
        call("POST", "/auth/quick-register", body = buildJsonObject {
            put("email", email); put("password", password)
        }),
    )

    /** Sign-up step 2, or "Finish your details" later: only the fields filled in are sent. */
    suspend fun updateProfile(name: String?, phone: String?, company: String?, designation: String?): User = json.decodeFromString(
        call("PATCH", "/auth/me/profile", body = buildJsonObject {
            name?.takeIf { it.isNotBlank() }?.let { put("full_name", it) }
            phone?.takeIf { it.isNotBlank() }?.let { put("phone_number", it) }
            company?.takeIf { it.isNotBlank() }?.let { put("company", it) }
            designation?.takeIf { it.isNotBlank() }?.let { put("designation", it) }
        }),
    )

    suspend fun resetPassword(email: String) {
        call("POST", "/auth/password-reset/request", body = buildJsonObject { put("email", email) })
    }

    suspend fun me(): User = get("/auth/me")
    suspend fun audience(): AudienceMe = get("/audience/me")
    suspend fun kinds(): List<Kind> = get("/audience/kinds")

    suspend fun setInstitution(code: String?, hasAd: Boolean?): AudienceMe = json.decodeFromString(
        call("PUT", "/audience/me/profile", body = buildJsonObject {
            put("institution_type", code); put("has_ad", hasAd)
        }),
    )

    suspend fun flags(ids: List<String>): Map<String, Flag> =
        if (ids.isEmpty()) emptyMap() else get("/audience/flags", mapOf("ids" to ids.joinToString(",")))

    suspend fun mark(id: String, value: Int): Flag = json.decodeFromString(
        call("PUT", "/audience/marks/$id", body = buildJsonObject { put("value", value) }),
    )

    suspend fun lists(): List<SavedList> = get("/me/lists")

    suspend fun setInList(listId: String, docId: String, inList: Boolean): List<SavedList> =
        json.decodeFromString(call(if (inList) "PUT" else "DELETE", "/me/lists/$listId/items/$docId"))

    suspend fun createList(name: String): List<SavedList> =
        json.decodeFromString(call("POST", "/me/lists", body = buildJsonObject { put("name", name) }))
    suspend fun renameList(id: String, name: String): List<SavedList> =
        json.decodeFromString(call("PATCH", "/me/lists/$id", body = buildJsonObject { put("name", name) }))
    suspend fun deleteList(id: String): List<SavedList> = json.decodeFromString(call("DELETE", "/me/lists/$id"))

    // ------------------------------------------------------------------------------------------ links and compare
    suspend fun linkStatus(id: String): LinkStatus = get("/relationships/document/$id/status")
    suspend fun series(id: String): Series = get("/relationships/document/$id/series")
    suspend fun compare(left: String, right: String): CompareResult = get("/documents/compare", mapOf("left" to left, "right" to right))

    // ------------------------------------------------------------------------------------------ share
    suspend fun team(): List<TeamMember> = get("/share/team")
    suspend fun email(docId: String, to: List<String>, note: String?, attachPdf: Boolean): SendResult = json.decodeFromString(
        call("POST", "/share/email", body = buildJsonObject {
            put("document_id", docId); put("to", kotlinx.serialization.json.JsonArray(to.map { JsonPrimitive(it) }))
            note?.takeIf { it.isNotBlank() }?.let { put("note", it) }; put("attach_pdf", attachPdf)
        }),
    )
    suspend fun assign(docId: String, userIds: List<String>, note: String?, due: String?): AssignResult = json.decodeFromString(
        call("POST", "/share/assign", body = buildJsonObject {
            put("document_id", docId); put("assignee_user_ids", kotlinx.serialization.json.JsonArray(userIds.map { JsonPrimitive(it) }))
            note?.takeIf { it.isNotBlank() }?.let { put("note", it) }; due?.let { put("due_date", it) }; put("send_email", true)
        }),
    )
    suspend fun assignments(scope: String = "all"): List<Assignment> = get("/share/assignments", mapOf("scope" to scope))
    suspend fun setAssignment(id: String, status: String): Assignment = json.decodeFromString(
        call("PATCH", "/share/assignments/$id", body = buildJsonObject { put("status", status) }),
    )

    // ------------------------------------------------------------------------------------------ alerts and audience
    suspend fun alertPrefs(): AlertPrefs = get("/alerts/preferences")
    suspend fun saveAlertPrefs(p: AlertPrefs): AlertPrefs = json.decodeFromString(
        call("PUT", "/alerts/preferences", body = buildJsonObject {
            put("channels", buildJsonObject { p.channels.forEach { (k, v) -> put(k, buildJsonObject { put("in_app", v.in_app); put("email", v.email) }) } })
            put("email_enabled", p.email_enabled)
            put("library_department_codes", kotlinx.serialization.json.JsonArray(p.library_department_codes.map { JsonPrimitive(it) }))
            put("library_document_types", kotlinx.serialization.json.JsonArray(p.library_document_types.map { JsonPrimitive(it) }))
            put("library_keywords", kotlinx.serialization.json.JsonArray(p.library_keywords.map { JsonPrimitive(it) }))
            p.lock_version?.let { put("lock_version", it) }
        }),
    )
    suspend fun alertSummary(): AlertSummary = get("/alerts/summary")
    suspend fun alerts(before: String? = null, unread: Boolean = false): AlertPage =
        get("/alerts", mapOf("before" to before, "filter" to if (unread) "unread" else "all", "limit" to 30))
    suspend fun markAlert(id: String, read: Boolean): AlertMarked =
        json.decodeFromString(call("POST", "/alerts/$id/" + if (read) "read" else "unread"))
    suspend fun readAll(upTo: String): AlertMarked =
        json.decodeFromString(call("POST", "/alerts/read-all", body = buildJsonObject { put("up_to", upTo) }))
    suspend fun setRegulators(codes: List<String>): AudienceMe = json.decodeFromString(
        call("PUT", "/audience/me/regulators", body = buildJsonObject {
            put("regulators", kotlinx.serialization.json.JsonArray(codes.map { JsonPrimitive(it) }))
        }),
    )
    suspend fun setInterest(tag: String, muted: Boolean): AudienceMe = json.decodeFromString(
        call("PUT", "/audience/me/interests", body = buildJsonObject { put("tag", tag); put("muted", muted) }),
    )

    // ------------------------------------------------------------------------------------------ workspace
    private fun o(org: String) = "/organizations/$org"
    private fun c(org: String) = "/organizations/$org/compliance"
    suspend fun myOrgs(): List<MyOrg> = get("/organizations/mine")
    suspend fun createOrg(name: String): MyOrg = json.decodeFromString(
        call("POST", "/organizations", body = buildJsonObject { put("name", name); put("entity_type", "COMMERCIAL_BANK") }),
    )
    suspend fun meInOrg(org: String): MeInOrg = get(o(org) + "/me")
    suspend fun members(org: String): List<Member> = get(o(org) + "/members")
    suspend fun addMember(org: String, email: String, role: String = "ANALYST"): Member = json.decodeFromString(
        call("POST", o(org) + "/members/by-email", body = buildJsonObject { put("email", email); put("role", role) }),
    )
    suspend fun orgDepts(org: String): List<OrgDept> = get(o(org) + "/departments")
    suspend fun registers(org: String): List<Register> = get(c(org) + "/registers")
    suspend fun createRegister(org: String, title: String): Register = json.decodeFromString(
        call("POST", c(org) + "/registers", body = buildJsonObject { put("title", title) }),
    )
    suspend fun addToRegister(org: String, registerId: String, docId: String): String =
        call("POST", c(org) + "/registers/$registerId/items/from-document", body = buildJsonObject { put("document_id", docId) })
    suspend fun registerFromDoc(org: String, docId: String): String =
        call("POST", c(org) + "/registers/from-document", body = buildJsonObject { put("document_id", docId) })
    suspend fun items(org: String, registerId: String? = null): ItemPage =
        get(c(org) + "/items", mapOf("register_id" to registerId, "limit" to 500))
    suspend fun item(org: String, id: String): ItemDetail = get(c(org) + "/items/$id")
    suspend fun moveItem(org: String, id: String, to: String, reason: String?, lock: Int?): String =
        call("POST", c(org) + "/items/$id/status", body = buildJsonObject {
            put("to", to); reason?.takeIf { it.isNotBlank() }?.let { put("reason", it) }; lock?.let { put("lock_version", it) }
        })
    suspend fun saveNotes(org: String, id: String, notes: String, lock: Int?): Item = json.decodeFromString(
        call("PATCH", c(org) + "/items/$id", body = buildJsonObject { put("notes", notes); lock?.let { put("lock_version", it) } }),
    )
    suspend fun signOff(org: String, id: String, approve: Boolean, comments: String): String =
        call("POST", c(org) + "/items/$id/signoff", body = buildJsonObject {
            put("decision", if (approve) "APPROVED" else "REJECTED"); put("comments", comments)
        })
    suspend fun tasks(org: String, assignee: String? = null, status: String? = null, itemId: String? = null): TaskPage =
        get(c(org) + "/tasks", mapOf("assignee" to assignee, "status" to status, "item_id" to itemId, "limit" to 500))
    suspend fun createTask(org: String, itemId: String, title: String, due: String, assignee: String?): String =
        call("POST", c(org) + "/tasks", body = buildJsonObject {
            put("compliance_item_id", itemId); put("title", title); put("due_date", due); put("priority", "MEDIUM")
            assignee?.let { put("assigned_to_user_id", it) }
        })
    suspend fun setTaskStatus(org: String, id: String, status: String, lock: Int?): String =
        call("PATCH", c(org) + "/tasks/$id", body = buildJsonObject { put("status", status); lock?.let { put("lock_version", it) } })
    suspend fun reviewTask(org: String, id: String, decision: String, comments: String): String =
        call("POST", c(org) + "/tasks/$id/reviews", body = buildJsonObject { put("decision", decision); put("comments", comments) })
    suspend fun uploadEvidence(org: String, taskId: String, name: String, mime: String, bytes: ByteArray, notes: String?): String =
        withContext(Dispatchers.IO) {
            val body = okhttp3.MultipartBody.Builder().setType(okhttp3.MultipartBody.FORM)
                .addFormDataPart("file", name, bytes.toRequestBody(mime.toMediaType()))
                .apply { notes?.takeIf { it.isNotBlank() }?.let { addFormDataPart("notes", it) } }
                .build()
            val req = Request.Builder().url(url(c(org) + "/tasks/$taskId/evidence")).post(body).build()
            try {
                http.newCall(req).execute().use { res ->
                    val text = res.body?.string().orEmpty()
                    if (!res.isSuccessful) throw ApiError(res.code, readDetail(text) ?: defaultMessage(res.code))
                    text
                }
            } catch (e: IOException) { throw ApiError(0, "No connection. Check your internet and try again.") }
        }
    suspend fun audit(org: String, before: String? = null): AuditPage = get(c(org) + "/audit", mapOf("before" to before, "limit" to 100))
    suspend fun report(org: String): Report = get(c(org) + "/report", mapOf("format" to "json"))

    fun pageImage(docId: String, versionId: String, page: Int, dpi: Int = 150) =
        url("/documents/$docId/versions/$versionId/pages/$page/image", mapOf("dpi" to dpi))

    fun pdf(docId: String) = url("/documents/$docId/pdf")
}
