package com.example.mob1.domain.repository

import com.example.mob1.domain.model.ApiJsonResult
import com.example.mob1.domain.model.CorrectionResult
import com.example.mob1.domain.model.DossierDetailInfo
import com.example.mob1.domain.model.DossierLoadResult
import com.example.mob1.domain.model.OrgUnit
import com.example.mob1.domain.model.UploadDocument

interface DossierRepository {
    suspend fun getDossiers(): DossierLoadResult
    suspend fun getDossierDetail(dossierId: String): DossierDetailInfo?
    suspend fun submitLocalisation(
        dossierId: String,
        outcome: String,
        investigatedAddress: String,
        newAddress: String?,
        comment: String?,
        expectedVersion: Int,
        documents: List<UploadDocument>
    ): CorrectionResult
    suspend fun submitOutOfArea(
        dossierId: String,
        investigatedAddress: String,
        destinationBrigadeUnitId: String,
        comment: String?,
        expectedVersion: Int,
        documents: List<UploadDocument>
    ): CorrectionResult
    suspend fun correctLocalisation(
        dossierId: String,
        localisationId: String,
        outcome: String,
        investigatedAddress: String,
        newAddress: String?,
        comment: String?,
        expectedVersion: Int,
        documents: List<UploadDocument>
    ): CorrectionResult
    suspend fun validateDossier(dossierId: String, expectedVersion: Int): CorrectionResult
    suspend fun sendToCompany(dossierId: String, expectedVersion: Int): CorrectionResult
    suspend fun validateAndTransfer(dossierId: String, expectedVersion: Int): ApiJsonResult
    suspend fun getRegions(): List<OrgUnit>
    suspend fun getUnitChildren(parentId: String): List<OrgUnit>
    suspend fun updateDossierAddress(dossierId: String, newAddress: String, result: String): Boolean
}
