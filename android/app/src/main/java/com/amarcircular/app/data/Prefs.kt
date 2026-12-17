package com.amarcircular.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("amar")

data class Settings(
    val token: String? = null,
    val name: String? = null,
    val email: String? = null,
    val alerts: Boolean = true,
    val alertsForYouOnly: Boolean = false,
    val theme: String = "system",
    val onboarded: Boolean = false,
    /** How often each topic was opened on this phone, for the quick topics row. */
    val topicHits: Map<String, Int> = emptyMap(),
    /** Circulars opened in full without an account on this phone (the free ones; see AppModel.FREE_LIMIT). */
    val freeViews: Set<String> = emptySet(),
    /** What's new items the reader has read or closed (the website's growth feed / seen). */
    val newsRead: Set<String> = emptySet(),
    /** How many times the app has been opened; no news popup on the very first one. */
    val launches: Int = 0,
)

/** What the app remembers on the phone: the sign-in, alert choices, theme, and the newest circular already seen. */
class Prefs(private val context: Context) {
    private object K {
        val token = stringPreferencesKey("token")
        val name = stringPreferencesKey("name")
        val email = stringPreferencesKey("email")
        val alerts = booleanPreferencesKey("alerts")
        val forYou = booleanPreferencesKey("alerts_for_you")
        val theme = stringPreferencesKey("theme")
        val onboarded = booleanPreferencesKey("onboarded")
        val lastSeen = stringPreferencesKey("last_seen_created")
        val topicHits = stringPreferencesKey("topic_hits")
        val freeViews = stringSetPreferencesKey("free_views_v1")
        val newsRead = stringSetPreferencesKey("news_read")
        val launches = androidx.datastore.preferences.core.intPreferencesKey("launches")
    }

    val settings: Flow<Settings> = context.store.data.map { p: Preferences ->
        Settings(
            token = p[K.token], name = p[K.name], email = p[K.email],
            alerts = p[K.alerts] ?: true, alertsForYouOnly = p[K.forYou] ?: false,
            theme = p[K.theme] ?: "system", onboarded = p[K.onboarded] ?: false,
            topicHits = readHits(p[K.topicHits]),
            freeViews = p[K.freeViews] ?: emptySet(),
            newsRead = p[K.newsRead] ?: emptySet(),
            launches = p[K.launches] ?: 0,
        )
    }

    suspend fun current(): Settings = settings.first()

    suspend fun signIn(t: TokenResponse) = context.store.edit {
        it[K.token] = t.access_token
        it[K.email] = t.user.email
        t.user.full_name?.takeIf { n -> n.isNotBlank() }?.let { n -> it[K.name] = n }
    }

    suspend fun setName(n: String) = context.store.edit { it[K.name] = n }

    /** Counts a circular opened without an account. Re-opening one already counted is free; nothing past the limit. */
    suspend fun countFreeView(id: String, limit: Int) = context.store.edit { p ->
        val ids = p[K.freeViews] ?: emptySet()
        if (id !in ids && ids.size < limit) p[K.freeViews] = ids + id
    }

    suspend fun signOut() = context.store.edit { it.remove(K.token); it.remove(K.name); it.remove(K.email) }
    suspend fun setAlerts(on: Boolean) = context.store.edit { it[K.alerts] = on }
    suspend fun setAlertsForYou(on: Boolean) = context.store.edit { it[K.forYou] = on }
    suspend fun setTheme(t: String) = context.store.edit { it[K.theme] = t }
    suspend fun setOnboarded() = context.store.edit { it[K.onboarded] = true }
    suspend fun noteTopics(codes: List<String>) {
        if (codes.isEmpty()) return
        context.store.edit { p ->
            val hits = readHits(p[K.topicHits]).toMutableMap()
            codes.filter { it != "OTHER" }.forEach { hits[it] = (hits[it] ?: 0) + 1 }
            p[K.topicHits] = hits.entries.joinToString(",") { "${it.key}:${it.value}" }
        }
    }

    private fun readHits(raw: String?): Map<String, Int> =
        raw.orEmpty().split(',').mapNotNull { e -> e.split(':').takeIf { it.size == 2 }?.let { (k, v) -> v.toIntOrNull()?.let { k to it } } }.toMap()

    suspend fun markNews(ids: Collection<String>) = context.store.edit { it[K.newsRead] = (it[K.newsRead] ?: emptySet()) + ids }
    suspend fun countLaunch() = context.store.edit { it[K.launches] = (it[K.launches] ?: 0) + 1 }

    suspend fun lastSeen(): String? = context.store.data.first()[K.lastSeen]
    suspend fun setLastSeen(v: String) = context.store.edit { it[K.lastSeen] = v }
}
