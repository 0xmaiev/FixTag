package com.example.fixtag.data.model

import com.google.gson.annotations.SerializedName

enum class OrganizationKind {
    @SerializedName("cliente")
    Cliente,
    @SerializedName("fabricante")
    Fabricante,
    // a municipality, for example: the problems citizens report in its area are its own, and it
    // has the same staff as a manufacturer to handle them. It can own equipment, like a client
    @SerializedName("entidade_publica")
    EntidadePublica;
}