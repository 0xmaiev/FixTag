package com.example.fixtag.data.model

import com.google.gson.annotations.SerializedName

// what kind of problem in a public space, the server's incident_category. A machine's incident has
// none: the machine already says what it's about
enum class IncidentCategory {
    @SerializedName("iluminacao")
    Lighting,
    @SerializedName("pavimento")
    Pavement,
    @SerializedName("mobiliario_urbano")
    StreetFurniture,
    @SerializedName("limpeza")
    Cleaning,
    @SerializedName("sinalizacao")
    Signage,
    @SerializedName("outro")
    Other;
}
