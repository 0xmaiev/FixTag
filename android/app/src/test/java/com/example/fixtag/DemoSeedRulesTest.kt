package com.example.fixtag

import com.example.fixtag.data.DemoSeed
import com.example.fixtag.data.model.IncidentStatus
import com.example.fixtag.data.model.OrganizationKind
import com.example.fixtag.data.model.UserRole
import com.example.fixtag.data.model.distanceInArea
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Clock
import kotlin.uuid.Uuid

// What the server's constraints and trigger guarantee for dev.sql, none of which Room checks.
// A plain JVM test, no emulator needed: ./gradlew :app:testDemoDebugUnitTest
class DemoSeedRulesTest {
    private val now = Clock.System.now()
    private val organizations = DemoSeed.organizations(now).associateBy { it.id }
    private val links = DemoSeed.links(now).map { it.clientId to it.manufacturerId }.toSet()
    private val users = DemoSeed.users.associateBy { it.id }
    private val machines = DemoSeed.machines(now).associateBy { it.id }
    private val incidents = DemoSeed.incidents(now)
    private val updates = DemoSeed.incidentUpdates(now)
    private val supports = DemoSeed.supports

    @Test
    fun idsAreUnique() {
        // upsert replaces a row with the same id, so a repeated id loses a row without an error
        assertEquals(5, organizations.size)
        assertEquals(19, users.size)
        assertEquals(15, machines.size)
        assertEquals(20, incidents.map { it.id }.toSet().size)
        assertEquals(30, updates.map { it.id }.toSet().size)
        assertEquals(3, supports.toSet().size)
    }

    @Test
    fun rolesMatchTheOrganization() {
        for (user in users.values) {
            // the server's users_role_matches_organization: citizens alone have no organization
            if (user.role == UserRole.Cidadao) {
                assertNull(user.name, user.organizationId)
                assertNull(user.name, user.organizationKind)
                continue
            }
            val organizationId = checkNotNull(user.organizationId) { "${user.name} has no organization" }
            assertEquals(user.name, organizations.getValue(organizationId).kind, user.organizationKind)
            val roles = when (organizations.getValue(organizationId).kind) {
                OrganizationKind.Cliente -> setOf(UserRole.Operador, UserRole.Gestor)
                OrganizationKind.Fabricante, OrganizationKind.EntidadePublica ->
                    setOf(UserRole.Assistencia, UserRole.Tecnico, UserRole.Gestor)
            }
            assertTrue("${user.name} can't be ${user.role} there", user.role in roles)
        }
    }

    @Test
    fun machinesAreAtClientsTheirManufacturerServes() {
        for (machine in machines.values) {
            assertTrue(machine.serialNumber, machine.organizationId to machine.manufacturerId in links)
        }
    }

    @Test
    fun incidentsMatchTheirMachineAndHistory() {
        for (incident in incidents) {
            val machineId = incident.machineId
            if (machineId == null) {
                // a problem in a public space: the entity owns and handles it, where its area covers
                val entity = organizations.getValue(incident.organizationId)
                assertEquals(OrganizationKind.EntidadePublica, entity.kind)
                assertEquals(incident.organizationId, incident.handledBy)
                assertNotNull(incident.description, incident.category)
                assertNotNull(incident.description,
                    entity.distanceInArea(checkNotNull(incident.latitude), checkNotNull(incident.longitude)))
            } else {
                val machine = machines.getValue(machineId)
                assertEquals(machine.organizationId, incident.organizationId)
                assertEquals(machine.manufacturerId, incident.handledBy)
                assertNull(incident.category)
            }
            assertTrue(incident.reportedAt <= incident.createdAt)

            // what the server's incident_updates_after_insert trigger leaves behind
            val history = updates.filter { it.incidentId == incident.id }.sortedBy { it.createdAt }
            assertEquals(
                history.mapNotNull { it.newStatus }.lastOrNull() ?: IncidentStatus.Received,
                incident.status,
            )
            assertEquals(
                history.mapNotNull { it.assignedTo }.lastOrNull(),
                incident.assignedTo?.toString(),
            )
            assertEquals(
                history.mapNotNull { it.assignedToName }.lastOrNull(),
                incident.assignedToName,
            )
            // a citizen reports without a severity: it's the last one triage set, or none yet
            if (users.getValue(Uuid.parse(checkNotNull(incident.authorId))).role == UserRole.Cidadao) {
                assertEquals(incident.description, history.mapNotNull { it.newSeverity }.lastOrNull(), incident.severity)
            }

            incident.assignedTo?.let {
                val technician = users.getValue(it)
                assertEquals(UserRole.Tecnico, technician.role)
                assertEquals(incident.handledBy, technician.organizationId)
                assertEquals(technician.name, incident.assignedToName)
            }
        }
    }

    // the server's ensure_supporter: only citizens, and never on their own report
    @Test
    fun supportsAreCitizensBackingSomeoneElse() {
        val byId = incidents.associateBy { it.id }
        for (support in supports) {
            assertEquals(UserRole.Cidadao, users.getValue(support.userId).role)
            assertTrue(byId.getValue(support.incidentId).authorId != support.userId.toString())
        }
    }

    @Test
    fun updatesNameTheTechnicianTheyAssign() {
        for (update in updates) {
            val technician = update.assignedTo?.let { users.getValue(Uuid.parse(it)) }
            assertEquals(update.id.toString(), technician?.name, update.assignedToName)
        }
    }
}
