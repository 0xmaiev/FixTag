package com.example.fixtag.api.model

import com.example.fixtag.data.model.OrganizationKind
import com.google.gson.annotations.SerializedName

data class OrganizationDto(
    val id: String,
    val name: String,
    val kind: OrganizationKind,
    val nif: String,
    // only a public entity has an area, a centre and a radius
    @SerializedName("area_latitude")
    val areaLatitude: Double?,
    @SerializedName("area_longitude")
    val areaLongitude: Double?,
    @SerializedName("area_radius_km")
    val areaRadiusKm: Float?,
    @SerializedName("created_at")
    val createdAt: String,
)
