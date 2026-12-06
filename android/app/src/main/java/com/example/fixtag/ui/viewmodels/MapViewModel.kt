package com.example.fixtag.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fixtag.data.Repository
import com.example.fixtag.data.model.Incident
import com.example.fixtag.data.model.IncidentAndMachine
import com.example.fixtag.data.model.IncidentStatus
import com.example.fixtag.data.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlin.math.roundToLong

// The map tab: the incidents list on a map. The same incidents, with the same visibility rules
// (Repository.observeIncidents), narrowed by the filter chips
class MapViewModel(repository: Repository) : ViewModel() {

    enum class Filter { Open, Untriaged, Unassigned }

    // one pin: the incidents reported at one place, newest first like the list
    data class Pin(val latitude: Double, val longitude: Double, val incidents: List<IncidentAndMachine>)

    // withoutLocation: shown by the filters but with no place to pin them, which only the list has
    data class State(val pins: List<Pin> = emptyList(), val withoutLocation: Int = 0)

    private val filters = MutableStateFlow(setOf(Filter.Open))
    val activeFilters: StateFlow<Set<Filter>> = filters.asStateFlow()

    val user: StateFlow<User?> = repository.signedIn

    val state: StateFlow<State> = combine(repository.observeIncidents(), filters) { incidents, active ->
        pinsOf(incidents, active)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), State())

    fun setFilter(filter: Filter, on: Boolean) {
        filters.value = if (on) filters.value + filter else filters.value - filter
    }
}

// Plain functions, outside the ViewModel, so a JVM unit test can call them (MapPinsTest).
// Incidents at the same place share one pin: every machine of a plant has the plant's location,
// and separate pins on the same spot would hide each other
fun pinsOf(incidents: List<IncidentAndMachine>, filters: Set<MapViewModel.Filter>): MapViewModel.State {
    val shown = incidents.filter { it.incident.matches(filters) }
    val placed = shown.mapNotNull { data -> placeOf(data)?.let { place -> place to data } }
    // the same place: equal to four decimal places of a degree, about 11 m
    val pins = placed.groupBy { (place, _) ->
        (place.first * 10_000).roundToLong() to (place.second * 10_000).roundToLong()
    }.values.map { group ->
        MapViewModel.Pin(group[0].first.first, group[0].first.second, group.map { it.second })
    }
    return MapViewModel.State(pins, shown.size - placed.size)
}

// every chip that's on has to hold
fun Incident.matches(filters: Set<MapViewModel.Filter>) = filters.all { filter ->
    when (filter) {
        MapViewModel.Filter.Open -> status != IncidentStatus.Resolved
        MapViewModel.Filter.Untriaged -> severity == null
        MapViewModel.Filter.Unassigned -> assignedTo == null
    }
}

// where it was reported or, without that, where its machine is. Null for a report made without
// a location on a machine that has none
fun placeOf(data: IncidentAndMachine): Pair<Double, Double>? {
    val latitude = data.incident.latitude
    val longitude = data.incident.longitude
    if (latitude != null && longitude != null) return latitude to longitude
    val machineLatitude = data.machine?.latitude
    val machineLongitude = data.machine?.longitude
    if (machineLatitude != null && machineLongitude != null) return machineLatitude to machineLongitude
    return null
}
