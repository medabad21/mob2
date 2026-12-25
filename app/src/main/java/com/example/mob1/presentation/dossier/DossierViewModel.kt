package com.example.mob1.presentation.dossier

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mob1.domain.model.CorrectionResult
import com.example.mob1.domain.model.Dossier
import com.example.mob1.domain.model.DossierDetailInfo
import com.example.mob1.domain.model.OrgUnit
import com.example.mob1.domain.model.UploadDocument
import com.example.mob1.domain.usecase.GetDossiersUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DossierViewModel(
    private val getDossiersUseCase: GetDossiersUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(DossierUiState())
    val uiState: StateFlow<DossierUiState> = _uiState.asStateFlow()

    private val _selectedDetail = MutableStateFlow<DossierDetailInfo?>(null)
    val selectedDetail: StateFlow<DossierDetailInfo?> = _selectedDetail.asStateFlow()

    private val _isSubmittingCorrection = MutableStateFlow(false)
    val isSubmittingCorrection: StateFlow<Boolean> = _isSubmittingCorrection.asStateFlow()

    private val _correctionMessage = MutableStateFlow<String?>(null)
    val correctionMessage: StateFlow<String?> = _correctionMessage.asStateFlow()

    private val _regions = MutableStateFlow<List<OrgUnit>>(emptyList())
    val regions: StateFlow<List<OrgUnit>> = _regions.asStateFlow()

    private val _companies = MutableStateFlow<List<OrgUnit>>(emptyList())
    val companies: StateFlow<List<OrgUnit>> = _companies.asStateFlow()

    private val _brigades = MutableStateFlow<List<OrgUnit>>(emptyList())
    val brigades: StateFlow<List<OrgUnit>> = _brigades.asStateFlow()

    private val _selectedRegion = MutableStateFlow<OrgUnit?>(null)
    val selectedRegion: StateFlow<OrgUnit?> = _selectedRegion.asStateFlow()

    private val _selectedCompany = MutableStateFlow<OrgUnit?>(null)
    val selectedCompany: StateFlow<OrgUnit?> = _selectedCompany.asStateFlow()

    private val _selectedBrigade = MutableStateFlow<OrgUnit?>(null)
    val selectedBrigade: StateFlow<OrgUnit?> = _selectedBrigade.asStateFlow()

    fun clearCorrectionMessage() {
        _correctionMessage.value = null
    }

    fun onAuthenticationStarted() {
        _uiState.update { it.copy(isAuthLoading = true, authError = null) }
    }

    fun onAuthenticationError(message: String) {
        _uiState.update { it.copy(isAuthLoading = false, authError = message) }
    }

    fun onAuthenticationVerified(userName: String) {
        _uiState.update {
            it.copy(
                isLoggedIn = true,
                loggedInUser = userName.ifBlank { "Compte BRIGADE" },
                isAuthLoading = false,
                authError = null
            )
        }
        loadDossiers()
    }

    fun logout() {
        _uiState.update {
            DossierUiState(isDarkTheme = it.isDarkTheme)
        }
    }

    fun loadDossiers() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = getDossiersUseCase()
            if (result.httpStatus == 200) {
                // HTTP 200 with items=[] is a valid empty brigade list, not a network failure.
                _uiState.update { state ->
                    val filtered = applyFilters(result.dossiers, state.searchQuery, state.treatmentFilter, state.resultFilter)
                    state.copy(
                        dossiers = result.dossiers,
                        totalDossiersCount = result.total,
                        filteredDossiers = filtered,
                        isLoading = false,
                        errorMessage = null
                    )
                }
            } else {
                _uiState.update { state ->
                    state.copy(
                        dossiers = emptyList(),
                        totalDossiersCount = 0,
                        filteredDossiers = emptyList(),
                        isLoading = false,
                        errorMessage = result.errorMessage ?: "Erreur API MOB (HTTP ${result.httpStatus})."
                    )
                }
            }
        }
    }

    fun toggleFilters() {
        _uiState.update { it.copy(isFiltersOpen = !it.isFiltersOpen) }
    }

    fun setTreatmentFilter(treatment: String) {
        _uiState.update { state ->
            val newState = state.copy(treatmentFilter = treatment, page = 0)
            newState.copy(filteredDossiers = applyFilters(newState.dossiers, newState.searchQuery, treatment, newState.resultFilter))
        }
    }

    fun setResultFilter(result: String) {
        _uiState.update { state ->
            val newState = state.copy(resultFilter = result, page = 0)
            newState.copy(filteredDossiers = applyFilters(newState.dossiers, newState.searchQuery, newState.treatmentFilter, result))
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { state ->
            val newState = state.copy(searchQuery = query, page = 0)
            newState.copy(filteredDossiers = applyFilters(newState.dossiers, query, newState.treatmentFilter, newState.resultFilter))
        }
    }

    private fun applyFilters(all: List<Dossier>, query: String, treatment: String, result: String): List<Dossier> {
        return all.filter { dossier ->
            val matchesQuery = query.isBlank() ||
                    dossier.name.contains(query, ignoreCase = true) ||
                    dossier.mle.contains(query, ignoreCase = true) ||
                    dossier.cin.contains(query, ignoreCase = true)

            val matchesTreatment = treatment == "Tous" || dossier.treatment.contains(treatment, ignoreCase = true)
            val matchesResult = result == "Tous" || dossier.result.equals(result, ignoreCase = true)

            matchesQuery && matchesTreatment && matchesResult
        }
    }

    fun toggleTheme() {
        _uiState.update { it.copy(isDarkTheme = !it.isDarkTheme) }
    }

    fun goToPage(page: Int) {
        _uiState.update { it.copy(page = page.coerceIn(0, it.totalPages - 1)) }
    }

    fun setPageSize(size: Int) {
        _uiState.update { it.copy(pageSize = size, page = 0) }
    }

    fun selectDossier(dossier: Dossier?) {
        _selectedDetail.value = null
        _correctionMessage.value = null
        _selectedRegion.value = null
        _selectedCompany.value = null
        _selectedBrigade.value = null
        _regions.value = emptyList()
        _companies.value = emptyList()
        _brigades.value = emptyList()
        _uiState.update { it.copy(selectedDossier = dossier) }
        if (dossier != null) {
            loadDossierDetail(dossier.id)
        }
    }

    fun loadRegions() {
        viewModelScope.launch {
            _regions.value = getDossiersUseCase.getRegions()
        }
    }

    fun selectRegion(region: OrgUnit?) {
        _selectedRegion.value = region
        _selectedCompany.value = null
        _selectedBrigade.value = null
        _companies.value = emptyList()
        _brigades.value = emptyList()
        if (region != null) {
            viewModelScope.launch {
                _companies.value = getDossiersUseCase.getUnitChildren(region.id)
            }
        }
    }

    fun selectCompany(company: OrgUnit?) {
        _selectedCompany.value = company
        _selectedBrigade.value = null
        _brigades.value = emptyList()
        if (company != null) {
            viewModelScope.launch {
                _brigades.value = getDossiersUseCase.getUnitChildren(company.id)
            }
        }
    }

    fun selectBrigade(brigade: OrgUnit?) {
        _selectedBrigade.value = brigade
    }

    fun loadDossierDetail(dossierId: String) {
        viewModelScope.launch {
            _selectedDetail.value = getDossiersUseCase.getDetail(dossierId)
        }
    }

    fun submitLocalisation(
        dossierId: String,
        outcomeCode: String,
        investigatedAddress: String,
        newAddress: String?,
        comment: String?,
        documents: List<UploadDocument>
    ) {
        if (_isSubmittingCorrection.value) return

        val detail = _selectedDetail.value
        if (detail == null) {
            _correctionMessage.value = "Impossible de soumettre : détails du dossier introuvables."
            return
        }

        viewModelScope.launch {
            _isSubmittingCorrection.value = true
            _correctionMessage.value = null

            when (
                val res = getDossiersUseCase.submitLocalisation(
                    dossierId = dossierId,
                    outcome = outcomeCode,
                    investigatedAddress = investigatedAddress,
                    newAddress = newAddress,
                    comment = comment,
                    expectedVersion = detail.version,
                    documents = documents
                )
            ) {
                is CorrectionResult.Success -> {
                    _isSubmittingCorrection.value = false
                    selectDossier(null)
                    loadDossiers()
                }
                is CorrectionResult.Conflict -> {
                    _isSubmittingCorrection.value = false
                    _correctionMessage.value = res.message
                    loadDossierDetail(dossierId)
                }
                is CorrectionResult.Error -> {
                    _isSubmittingCorrection.value = false
                    _correctionMessage.value = res.message
                }
            }
        }
    }

    fun submitOutOfArea(
        dossierId: String,
        investigatedAddress: String,
        destinationBrigadeUnitId: String,
        comment: String?,
        documents: List<UploadDocument>
    ) {
        if (_isSubmittingCorrection.value) return

        val detail = _selectedDetail.value
        if (detail == null) {
            _correctionMessage.value = "Impossible de soumettre : détails du dossier introuvables."
            return
        }

        viewModelScope.launch {
            _isSubmittingCorrection.value = true
            _correctionMessage.value = null

            when (
                val res = getDossiersUseCase.submitOutOfArea(
                    dossierId = dossierId,
                    investigatedAddress = investigatedAddress,
                    destinationBrigadeUnitId = destinationBrigadeUnitId,
                    comment = comment,
                    expectedVersion = detail.version,
                    documents = documents
                )
            ) {
                is CorrectionResult.Success -> {
                    _isSubmittingCorrection.value = false
                    selectDossier(null)
                    loadDossiers()
                }
                is CorrectionResult.Conflict -> {
                    _isSubmittingCorrection.value = false
                    _correctionMessage.value = res.message
                    loadDossierDetail(dossierId)
                }
                is CorrectionResult.Error -> {
                    _isSubmittingCorrection.value = false
                    _correctionMessage.value = res.message
                }
            }
        }
    }

    fun submitCorrection(
        dossierId: String,
        outcomeCode: String,
        investigatedAddress: String,
        newAddress: String?,
        comment: String?,
        documents: List<UploadDocument>
    ) {
        if (_isSubmittingCorrection.value) return

        val detail = _selectedDetail.value
        val locId = detail?.currentLocalisationId
        if (detail == null || locId.isNullOrBlank()) {
            _correctionMessage.value = "Impossible de corriger : currentLocalisationId introuvable."
            return
        }

        if (detail.latestOutcome == "OutOfArea" || outcomeCode == "OutOfArea") {
            _correctionMessage.value = "Aucune correction n'est autorisée depuis ou vers OutOfArea."
            return
        }

        viewModelScope.launch {
            _isSubmittingCorrection.value = true
            _correctionMessage.value = null

            when (
                val res = getDossiersUseCase.correctLocalisation(
                    dossierId = dossierId,
                    localisationId = locId,
                    outcome = outcomeCode,
                    investigatedAddress = investigatedAddress,
                    newAddress = newAddress,
                    comment = comment,
                    expectedVersion = detail.version,
                    documents = documents
                )
            ) {
                is CorrectionResult.Success -> {
                    _isSubmittingCorrection.value = false
                    _correctionMessage.value = "Correction enregistrée avec succès."
                    loadDossierDetail(dossierId)
                    loadDossiers()
                }
                is CorrectionResult.Conflict -> {
                    _isSubmittingCorrection.value = false
                    _correctionMessage.value = res.message
                    loadDossierDetail(dossierId)
                }
                is CorrectionResult.Error -> {
                    _isSubmittingCorrection.value = false
                    _correctionMessage.value = res.message
                }
            }
        }
    }

    fun validateDossier(dossierId: String) {
        if (_isSubmittingCorrection.value) return

        val detail = _selectedDetail.value
        if (detail == null) {
            _correctionMessage.value = "Impossible de valider : détails du dossier introuvables."
            return
        }

        viewModelScope.launch {
            _isSubmittingCorrection.value = true
            _correctionMessage.value = null

            when (val res = getDossiersUseCase.validateDossier(dossierId, detail.version)) {
                is CorrectionResult.Success -> {
                    _isSubmittingCorrection.value = false
                    _correctionMessage.value = "Dossier validé avec succès."
                    loadDossierDetail(dossierId)
                    loadDossiers()
                }
                is CorrectionResult.Conflict -> {
                    _isSubmittingCorrection.value = false
                    _correctionMessage.value = res.message
                    loadDossierDetail(dossierId)
                }
                is CorrectionResult.Error -> {
                    _isSubmittingCorrection.value = false
                    _correctionMessage.value = res.message
                }
            }
        }
    }

    fun sendToCompany(dossierId: String) {
        if (_isSubmittingCorrection.value) return

        val detail = _selectedDetail.value
        if (detail == null) {
            _correctionMessage.value = "Impossible de transmettre : détails du dossier introuvables."
            return
        }

        viewModelScope.launch {
            _isSubmittingCorrection.value = true
            _correctionMessage.value = null

            when (val res = getDossiersUseCase.sendToCompany(dossierId, detail.version)) {
                is CorrectionResult.Success -> {
                    _isSubmittingCorrection.value = false
                    selectDossier(null)
                    loadDossiers()
                }
                is CorrectionResult.Conflict -> {
                    _isSubmittingCorrection.value = false
                    _correctionMessage.value = res.message
                    loadDossierDetail(dossierId)
                }
                is CorrectionResult.Error -> {
                    _isSubmittingCorrection.value = false
                    _correctionMessage.value = res.message
                }
            }
        }
    }

    fun validateAndTransfer(dossierId: String) {
        if (_isSubmittingCorrection.value) return // bloque double clic
        val detail = _selectedDetail.value ?: return

        viewModelScope.launch {
            _isSubmittingCorrection.value = true
            _correctionMessage.value = null

            val res = getDossiersUseCase.validateAndTransfer(dossierId, detail.version)
            _isSubmittingCorrection.value = false

            when (res.statusCode) {
                in 200..299 -> {
                    // Dossier validé et transmis à la compagnie -> fermer la fiche et actualiser la liste
                    selectDossier(null)
                    loadDossiers()
                }
                409 -> {
                    _correctionMessage.value = "Conflit de version (409). Rechargez le dossier."
                    loadDossierDetail(dossierId)
                }
                else -> {
                    _correctionMessage.value = res.errorMessage ?: "Erreur HTTP ${res.statusCode}."
                }
            }
        }
    }

    fun updateDossierAddress(dossierId: String, newAddress: String, result: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val success = getDossiersUseCase.updateAddress(dossierId, newAddress, result)
            if (!success) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Échec de la mise à jour : serveur injoignable."
                    )
                }
            } else {
                loadDossiers()
            }
        }
    }
}
