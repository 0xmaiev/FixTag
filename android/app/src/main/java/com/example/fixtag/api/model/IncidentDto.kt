package com.example.fixtag.api.model

import com.example.fixtag.data.model.IncidentCategory
import com.example.fixtag.data.model.IncidentSeverity
import com.example.fixtag.data.model.IncidentStatus
import com.google.gson.annotations.SerializedName
import kotlin.time.Instant

data class IncidentDto(
    val id: String,
    @SerializedName("organization_id")
    val organizationId: String,
    @SerializedName("handled_by")
    val handledBy: String,
    // null for a problem in a public space, which has a category instead
    @SerializedName("machine_id")
    val machineId: String?,
    // null when a citizen sees someone else's report
    @SerializedName("author_id")
    val authorId: String?,
    @SerializedName("author_name")
    val authorName: String?,
    val description: String,
    // null until support staff triage a citizen's report
    val severity: IncidentSeverity?,
    val category: IncidentCategory?,
    val address: String?,
    val status: IncidentStatus,
    @SerializedName("assigned_to")
    val assignedTo: String?,
    @SerializedName("assigned_to_name")
    val assignedToName: String?,
    val latitude: Double?,
    val longitude: Double?,
    @SerializedName("accuracy_m")
    val accuracyM: Float?,
    @SerializedName("reported_at")
    val reportedAt: String,
    @SerializedName("created_at")
    val createdAt: String,
    @SerializedName("updated_at")
    val updatedAt: String,
    // how many citizens said «também me afeta», and whether the caller is one of them
    val supports: Int,
    @SerializedName("supported_by_me")
    val supportedByMe: Boolean,
    val attachments: List<AttachmentDto>,
    val updates: List<IncidentUpdateDto>,
)
