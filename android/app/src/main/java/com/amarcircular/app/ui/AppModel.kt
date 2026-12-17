package com.amarcircular.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amarcircular.app.AmarApp
import com.amarcircular.app.data.ApiError
import com.amarcircular.app.data.AudienceMe
import com.amarcircular.app.data.Settings
import com.amarcircular.app.data.TokenResponse
import com.amarcircular.app.data.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The signed-in reader, their institution type and their Read later list, shared by every screen.
 *
 * Reading without an account (the same rule as the website, frontend/services/freeViews.ts): FREE_LIMIT circulars
 * open in full on this phone; opening one more shows the Register wall. Ask, the mind map, the full requirements and
 * dates, the source pages, the PDF, saving and the "applies to me" marks need an account from the start. Lists stay
 * open. Every screen reads the count and the sign-in from [settings], so signing in unlocks them all at once.
 */
data class BrowseItem(val id: String, val label: String)

class AppModel : ViewModel() {
    companion object {
        const val FREE_LIMIT = 2
    }

    private val app = AmarApp.instance
    val api = app.api
    val prefs = app.prefs

    val settings: StateFlow<Settings?> = prefs.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _audience = MutableStateFlow<AudienceMe?>(null)
    val audience = _audience.asStateFlow()

    /** The signed-in reader's account record (to know whether their details are finished). */
    private val _me = MutableStateFlow<User?>(null)
    val me = _me.asStateFlow()

    /** Read later, Favourites and the reader's own lists, shared with the website. */
    private val _lists = MutableStateFlow<List<com.amarcircular.app.data.SavedList>>(emptyList())
    val lists = _lists.asStateFlow()

    /** Puts a circular in or out of any list. Returns an error message, or null when saved. */
    suspend fun setInList(listId: String, docId: String, inList: Boolean): String? = try {
        val all = api.setInList(listId, docId, inList)
        _lists.value = all
        all.firstOrNull { it.kind == "READ_LATER" }?.let { _saved.value = it.document_ids.toSet() }
        savedVersion.value++
        null
    } catch (e: ApiError) { e.message }

    suspend fun createList(name: String): String? = try { _lists.value = api.createList(name.trim()); savedVersion.value++; null } catch (e: ApiError) { e.message }
    suspend fun renameList(id: String, name: String): String? = try { _lists.value = api.renameList(id, name.trim()); null } catch (e: ApiError) { e.message }
    suspend fun deleteList(id: String): String? = try { _lists.value = api.deleteList(id); savedVersion.value++; null } catch (e: ApiError) { e.message }

    /** The reader's team workspaces (the website's /workspace); empty when they belong to none. */
    private val _orgs = MutableStateFlow<List<com.amarcircular.app.data.MyOrg>>(emptyList())
    val orgs = _orgs.asStateFlow()
    fun loadOrgs() = viewModelScope.launch { runCatching { _orgs.value = api.myOrgs() } }

    private val _readLaterId = MutableStateFlow<String?>(null)
    private val _saved = MutableStateFlow<Set<String>>(emptySet())
    val saved = _saved.asStateFlow()

    /**
     * The list the reader opened a circular from (Home, Search, Saved), newest first, for the Newer / Older arrows
     * on the circular (the website's J / K). Only the rows already loaded; nothing more is fetched at the end.
     */
    val browse = MutableStateFlow<List<BrowseItem>>(emptyList())
    fun setBrowse(items: List<BrowseItem>) { browse.value = items }

    /** Bumped when Saved should reload. */
    val savedVersion = MutableStateFlow(0)

    /** Unread alerts in the inbox, for the bell's badge. */
    val unread = MutableStateFlow(0)
    fun loadUnread() = viewModelScope.launch { runCatching { unread.value = api.alertSummary().unread_count } }

    /** One news popup per app session at most (the website: one per browser session). */
    var popupShown = false

    fun markNews(ids: Collection<String>) = viewModelScope.launch { prefs.markNews(ids) }

    init {
        viewModelScope.launch { prefs.countLaunch() }
        viewModelScope.launch {
            prefs.settings.map { it.token }.distinctUntilChanged().collect { t ->
                app.token = t
                if (t != null) loadAccount() else { _audience.value = null; _me.value = null; _saved.value = emptySet(); _readLaterId.value = null; _lists.value = emptyList(); _orgs.value = emptyList() }
            }
        }
    }

    fun loadAccount() = viewModelScope.launch {
        try {
            launch { runCatching { _me.value = api.me() } }
            launch { runCatching { _orgs.value = api.myOrgs() } }
            launch { runCatching { unread.value = api.alertSummary().unread_count } }
            _audience.value = api.audience()
            val all = api.lists()
            _lists.value = all
            val rl = all.firstOrNull { it.kind == "READ_LATER" }
            _readLaterId.value = rl?.id
            _saved.value = rl?.document_ids?.toSet() ?: emptySet()
        } catch (e: ApiError) {
            if (e.status == 401) prefs.signOut()
        }
    }

    suspend fun signedIn(t: TokenResponse) {
        app.token = t.access_token
        _me.value = t.user
        prefs.signIn(t)
    }

    fun signOut() = viewModelScope.launch { prefs.signOut() }

    /** True when this circular may be shown in full: signed in, already counted, or still within the free limit. */
    fun canRead(s: Settings, id: String): Boolean = s.token != null || id in s.freeViews || s.freeViews.size < FREE_LIMIT

    /** Free circulars a visitor has left. */
    fun freeLeft(s: Settings): Int = (FREE_LIMIT - s.freeViews.size).coerceAtLeast(0)

    fun countFreeView(id: String) = viewModelScope.launch { prefs.countFreeView(id, FREE_LIMIT) }

    /** Sign-up step 2 or "Finish your details". Updates the shared account at once so every screen shows it. */
    suspend fun saveDetails(name: String, phone: String, company: String, designation: String) {
        val u = api.updateProfile(name.trim(), phone.trim(), company.trim(), designation.trim())
        _me.value = u
        u.full_name?.takeIf { it.isNotBlank() }?.let { prefs.setName(it) }
    }

    /** Adds or removes a circular from Read later. Returns false when it could not be saved. */
    suspend fun toggleSave(docId: String): Boolean {
        val id = _readLaterId.value ?: run { loadAccount().join(); _readLaterId.value } ?: return false
        val inList = docId !in _saved.value
        _saved.value = if (inList) _saved.value + docId else _saved.value - docId
        return try {
            val lists = api.setInList(id, docId, inList)
            _lists.value = lists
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
