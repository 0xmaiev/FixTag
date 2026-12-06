package com.example.fixtag.ui.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.fixtag.ATTACHMENTS_DIR
import com.example.fixtag.R
import com.example.fixtag.data.Repository
import com.example.fixtag.data.model.Attachment
import com.example.fixtag.data.model.AttachmentKind
import com.example.fixtag.data.model.Incident
import com.example.fixtag.data.model.IncidentCategory
import com.example.fixtag.data.model.IncidentSeverity
import com.example.fixtag.data.model.Machine
import com.example.fixtag.data.model.Organization
import com.example.fixtag.data.model.SyncStatus
import com.example.fixtag.data.model.User
import com.example.fixtag.data.model.isCitizen
import com.example.fixtag.data.model.isLocalOnly
import com.example.fixtag.ui.AUDIOS_HANDLE
import com.example.fixtag.ui.GEO_ACCURACY_HANDLE
import com.example.fixtag.ui.GEO_LATITUDE_HANDLE
import com.example.fixtag.ui.GEO_LONGITUDE_HANDLE
import com.example.fixtag.ui.INCIDENT_ID_HANDLE
import com.example.fixtag.ui.MACHINE_ID_HANDLE
import com.example.fixtag.ui.PENDING_AUDIO_HANDLE
import com.example.fixtag.ui.PENDING_PHOTO_HANDLE
import com.example.fixtag.ui.PENDING_VIDEO_HANDLE
import com.example.fixtag.ui.PHOTOS_HANDLE
import com.example.fixtag.ui.PREFILLED_HANDLE
import com.example.fixtag.ui.VIDEOS_HANDLE
import com.example.fixtag.ui.adapters.AttachmentItem
import com.google.android.material.chip.ChipGroup
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import kotlin.time.Clock
import kotlin.uuid.Uuid


data class NewIncidentFormState(
    val machineError: Int? = null,
    val descriptionError: Int? = null,
    val categoryError: Int? = null,
    val locationError: Int? = null,
) : FormState() {
    val isDataValid get() = machineError == null && descriptionError == null &&
            categoryError == null && locationError == null
}

