package com.example.fixtag.data.model

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Query
import androidx.room.Upsert
import kotlin.uuid.Uuid

// «também me afeta» on the demo phone, which plays the server's part: which citizen backs which
// incident, like the server's incident_supports. The full app leaves it empty: the server sends
// each incident's count and whether the signed-in citizen is in it, and those two columns of
// incident are what the screens read in both flavors
@Entity(
    tableName = "incident_support",
    primaryKeys = ["incident_id", "user_id"],
    foreignKeys = [
        ForeignKey(
            entity = Incident::class,
            parentColumns = arrayOf("id"),
            childColumns = arrayOf("incident_id")
        )
    ],
    indices = [Index(value = ["user_id"])]
)
data class IncidentSupport(
    @ColumnInfo(name = "incident_id")
    val incidentId: Uuid,
    @ColumnInfo(name = "user_id")
    val userId: Uuid,
)

@Dao
interface IncidentSupportDao {
    @Upsert
    suspend fun upsert(support: IncidentSupport)

    @Upsert
    suspend fun upsertAll(supports: List<IncidentSupport>)

    @Delete
    suspend fun delete(support: IncidentSupport)

    @Query("DELETE FROM incident_support WHERE incident_id = :incidentId")
    suspend fun deleteByIncident(incidentId: Uuid)

    // what the server would send this profile: every incident's count, and whether it's one of them
    @Query("""
        UPDATE incident SET
            supports = (SELECT COUNT(*) FROM incident_support s WHERE s.incident_id = incident.id),
            supported_by_me = EXISTS (SELECT 1 FROM incident_support s
                                       WHERE s.incident_id = incident.id AND s.user_id = :userId)
    """)
    suspend fun refreshCounts(userId: Uuid)
}
