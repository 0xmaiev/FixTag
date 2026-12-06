package com.example.fixtag.data.model

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.time.Clock
import kotlin.time.Instant
//import com.example.fixtag.data.UserWithIncidents
import kotlin.uuid.Uuid

@Entity
data class Organization(
    @PrimaryKey
    val id: Uuid,
    val name: String,
    val kind: OrganizationKind,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "sync_status", defaultValue = "Pending")
    val syncStatus: SyncStatus = SyncStatus.Pending, // Default to pending
    @ColumnInfo(name = "nif", defaultValue = "0")
    val nif: String,
    // a public entity's area, a centre and a radius: the problems citizens report there are its own
    @ColumnInfo(name = "area_latitude")
    val areaLatitude: Double? = null,
    @ColumnInfo(name = "area_longitude")
    val areaLongitude: Double? = null,
    @ColumnInfo(name = "area_radius_km")
    val areaRadiusKm: Float? = null,
) {
    companion object {
        fun create(id: Uuid, name: String, nif: String): Organization {
            return Organization(
                id,
                name,
                OrganizationKind.Cliente, // only clients get created for now
                Clock.System.now(),
                SyncStatus.Pending,
                nif,
            )
        }
    }
}

// great-circle distance in km, the haversine formula the server's public_space_owner uses
fun distanceKm(latitude1: Double, longitude1: Double, latitude2: Double, longitude2: Double): Double {
    val dLatitude = Math.toRadians(latitude2 - latitude1)
    val dLongitude = Math.toRadians(longitude2 - longitude1)
    val a = sin(dLatitude / 2) * sin(dLatitude / 2) +
            cos(Math.toRadians(latitude1)) * cos(Math.toRadians(latitude2)) *
            sin(dLongitude / 2) * sin(dLongitude / 2)
    return 2 * 6371 * asin(min(1.0, sqrt(a)))  // min(): rounding can take it just above 1
}

// how far a point is from a public entity's centre, or null when it's outside the entity's area
fun Organization.distanceInArea(latitude: Double, longitude: Double): Double? {
    val centreLatitude = areaLatitude ?: return null
    val centreLongitude = areaLongitude ?: return null
    val radius = areaRadiusKm ?: return null
    return distanceKm(centreLatitude, centreLongitude, latitude, longitude).takeIf { it <= radius }
}

data class ClientWithManufacturers(
    @Embedded val organization: Organization,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = ClientManufacturerLink::class,
            parentColumn = "client_id",
            entityColumn = "manufacturer_id"
        )
    )
    val manufacturers: List<Organization>
)

data class ManufacturerWithClients(
    @Embedded val organization: Organization,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = ClientManufacturerLink::class,
            parentColumn = "manufacturer_id",
            entityColumn = "client_id"
        )
    )
    val clients: List<Organization>
)

@Dao
interface OrganizationDao {
    @Insert
    suspend fun insert(organization: Organization)

    @Upsert
    suspend fun upsert(organization: Organization)

    @Upsert
    suspend fun upsertAll(organizations: List<Organization>)

    @Query("SELECT * FROM organization WHERE id = :id")
    suspend fun get(id: Uuid): Organization?

    @Transaction
    @Query("SELECT * FROM organization")
    suspend fun getAll(): List<Organization>

    // the clients a manufacturer serves, through the link table
    @Query("""
        SELECT organization.* FROM organization
          JOIN client_manufacturer_link link ON link.client_id = organization.id
         WHERE link.manufacturer_id = :manufacturerId
         ORDER BY organization.name
    """)
    fun observeClients(manufacturerId: Uuid): Flow<List<Organization>>

    // the NIF is what tells two manufacturers they serve the same client
    @Query("SELECT * FROM organization WHERE nif = :nif LIMIT 1")
    suspend fun findByNif(nif: String): Organization?

    @Query("SELECT * FROM organization WHERE sync_status = 'Pending'")
    suspend fun getPending(): List<Organization>

    @Query("SELECT * FROM organization WHERE kind = 'EntidadePublica'")
    suspend fun getPublicEntities(): List<Organization>

    @Transaction
    @Query("SELECT * FROM organization WHERE name = :name")
    suspend fun findOrganizationsByName(name: String): List<Organization>

    @Delete
    suspend fun delete(organization: Organization)
}