class NewIncidentViewModel(
    private val repository: Repository,
    private val savedStateHandle: SavedStateHandle
) : InputBaseViewModel() {

    // one id per form, kept across rotation and process death
    private val incidentId: String = savedStateHandle[INCIDENT_ID_HANDLE]
        ?: Uuid.random().toString().also { savedStateHandle[INCIDENT_ID_HANDLE] = it }

    private val _form = MutableStateFlow(NewIncidentFormState())
    val form: StateFlow<NewIncidentFormState> = _form.asStateFlow()

    // set when the form opened on an incident that already exists: the author's edit. Its id came
    // in the navigation arguments (INCIDENT_ID_KEY is the same key as INCIDENT_ID_HANDLE)
    private val _editing = MutableStateFlow<Incident?>(null)
    val editing: StateFlow<Incident?> = _editing.asStateFlow()

    init {
        viewModelScope.launch {
            val existing = repository.getIncident(Uuid.parse(incidentId)) ?: return@launch
            // the first time only, after that the saved state holds what the user changed
            if (savedStateHandle.get<Boolean>(PREFILLED_HANDLE) != true) {
                savedStateHandle[MACHINE_ID_HANDLE] = existing.machineId?.toString()
                setGeolocationInfo(existing.latitude, existing.longitude, existing.accuracyM)
            }
            _editing.value = existing
        }
    }

    // true once per form, for the fragment to copy the incident's text and severity into its views;
    // after that the views keep their own state across rotations
    fun takePrefill(): Boolean {
        if (savedStateHandle.get<Boolean>(PREFILLED_HANDLE) == true) return false
        savedStateHandle[PREFILLED_HANDLE] = true
        return true
    }

    // who's reporting, which decides what the form asks: only citizens and a public entity's
    // staff report problems in public spaces, and a citizen gives no severity
    val reporter: StateFlow<User?> = repository.signedIn

    // machines to pass to the selection dialog and for the flow below
    val machines: Flow<List<Machine>> = repository.observeMachines()
    // the dialog's pick is the one form value no view keeps for us so we have to store it here
    private val machineId: StateFlow<String?> = savedStateHandle.getStateFlow(MACHINE_ID_HANDLE, null)
    // the chosen client's name for the form, looked up from Room
    val machine: StateFlow<Machine?> =
        combine(machineId, machines) { id, all -> all.find { it.id.toString() == id } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val attachments: StateFlow<List<AttachmentItem>> =
        combine(AttachmentKind.entries.map { kind ->
            files(kind).map { paths -> paths.map { AttachmentItem(File(it).nameWithoutExtension, kind, it) } }
        }) { perKind -> perKind.flatMap { it } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun removeAttachment(item: AttachmentItem) {
        val path = item.path ?: return
        savedStateHandle[listKey(item.kind)] = ArrayList(files(item.kind).value - path)
        File(path).delete()
    }

    val latitude: StateFlow<Double?> = savedStateHandle.getStateFlow(GEO_LATITUDE_HANDLE, null)
    val longitude: StateFlow<Double?> = savedStateHandle.getStateFlow(GEO_LONGITUDE_HANDLE, null)
    val accuracyM: StateFlow<Float?> = savedStateHandle.getStateFlow(GEO_ACCURACY_HANDLE, null)

    val audios: StateFlow<List<String>> = savedStateHandle.getStateFlow(
        listKey(AttachmentKind.Audio), emptyList())

    private fun listKey(kind: AttachmentKind) = "files_${kind.name}"
    private fun pendingKey(kind: AttachmentKind) = "pending_${kind.name}"

    // what the server refuses: a machine's incident without its machine (an edit keeps the one it
    // has), and a problem in a public space without a category, or outside every public entity's area
    private fun validate(
        publicSpace: Boolean, machine: Machine?, entity: Organization?, category: IncidentCategory?,
        description: String,
    ) = NewIncidentFormState(
        machineError =
            if (!publicSpace && machine == null && editing.value == null) R.string.empty_machine_error else null,
        descriptionError =
            if (description.isBlank() && audios.value.isEmpty()) R.string.empty_description_error else null,
        categoryError = if (publicSpace && category == null) R.string.empty_category_error else null,
        locationError = when {
            !publicSpace -> null
            latitude.value == null -> R.string.empty_location_error
            entity == null -> R.string.no_public_entity_error
            else -> null
        },
    )

    fun submit(
        description: String, severity: IncidentSeverity, publicSpace: Boolean,
        category: IncidentCategory?, address: String,
    ) {
        val user = repository.user
        // early exit - State.* comes from `InputBaseViewModel`
        if (user == null || state.value != State.Editing) return  // ignores double taps
        state.value = State.Saving
        viewModelScope.launch {
            val id = Uuid.parse(incidentId)  // you were passing machine.id here
            val existing = editing.value
            val machine = machine.value
            // the public entity that owns the place. An edit keeps the one it has, as the server does
            val entity = when {
                !publicSpace -> null
                existing != null -> repository.getOrganization(existing.organizationId)
                else -> repository.publicEntityFor(user, latitude.value, longitude.value)
            }
            _form.value = validate(publicSpace, machine, entity, category, description)
            if (!_form.value.isDataValid) {
                state.value = State.Editing
                return@launch
            }
            // a citizen's report waits for triage: the server ignores a severity they'd send
            val reportedSeverity = if (user.isCitizen) existing?.severity else severity
            val place = address.trim().ifEmpty { null }
            val incident = when {
                existing != null -> existing.copy(
                    // what PUT /incidents lets the author change; it stays on the same machine,
                    // or with the same public entity
                    description = description,
                    severity = reportedSeverity,
                    category = if (publicSpace) category else null,
                    address = if (publicSpace) place else existing.address,
                    latitude = latitude.value,
                    longitude = longitude.value,
                    accuracyM = accuracyM.value,
                    // a report the server never saw keeps updated == created, so it can still be deleted
                    updatedAt = if (existing.isLocalOnly) existing.updatedAt else Clock.System.now(),
                    syncStatus = SyncStatus.Pending,
                )
                // a public space belongs to the public entity, which also handles it
                publicSpace -> checkNotNull(entity).let { owner ->
                    Incident.create(
                        id,
                        owner.id,
                        null,
                        owner.id,
                        user.id.toString(),
                        user.name,
                        description,
                        reportedSeverity,
                        latitude.value,
                        longitude.value,
                        accuracyM.value,
                        category,
                        place,
                    )
                }
                else -> checkNotNull(machine).let { machine ->
                    Incident.create(
                        id,
                        machine.organizationId,
                        machine.id,
                        machine.manufacturerId,
                        user.id.toString(),
                        user.name,
                        description,
                        reportedSeverity,
                        latitude.value,
                        longitude.value,
                        accuracyM.value
                    )
                }
            }
            val attachments = AttachmentKind.entries.flatMap { kind ->
                files(kind).value.map { path ->
                    val file = File(path)
                    Attachment.create(
                        id = Uuid.parse(file.nameWithoutExtension),
                        incidentId = id,
                        kind = kind,
                        contentType = kind.contentType,  // the server picks the kind from this; "media/" gets a 415
                        sizeBytes = file.length().toInt(),
                        path = path,
                    ).apply { fetchStatus = SyncStatus.Synced }  // already on this device, nothing to download
                }
            }
            repository.createIncident(incident, attachments)
            state.value = State.Saved
        }
    }

    fun files(kind: AttachmentKind): StateFlow<List<String>> =
        savedStateHandle.getStateFlow(listKey(kind), emptyList())

    // the camera app can get our process killed, so remember the file before launching it
    fun newAttachmentFile(kind: AttachmentKind, filesDir: File): File {
        val dir = File(filesDir, ATTACHMENTS_DIR).apply { mkdirs() }
        return File(dir, "${Uuid.random()}.${kind.extension}")  // the file name is the attachment id
            .also { savedStateHandle[pendingKey(kind)] = it.absolutePath }
    }

    fun onCaptured(kind: AttachmentKind, saved: Boolean) {
        val path = savedStateHandle.remove<String>(pendingKey(kind)) ?: return
        if (saved && File(path).length() > 0) {
            savedStateHandle[listKey(kind)] = ArrayList(files(kind).value + path)
        }
        else File(path).delete()
    }

    fun setGeolocationInfo(latitude: Double?, longitude: Double?, accuracy: Float?) {
        savedStateHandle[GEO_LATITUDE_HANDLE] = latitude
        savedStateHandle[GEO_LONGITUDE_HANDLE] = longitude
        savedStateHandle[GEO_ACCURACY_HANDLE] = accuracy
    }

    fun selectMachine(id: String) {
        savedStateHandle[MACHINE_ID_HANDLE] = id
        _form.update { it.copy(machineError = null) } // only clears the error this fixes
    }
    
    // leaving the form without saving: no row will ever point at these files
    override fun onCleared() {
        if (state.value == State.Editing) AttachmentKind.entries.forEach { kind ->
            files(kind).value.forEach { File(it).delete() }
        }
    }
}