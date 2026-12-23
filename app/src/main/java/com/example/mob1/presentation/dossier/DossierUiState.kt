package com.example.mob1.presentation.dossier

import com.example.mob1.domain.model.Dossier

data class DossierUiState(
    val isLoggedIn: Boolean = false,
    val loggedInUser: String = "Compte BRIGADE",
    val isAuthLoading: Boolean = false,
    val authError: String? = null,
    val dossiers: List<Dossier> = emptyList(),
    val totalDossiersCount: Int = 0,
    val filteredDossiers: List<Dossier> = emptyList(),
    val searchQuery: String = "",
    val treatmentFilter: String = "Tous",
    val resultFilter: String = "Tous",
    val isFiltersOpen: Boolean = false,
    val isDarkTheme: Boolean = false,
    val selectedDossier: Dossier? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val page: Int = 0,            // zero-based
    val pageSize: Int = 10
) {
    val totalPages: Int
        get() = maxOf(1, (filteredDossiers.size + pageSize - 1) / pageSize)

    val pagedDossiers: List<Dossier>
        get() = filteredDossiers.drop(page * pageSize).take(pageSize)
}
