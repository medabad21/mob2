package com.example.mob1.domain.usecase

import com.example.mob1.domain.model.ApiJsonResult
import com.example.mob1.domain.model.CorrectionResult
import com.example.mob1.domain.model.DossierDetailInfo
import com.example.mob1.domain.model.DossierLoadResult
import com.example.mob1.domain.model.OrgUnit
import com.example.mob1.domain.model.UploadDocument
import com.example.mob1.domain.repository.DossierRepository

class GetDossiersUseCase(private val repository: DossierRepository) {
    suspend operator fun invoke(): DossierLoadResult = repository.getDossiers()

    suspend fun getDetail(dossierId: String): DossierDetailInfo? =
        repository.getDossierDetail(dossierId)

    suspend fun submitLocalisation(
        dossierId: String,
        outcome: String,
        investigatedAddress: String,
        newAddress: String?,
        comment: String?,
        expectedVersion: Int,
        documents: List<UploadDocument>
    ): CorrectionResult =
        repository.submitLocalisation(
            dossierId = dossierId,
            outcome = outcome,
            investigatedAddress = investigatedAddress,
            newAddress = newAddress,
            comment = comment,
            expectedVersion = expectedVersion,
            documents = documents
        )

    suspend fun submitOutOfArea(
        dossierId: String,
        investigatedAddress: String,
        destinationBrigadeUnitId: String,
        comment: String?,
        expectedVersion: Int,
        documents: List<UploadDocument>
    ): CorrectionResult =
        repository.submitOutOfArea(
            dossierId = dossierId,
            investigatedAddress = investigatedAddress,
            destinationBrigadeUnitId = destinationBrigadeUnitId,
            comment = comment,
            expectedVersion = expectedVersion,
            documents = documents
        )

    suspend fun correctLocalisation(
        dossierId: String,
        localisationId: String,
        outcome: String,
        investigatedAddress: String,
        newAddress: String?,
        comment: String?,
        expectedVersion: Int,
        documents: List<UploadDocument>
    ): CorrectionResult =
        repository.correctLocalisation(
            dossierId = dossierId,
            localisationId = localisationId,
            outcome = outcome,
            investigatedAddress = investigatedAddress,
            newAddress = newAddress,
            comment = comment,
            expectedVersion = expectedVersion,
            documents = documents
        )

    suspend fun validateDossier(dossierId: String, expectedVersion: Int): CorrectionResult =
        repository.validateDossier(dossierId, expectedVersion)

    suspend fun sendToCompany(dossierId: String, expectedVersion: Int): CorrectionResult =
        repository.sendToCompany(dossierId, expectedVersion)

    suspend fun validateAndTransfer(dossierId: String, expectedVersion: Int): ApiJsonResult =
        repository.validateAndTransfer(dossierId, expectedVersion)

    suspend fun getRegions(): List<OrgUnit> = repository.getRegions()

    suspend fun getUnitChildren(parentId: String): List<OrgUnit> = repository.getUnitChildren(parentId)

    suspend fun updateAddress(dossierId: String, newAddress: String, result: String): Boolean =
        repository.updateDossierAddress(dossierId, newAddress, result)
}
