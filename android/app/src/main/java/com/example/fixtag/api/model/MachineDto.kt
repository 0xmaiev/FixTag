package com.example.fixtag.api.model

import com.google.gson.annotations.SerializedName

data class MachineDto(
    val id: String,
    @SerializedName("organization_id")
    val organizationId: String,
    @SerializedName("manufacturer_id")
    val manufacturerId: String,
    @SerializedName("serial_number")
    val serialNumber: String,
    val model: String,
    // where it is, when its manufacturer said so
    val latitude: Double?,
    val longitude: Double?,
    @SerializedName("created_at")
    val createdAt: String,
)
