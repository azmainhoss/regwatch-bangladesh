package com.amarcircular.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amarcircular.app.AmarApp
import com.amarcircular.app.data.ApiError
import com.amarcircular.app.data.AudienceMe
import com.amarcircular.app.data.Settings
import com.amarcircular.app.data.TokenResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The signed-in reader, their institution type and their Read later list, shared by every screen. */
class AppModel : ViewModel() {
    private val app = AmarApp.instance
    val api = app.api
    val prefs = app.prefs

    val settings: StateFlow<Settings?> = prefs.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _audience = MutableStateFlow<AudienceMe?>(null)
    val audience = _audience.asStateFlow()

    private val _readLaterId = MutableStateFlow<String?>(null)
    private val _saved = MutableStateFlow<Set<String>>(emptySet())
    val saved = _saved.asStateFlow()

    /** Bumped when Saved should reload. */
    val savedVersion = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            prefs.settings.map { it.token }.distinctUntilChanged().collect { t ->
                app.token = t
                if (t != null) loadAccount() else { _audience.value = null; _saved.value = emptySet(); _readLaterId.value = null }
            }
        }
    }

    fun loadAccount() = viewModelScope.launch {
        try {
            _audience.value = api.audience()
            val rl = api.lists().firstOrNull { it.kind == "READ_LATER" }
            _readLaterId.value = rl?.id
            _saved.value = rl?.document_ids?.toSet() ?: emptySet()
        } catch (e: ApiError) {
            if (e.status == 401) prefs.signOut()
        }
    }

    suspend fun signedIn(t: TokenResponse) {
        app.token = t.access_token
        prefs.signIn(t)
    }

    fun signOut() = viewModelScope.launch { prefs.signOut() }

    /** Adds or removes a circular from Read later. Returns false when it could not be saved. */
    suspend fun toggleSave(docId: String): Boolean {
        val id = _readLaterId.value ?: run { loadAccount().join(); _readLaterId.value } ?: return false
        val inList = docId !in _saved.value
        _saved.value = if (inList) _saved.value + docId else _saved.value - docId
        return try {
            val lists = api.setInList(id, docId, inList)
            _saved.value = lists.firstOrNull { it.id == id }?.document_ids?.toSet() ?: _saved.value
            savedVersion.value++
            true
        } catch (e: ApiError) {
            _saved.value = if (inList) _saved.value - docId else _saved.value + docId
            false
        }
    }

    suspend fun setInstitution(code: String?, hasAd: Boolean?) {
        _audience.value = api.setInstitution(code, hasAd)
    }

    fun setTheme(t: String) = viewModelScope.launch { prefs.setTheme(t) }
    fun setAlerts(on: Boolean) = viewModelScope.launch { prefs.setAlerts(on) }
    fun setAlertsForYou(on: Boolean) = viewModelScope.launch { prefs.setAlertsForYou(on) }
    fun noteTopics(codes: List<String>) = viewModelScope.launch { prefs.noteTopics(codes) }
    fun setOnboarded() = viewModelScope.launch { prefs.setOnboarded() }
}
