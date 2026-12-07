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
    ): FeedPage = get(
        "/feed",
        mapOf("period" to period, "department" to department, "topic" to topic, "for_you" to if (forYou) "true" else null,
            "saved" to saved, "limit" to limit, "offset" to offset),
    )

    suspend fun counts(): FeedCounts = get("/feed/counts")
    /** This year's circulars with who they apply to and their latest deadline (the website's home grid). */
    suspend fun grid(): GridOut = get("/public/grid")
    suspend fun pathOf(id: String): PathEntry = get("/public/circulars/by-id/$id")
    /** [path] is the web address, "/circular/<dept>/<slug>"; the API serves it at /public/circulars/<dept>/<slug>. */
    suspend fun circularAt(path: String): Circular = get("/public/circulars/" + path.removePrefix("/").removePrefix("circular/"))
    suspend fun circular(id: String): Circular = circularAt(pathOf(id).path)
    suspend fun timeline(id: String): Timeline = get("/relationships/document/$id/timeline")
    suspend fun document(id: String): Doc = get("/documents/$id")

    suspend fun search(q: String, offset: Int = 0): SearchResponse =
        get("/documents/search", mapOf("q" to q, "sort" to "newest", "limit" to 30, "offset" to offset))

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

    fun pageImage(docId: String, versionId: String, page: Int, dpi: Int = 150) =
        url("/documents/$docId/versions/$versionId/pages/$page/image", mapOf("dpi" to dpi))

    fun pdf(docId: String) = url("/documents/$docId/pdf")
}
