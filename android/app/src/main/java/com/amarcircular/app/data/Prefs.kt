package com.amarcircular.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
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
    }

    val settings: Flow<Settings> = context.store.data.map { p: Preferences ->
        Settings(
            token = p[K.token], name = p[K.name], email = p[K.email],
            alerts = p[K.alerts] ?: true, alertsForYouOnly = p[K.forYou] ?: false,
            theme = p[K.theme] ?: "system", onboarded = p[K.onboarded] ?: false,
        )
    }

    suspend fun current(): Settings = settings.first()

    suspend fun signIn(t: TokenResponse) = context.store.edit {
        it[K.token] = t.access_token
        it[K.email] = t.user.email
        t.user.full_name?.let { n -> it[K.name] = n }
    }

    suspend fun signOut() = context.store.edit { it.remove(K.token); it.remove(K.name); it.remove(K.email) }
    suspend fun setAlerts(on: Boolean) = context.store.edit { it[K.alerts] = on }
    suspend fun setAlertsForYou(on: Boolean) = context.store.edit { it[K.forYou] = on }
    suspend fun setTheme(t: String) = context.store.edit { it[K.theme] = t }
    suspend fun setOnboarded() = context.store.edit { it[K.onboarded] = true }
    suspend fun lastSeen(): String? = context.store.data.first()[K.lastSeen]
    suspend fun setLastSeen(v: String) = context.store.edit { it[K.lastSeen] = v }
}
