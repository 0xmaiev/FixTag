package com.example.fixtag.data.model

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert
//import com.example.fixtag.data.IncidentWithAttachmentsAndUpdates
import kotlinx.coroutines.flow.Flow
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Entity(
    tableName = "incident",
    foreignKeys = [
        ForeignKey(
            entity = Organization::class,
            parentColumns = arrayOf("id"),
            childColumns = arrayOf("organization_id")
        ),
        ForeignKey(
            entity = Machine::class,
            parentColumns = arrayOf("id"),
            childColumns = arrayOf("machine_id")
        )
    ],
    indices = [
        Index(value = ["organization_id"]),
        Index(value = ["machine_id"])
    ]
)
data class Incident(
    @PrimaryKey
    val id: Uuid,
    @ColumnInfo(name = "organization_id")
    val organizationId: Uuid,
    // null for a problem in a public space, which has a category and a location instead
    @ColumnInfo(name = "machine_id")
    val machineId: Uuid?,
    @ColumnInfo(name = "handled_by")
    val handledBy: Uuid,
    // null when a citizen sees someone else's report: the server never says who reported it
    @ColumnInfo(name = "author_id")
    val authorId: String?,
    @ColumnInfo(name = "author_name")
    val authorName: String?,
    @ColumnInfo(name = "assigned_to")
    val assignedTo: Uuid?,
    @ColumnInfo(name = "assigned_to_name")
    val assignedToName: String?,
    val description: String,
    // null until support staff triage a citizen's report
    val severity: IncidentSeverity?,
    val latitude: Double?,
    val longitude: Double?,
    @ColumnInfo(name = "accuracy_m")
    val accuracyM: Float?,
    @ColumnInfo(name = "reported_at")
    val reportedAt: Instant,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
    val status: IncidentStatus = IncidentStatus.Received, // Default to Received
    @ColumnInfo(name = "sync_status", defaultValue = "Pending")
    val syncStatus: SyncStatus = SyncStatus.Pending, // Default to Pending
    // only for a problem in a public space
    val category: IncidentCategory? = null,
    // where it is, as the reporter described it, e.g. a street and number
    val address: String? = null,
    // how many citizens said «também me afeta», and whether the signed-in user is one of them
    val supports: Int = 0,
    @ColumnInfo(name = "supported_by_me")
    val supportedByMe: Boolean = false,
) {
    companion object {
        fun create(id: Uuid, organizationId: Uuid, machineId: Uuid?, handledBy: Uuid,
                   authorId: String, authorName: String, description: String, severity: IncidentSeverity?,
                   latitude: Double?, longitude: Double?, accuracyM: Float?,
                   category: IncidentCategory? = null, address: String? = null): Incident {
            val now = Clock.System.now()
            return Incident(
                id,
                organizationId,
                machineId,
                handledBy,
                authorId,
                authorName,
                null,
                null,
                description,
                severity,
                latitude,
                longitude,
                accuracyM,
                now,
                now,
                now,
                category = category,
                address = address,
            )
        }
    }
}

// created on this phone and never sent, the only incidents it's safe to delete here. An edit to
// one the server already has is Pending too, but it moves updated_at past created_at
val Incident.isLocalOnly get() = syncStatus == SyncStatus.Pending && updatedAt == createdAt

data class IncidentAndMachine(
    @Embedded
    val incident: Incident,
    // null for a problem in a public space
    @Relation(
        parentColumn = "machine_id",
        entityColumn = "id"
    )
    val machine: Machine?
)

@Dao
interface IncidentDao {
    @Upsert
    suspend fun upsert(incident: Incident)

    @Upsert
    suspend fun upsertAll(incidents: List<Incident>)

    @Query("SELECT * FROM incident WHERE id = :id LIMIT 1")
    fun observe(id: Uuid): Flow<Incident?>

    @Transaction
    @Query("SELECT * FROM incident WHERE id = :id LIMIT 1")
    fun observeWithMachine(id: Uuid): Flow<IncidentAndMachine>

    @Query("SELECT * FROM incident WHERE organization_id = :organizationId")
    fun observeByOrganization(organizationId: Uuid): Flow<List<Incident>>

    @Query("SELECT * FROM incident WHERE machine_id = :machineId")
    fun observeByMachine(machineId: Uuid): Flow<List<Incident>>

    // what one profile may see, the server's incident_scope! rules: each argument that isn't null
    // narrows the list (User.scope picks them). technician and citizen are text because author_id
    // and incident_update.assigned_to are TEXT columns, and a Uuid argument is bound as a BLOB,
    // which never equals a TEXT value. A citizen sees every public incident (one a public entity
    // owns) and their own reports
    @Transaction
    @Query("""
        SELECT * FROM incident
         WHERE (:machine IS NULL OR machine_id = :machine)
           AND (:client IS NULL OR organization_id = :client)
           AND (:manufacturer IS NULL OR handled_by = :manufacturer)
           AND (:technician IS NULL OR author_id = :technician OR EXISTS (
                   SELECT 1 FROM incident_update iu
                    WHERE iu.incident_id = incident.id AND iu.assigned_to = :technician))
           AND (:citizen IS NULL OR author_id = :citizen OR organization_id IN (
                   SELECT id FROM organization WHERE kind = 'EntidadePublica'))
         ORDER BY reported_at DESC
    """)
    fun observeVisibleWithMachine(
        machine: Uuid?, client: Uuid?, manufacturer: Uuid?, technician: String?, citizen: String?,
    ): Flow<List<IncidentAndMachine>>

    @Query("SELECT * FROM incident WHERE id = :id")
    suspend fun get(id: Uuid): Incident?

    @Query("SELECT * FROM incident")
    suspend fun getAll(): List<Incident>

    @Query("SELECT * FROM incident WHERE sync_status = 'Pending'")
    suspend fun getPending(): List<Incident>

    @Query("SELECT COUNT(*) FROM incident WHERE machine_id = :machineId")
    suspend fun countByMachine(machineId: Uuid): Int

    @Delete
    suspend fun delete(incident: Incident)
}