package com.example.mob1.domain.model

data class DossierLoadResult(
    val httpStatus: Int,
    val dossiers: List<Dossier>,
    val total: Int,
    val errorMessage: String?
)
