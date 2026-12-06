package com.example.fixtag.ui.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fixtag.data.Repository
import com.example.fixtag.data.model.Attachment
import com.example.fixtag.data.model.IncidentAndMachine
import com.example.fixtag.data.model.IncidentSeverity
import com.example.fixtag.data.model.IncidentStatus
import com.example.fixtag.data.model.IncidentUpdate
import com.example.fixtag.data.model.TechnicianWithLoad
import com.example.fixtag.data.model.User
import com.example.fixtag.data.model.handles
import com.example.fixtag.data.model.isCitizen
import com.example.fixtag.ui.INCIDENT_ID_KEY
import com.example.fixtag.ui.adapters.AttachmentItem
import com.example.fixtag.ui.adapters.toItem
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

// what the signed-in user may do with this incident, the same checks the server makes
data class IncidentPermissions(
    val edit: Boolean = false,          // PUT /incidents/{id}: only the author
    val changeStatus: Boolean = false,  // the support staff that handle it, or its technician
    val assign: Boolean = false,        // the support staff that handle it
    val message: Boolean = false,       // everyone, but a citizen only on their own reports
    val triage: Boolean = false,        // new_severity: the support staff that handle it
)

// «também me afeta» as the detail screen shows it: a citizen can back someone else's report, and
// everyone else sees how many did
data class SupportState(val count: Int, val mine: Boolean, val canSupport: Boolean)

class IncidentDetailViewModel(
    private val repository: Repository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    val id = Uuid.parse(checkNotNull(savedStateHandle[INCIDENT_ID_KEY]))

    val incident: StateFlow<IncidentAndMachine?> = repository.observeIncidentAndMachine(id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000),null)

    // the server sends a citizen no history for someone else's report, which on the demo phone,
    // holding everything, takes hiding it here
    val updates: StateFlow<List<IncidentUpdate>> =
        combine(repository.observeIncidentUpdates(id), incident, repository.signedIn) { updates, data, user ->
            val someoneElses = data != null && user != null && data.incident.authorId != user.id.toString()
            if (user?.isCitizen == true && someoneElses) emptyList() else updates
        }
            .stateIn(
                scope = viewModelScope,
                // Keeps the flow active for 5 seconds after UI rotates/disconnects
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList() // The initial state before Room emits data
            )

    val attachments: StateFlow<List<AttachmentItem>> =
        repository.observeAttachments(id)
            .map { list -> list.map { it.toItem() } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // follows the signed-in user too, which can arrive after the incident when Android restores the app
    val permissions: StateFlow<IncidentPermissions> =
        combine(incident, repository.signedIn) { data, user ->
            val incident = data?.incident
            if (incident == null || user == null) IncidentPermissions()
            else IncidentPermissions(
                edit = incident.authorId == user.id.toString(),
                changeStatus = user.handles(incident) || incident.assignedTo == user.id,
                assign = user.handles(incident),
                message = !user.isCitizen || incident.authorId == user.id.toString(),
                triage = user.handles(incident),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), IncidentPermissions())

    val support: StateFlow<SupportState?> =
        combine(incident, repository.signedIn) { data, user ->
            val incident = data?.incident
            if (incident == null || user == null) null
            // the server answers 400 to the author and 403 to anyone who isn't a citizen
            else SupportState(incident.supports, incident.supportedByMe,
                canSupport = user.isCitizen && incident.authorId != user.id.toString())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // false when the server couldn't be reached
    suspend fun toggleSupport(): Boolean {
        val current = support.value ?: return false
        return repository.setSupport(id, !current.mine)
    }

    // the technicians the signed-in support staff can pick, with how many open incidents each has
    suspend fun technicians(): List<TechnicianWithLoad> = repository.observeTechnicians().first()

    // false when there's nothing to send: the server wants a message, a new status, a technician
    // or a severity
    fun postUpdate(message: String, status: IncidentStatus?, severity: IncidentSeverity? = null): Boolean {
        val text = message.trim().ifEmpty { null }
        if (text == null && status == null && severity == null) return false
        save { author -> IncidentUpdate.create(Uuid.random(), id, author.name, text, status, null, null, severity) }
        return true
    }

    fun assign(technician: User) = save { author ->
        IncidentUpdate.create(Uuid.random(), id, author.name, null, null, technician.id, technician.name)
    }

    private fun save(update: (author: User) -> IncidentUpdate) {
        val author = repository.user ?: return
        viewModelScope.launch { repository.createIncidentUpdate(update(author)) }
    }
}
