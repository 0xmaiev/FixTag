package com.example.fixtag

import androidx.room.Room
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.fixtag.data.Database
import com.example.fixtag.data.DemoSeed
import com.example.fixtag.data.model.ClientManufacturerLinkDao
import com.example.fixtag.data.model.IncidentDao
import com.example.fixtag.data.model.IncidentSupportDao
import com.example.fixtag.data.model.IncidentUpdateDao
import com.example.fixtag.data.model.Machine
import com.example.fixtag.data.model.MachineDao
import com.example.fixtag.data.model.Organization
import com.example.fixtag.data.model.OrganizationDao
import com.example.fixtag.data.model.OrganizationKind
import com.example.fixtag.data.model.User
import com.example.fixtag.data.model.UserDao
import com.example.fixtag.data.model.UserRole
import com.example.fixtag.data.model.scope
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Clock
import kotlin.uuid.Uuid

@RunWith(AndroidJUnit4::class)
class DemoSeedTest {
    private lateinit var context: Context
    private lateinit var db: Database

    private lateinit var orgDao: OrganizationDao
    private lateinit var linkDao: ClientManufacturerLinkDao
    private lateinit var userDao: UserDao
    private lateinit var machineDao: MachineDao
    private lateinit var incidentDao: IncidentDao
    private lateinit var updateDao: IncidentUpdateDao
    private lateinit var supportDao: IncidentSupportDao

    @Before
    fun createDb() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder<Database>(context)
            .setDriver(BundledSQLiteDriver())
            .build()
        orgDao = db.getOrganizationDao()
        linkDao = db.getClientManufacturerLinkDao()
        machineDao = db.getMachineDao()
        userDao = db.getUserDao()
        incidentDao = db.getIncidentDao()
        updateDao = db.getIncidentUpdateDao()
        supportDao = db.getIncidentSupportDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    // parents before children, for the foreign keys, as Repository.seedDemoData does
    private suspend fun seed() {
        val now = Clock.System.now()
        orgDao.upsertAll(DemoSeed.organizations(now))
        linkDao.upsertAll(DemoSeed.links(now))
        userDao.upsertAll(DemoSeed.users)
        machineDao.upsertAll(DemoSeed.machines(now))
        incidentDao.upsertAll(DemoSeed.incidents(now))
        updateDao.upsertAll(DemoSeed.incidentUpdates(now))
        supportDao.upsertAll(DemoSeed.supports)
    }

    @Test
    fun writeDemoSeedData() = runTest {
        seed()
        assertEquals(20, incidentDao.getAll().size)
        assertEquals(30, updateDao.getAll().size)
    }

    // what the server sends each profile for dev.sql: a client or a public entity its own
    // incidents, a manufacturer's staff the ones it handles, a technician the ones they were ever
    // assigned, a citizen every public incident and their own
    @Test
    fun eachProfileSeesWhatTheServerWouldSend() = runTest {
        seed()
        val expected = mapOf(
            DemoSeed.OPERATOR_1 to Pair(8, 8),     // Ana, Cliente Demo
            DemoSeed.MANAGER_3 to Pair(6, 5),      // João, Metalúrgica Norte: both manufacturers
            DemoSeed.ASSISTANCE_1 to Pair(13, 13), // Carla, everything Fabricante Demo handles
            DemoSeed.ASSISTANCE_2 to Pair(2, 2),   // Luísa, Compressores Atlântico
            DemoSeed.TECHNICIAN_1 to Pair(6, 13),  // Bruno, the parking meter too
            DemoSeed.TECHNICIAN_2 to Pair(2, 13),  // Eva
            DemoSeed.TECHNICIAN_3 to Pair(2, 13),  // Filipe
            DemoSeed.TECHNICIAN_4 to Pair(1, 2),   // Marco
            DemoSeed.ASSISTANCE_3 to Pair(6, 2),   // Tiago, Município Demo: its spaces and equipment
            DemoSeed.TECHNICIAN_5 to Pair(1, 0),   // Vasco, the pothole
            DemoSeed.CITIZEN_1 to Pair(6, 2),      // Rui, every public incident
        )
        for ((id, counts) in expected) {
            val user = checkNotNull(userDao.get(id))
            val scope = user.scope
            val incidents = incidentDao.observeVisibleWithMachine(
                null, scope.client, scope.manufacturer, scope.technician?.toString(),
                scope.citizen?.toString()).first()
            val machines = machineDao.observeVisible(
                scope.client, scope.manufacturer, scope.citizen != null).first()
            assertEquals("${user.name}'s incidents", counts.first, incidents.size)
            assertEquals("${user.name}'s machines", counts.second, machines.size)
        }
    }

    // dev.sql's comment: Bruno has 3 open incidents, Filipe 2, Eva none and Marco 1. Since 06/12
    // Bruno has the parking meter too, and Município Demo's Vasco the pothole
    @Test
    fun techniciansCarryTheirOpenIncidents() = runTest {
        seed()
        val fabricanteDemo = userDao.observeTechnicians(DemoSeed.MANUFACTURER_1).first()
            .associate { it.user.name to it.openIncidents }
        assertEquals(
            mapOf(DemoSeed.TECHNICIAN_1_NAME to 4, DemoSeed.TECHNICIAN_2_NAME to 0,
                DemoSeed.TECHNICIAN_3_NAME to 2),
            fabricanteDemo,
        )
        val compressores = userDao.observeTechnicians(DemoSeed.MANUFACTURER_2).first()
        assertEquals(listOf(Pair(DemoSeed.TECHNICIAN_4_NAME, 1)),
            compressores.map { it.user.name to it.openIncidents })
        val municipality = userDao.observeTechnicians(DemoSeed.MUNICIPALITY).first()
            .associate { it.user.name to it.openIncidents }
        assertEquals(mapOf(DemoSeed.TECHNICIAN_5_NAME to 1, DemoSeed.TECHNICIAN_6_NAME to 0), municipality)
        assertEquals(3, orgDao.observeClients(DemoSeed.MANUFACTURER_1).first().size)
        assertEquals(1, orgDao.observeClients(DemoSeed.MANUFACTURER_2).first().size)
    }

    // «também me afeta»: the counts are everyone's, supportedByMe only the signed-in citizen's
    @Test
    fun supportCountsFollowWhoIsSignedIn() = runTest {
        seed()
        supportDao.refreshCounts(DemoSeed.CITIZEN_1)
        val light = checkNotNull(incidentDao.get(DemoSeed.INCIDENT_15))
        val pothole = checkNotNull(incidentDao.get(DemoSeed.INCIDENT_16))
        assertEquals(1, light.supports)
        assertTrue(light.supportedByMe)
        assertEquals(1, pothole.supports)
        assertFalse(pothole.supportedByMe)

        supportDao.refreshCounts(DemoSeed.CITIZEN_2)
        assertFalse(checkNotNull(incidentDao.get(DemoSeed.INCIDENT_15)).supportedByMe)
        assertTrue(checkNotNull(incidentDao.get(DemoSeed.INCIDENT_16)).supportedByMe)
        assertEquals(0, checkNotNull(incidentDao.get(DemoSeed.INCIDENT_17)).supports)
    }

}