package com.example.fixtag

import com.example.fixtag.data.DemoSeed
import com.example.fixtag.data.model.IncidentAndMachine
import com.example.fixtag.data.model.IncidentStatus
import com.example.fixtag.ui.viewmodels.MapViewModel.Filter
import com.example.fixtag.ui.viewmodels.pinsOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Clock

// The map's pins for the demo seed, the same data as dev.sql. A plain JVM test:
// ./gradlew :app:testDemoDebugUnitTest
class MapPinsTest {
    private val now = Clock.System.now()
    private val machines = DemoSeed.machines(now).associateBy { it.id }
    private val incidents = DemoSeed.incidents(now).map { IncidentAndMachine(it, it.machineId?.let(machines::get)) }

    @Test
    fun everySeededIncidentHasAPlace() {
        val state = pinsOf(incidents, emptySet())
        assertEquals(0, state.withoutLocation)
        assertEquals(20, state.pins.sumOf { it.incidents.size })
        // Cliente Demo's plant (5 reports) and Metalúrgica Norte's (4) are one pin each
        assertEquals(13, state.pins.size)
        assertEquals(listOf(5, 4), state.pins.map { it.incidents.size }.filter { it > 1 }.sortedDescending())
    }

    @Test
    fun openHidesTheResolved() {
        val state = pinsOf(incidents, setOf(Filter.Open))
        assertEquals(11, state.pins.size)
        assertTrue(state.pins.flatMap { it.incidents }.none { it.incident.status == IncidentStatus.Resolved })
    }

    @Test
    fun untriagedAreTheTwoCitizenReportsNobodyTriaged() {
        val shown = pinsOf(incidents, setOf(Filter.Untriaged)).pins.flatMap { it.incidents }
        assertEquals(setOf(DemoSeed.INCIDENT_15, DemoSeed.INCIDENT_19), shown.map { it.incident.id }.toSet())
    }

    @Test
    fun aMachineLendsItsPlaceAndNoPlaceIsCounted() {
        val onMachine = incidents.first { it.machine != null }
        val withoutOwn = onMachine.copy(incident = onMachine.incident.copy(latitude = null, longitude = null))
        val pin = pinsOf(listOf(withoutOwn), emptySet()).pins.single()
        assertEquals(onMachine.machine?.latitude, pin.latitude)

        val nowhere = withoutOwn.copy(machine = withoutOwn.machine?.copy(latitude = null, longitude = null))
        val state = pinsOf(listOf(nowhere), emptySet())
        assertEquals(0, state.pins.size)
        assertEquals(1, state.withoutLocation)
    }
}
