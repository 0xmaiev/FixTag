package com.example.fixtag.api.model

import com.example.fixtag.data.model.IncidentSeverity
import com.example.fixtag.data.model.IncidentStatus
import com.google.gson.annotations.SerializedName

data class IncidentUpdateDto(
    val id: String,
    @SerializedName("incident_id")
    val incidentId: String,
    @SerializedName("author_id")
    val authorId: String,
    @SerializedName("author_name")
    val authorName: String,
    @SerializedName("message")
    val message: String?,
    @SerializedName("new_status")
    val newStatus: IncidentStatus?,
    @SerializedName("assigned_to")
    val assignedTo: String?,
    @SerializedName("assigned_to_name")
    val assignedToName: String?,
    // the severity support staff gave it when triaging
    @SerializedName("new_severity")
    val newSeverity: IncidentSeverity?,
    @SerializedName("created_at")
    val createdAt: String,
)
