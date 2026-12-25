package com.example.mob1.domain.model

import org.json.JSONObject

data class Dossier(
    val id: String,
    val name: String,
    val mle: String,
    val cin: String,
    val grade: String,
    val region: String,
    val company: String,
    val treatment: String,
    val result: String = "—",
    val address: String = "",
    val phone: String = ""
)

data class DossierDetailInfo(
    val dossierId: String,
    val version: Int,
    val currentLocalisationId: String?,
    val workflowState: String,
    val latestOutcome: String,
    val referenceAddress: String,
    val initialInvestigatedAddress: String = "",
    val hasPendingTransfer: Boolean,
    val requiredDocumentsByOutcome: Map<String, List<String>>
)

data class OrgUnit(
    val id: String,
    val type: String,
    val code: String,
    val name: String,
    val isActive: Boolean
)

data class UploadDocument(
    val partName: String,
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as UploadDocument
        if (partName != other.partName) return false
        if (fileName != other.fileName) return false
        if (mimeType != other.mimeType) return false
        if (!bytes.contentEquals(other.bytes)) return false
        return true
    }

    override fun hashCode(): Int {
        var result = partName.hashCode()
        result = 31 * result + fileName.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + bytes.contentHashCode()
        return result
    }
}

sealed class CorrectionResult {
    object Success : CorrectionResult()
    data class Conflict(val message: String) : CorrectionResult()
    data class Error(val httpStatus: Int, val message: String) : CorrectionResult()
}

typealias DecisionResult = CorrectionResult

data class ApiJsonResult(
    val statusCode: Int,
    val body: JSONObject?,
    val errorMessage: String?
)
