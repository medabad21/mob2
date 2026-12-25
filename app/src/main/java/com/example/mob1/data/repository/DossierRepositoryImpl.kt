package com.example.mob1.data.repository

import android.content.Context
import android.util.Log
import com.example.mob1.data.auth.AuthManager
import com.example.mob1.domain.model.ApiJsonResult
import com.example.mob1.domain.model.CorrectionResult
import com.example.mob1.domain.model.Dossier
import com.example.mob1.domain.model.DossierDetailInfo
import com.example.mob1.domain.model.DossierLoadResult
import com.example.mob1.domain.model.OrgUnit
import com.example.mob1.domain.model.UploadDocument
import com.example.mob1.domain.repository.DossierRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/** MOB API repository. It never falls back to demo hosts or bundled mock data. */
class DossierRepositoryImpl(private val context: Context) : DossierRepository {

    private val apiBaseUrl = "${AuthManager.SERVER_ORIGIN}/api/"

    override suspend fun getDossiers(): DossierLoadResult {
        val response = getJson("dossier-records?page=1&pageSize=25")
        if (response.statusCode != HttpURLConnection.HTTP_OK || response.body == null) {
            return DossierLoadResult(
                httpStatus = response.statusCode,
                dossiers = emptyList(),
                total = 0,
                errorMessage = response.errorMessage
            )
        }

        val root = response.body
        val items = root.optJSONArray("items")
        val dossiers = mutableListOf<Dossier>()
        if (items != null) {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                val rawId = item.optString("dossierId").takeUnless { it == "null" }.orEmpty()
                if (rawId.isBlank()) continue

                val lastName = item.optString("reservisteLastName").takeUnless { it == "null" }.orEmpty()
                val firstName = item.optString("reservisteFirstName").takeUnless { it == "null" }.orEmpty()
                val matricule = item.optString("reservisteMatriculeBr").takeUnless { it == "null" }.orEmpty()
                val cin = item.optString("reservisteCin").takeUnless { it == "null" }.orEmpty()
                val workflowState = item.optString("workflowState").takeUnless { it == "null" }.orEmpty()
                val outcome = item.optString("latestLocalisationOutcome").takeUnless { it == "null" }.orEmpty()
                val referenceAddress = item.optString("reservisteReferenceAddress").takeUnless { it == "null" }.orEmpty()

                dossiers += Dossier(
                    id = rawId,
                    name = listOf(lastName, firstName).filter { it.isNotBlank() }.joinToString(" "),
                    mle = matricule,
                    cin = cin,
                    grade = item.optString("reservisteGradeName").takeUnless { it == "null" }.orEmpty(),
                    region = item.optString("regionName").takeUnless { it == "null" }.orEmpty(),
                    company = item.optString("companyName").takeUnless { it == "null" }.orEmpty(),
                    treatment = workflowStateLabel(workflowState),
                    result = outcomeLabel(outcome),
                    address = referenceAddress,
                    phone = ""
                )
            }
        }

        return DossierLoadResult(
            httpStatus = response.statusCode,
            dossiers = dossiers,
            total = root.optInt("total", dossiers.size),
            errorMessage = null
        )
    }

    override suspend fun getDossierDetail(dossierId: String): DossierDetailInfo? {
        val response = getJson("dossier-records/$dossierId/detail?includeHistory=false")
        if (response.statusCode != HttpURLConnection.HTTP_OK || response.body == null) return null

        val root = response.body
        val dossierObj = root.optJSONObject("dossier") ?: root
        val reservisteObj = root.optJSONObject("reserviste")

        val docsMap = mutableMapOf<String, List<String>>()
        val reqObj = root.optJSONObject("requiredDocumentsByOutcome")
        if (reqObj != null) {
            val keys = reqObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val arr = reqObj.optJSONArray(key)
                val list = mutableListOf<String>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val v = arr.optString(i)
                        if (v.isNotBlank()) list.add(v)
                    }
                }
                docsMap[key] = list
            }
        }

        val currentLocId = dossierObj.optString("currentLocalisationId")
            .takeUnless { it.isBlank() || it == "null" }

        val outcomeVal = dossierObj.optString("currentLocalisationOutcome")
            .takeUnless { it.isBlank() || it == "null" }
            ?: dossierObj.optString("latestLocalisationOutcome")
            .takeUnless { it.isBlank() || it == "null" }
            .orEmpty()

        val initialInvestigated = dossierObj.optString("initialInvestigatedAddress").takeUnless { it == "null" }.orEmpty()

        return DossierDetailInfo(
            dossierId = dossierObj.optString("id", dossierId),
            version = dossierObj.optInt("version", 0),
            currentLocalisationId = currentLocId,
            workflowState = dossierObj.optString("workflowState").takeUnless { it == "null" }.orEmpty(),
            latestOutcome = outcomeVal,
            referenceAddress = reservisteObj?.optString("referenceAddress")?.takeUnless { it == "null" }.orEmpty(),
            initialInvestigatedAddress = initialInvestigated,
            hasPendingTransfer = root.optJSONObject("pendingTransfer") != null,
            requiredDocumentsByOutcome = docsMap
        )
    }

    override suspend fun submitLocalisation(
        dossierId: String,
        outcome: String,
        investigatedAddress: String,
        newAddress: String?,
        comment: String?,
        expectedVersion: Int,
        documents: List<UploadDocument>
    ): CorrectionResult {
        val token = AuthManager.getFreshAccessToken(context)
            ?: return CorrectionResult.Error(401, "Session absente ou jeton expiré. Reconnectez-vous.")

        val isNewAddress = outcome == "NewAddress"
        val endpointUrl = if (isNewAddress) {
            "${apiBaseUrl}dossier-records/$dossierId/localisation/new-address"
        } else {
            "${apiBaseUrl}dossier-records/$dossierId/localisation"
        }

        val payloadJson = JSONObject().apply {
            put("outcome", outcome)
            put("investigatedAddress", investigatedAddress)
            if (isNewAddress) {
                if (!newAddress.isNullOrBlank()) {
                    put("newAddress", newAddress)
                } else {
                    put("newAddress", JSONObject.NULL)
                }
            }
            if (!comment.isNullOrBlank()) {
                put("comment", comment)
            } else {
                put("comment", JSONObject.NULL)
            }
            put("expectedVersion", expectedVersion)
        }.toString()

        val boundary = "----MOBBoundary${UUID.randomUUID().toString().replace("-", "")}"
        val lineEnd = "\r\n"
        val twoHyphens = "--"

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doInput = true
                    doOutput = true
                    useCaches = false
                    connectTimeout = 20_000
                    readTimeout = 30_000
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                }

                DataOutputStream(connection.outputStream).use { out ->
                    // 1. payload JSON part
                    out.writeBytes("$twoHyphens$boundary$lineEnd")
                    out.writeBytes("Content-Disposition: form-data; name=\"payload\"$lineEnd")
                    out.writeBytes("Content-Type: application/json; charset=UTF-8$lineEnd$lineEnd")
                    out.write(payloadJson.toByteArray(Charsets.UTF_8))
                    out.writeBytes(lineEnd)

                    // 2. Document file parts
                    for (doc in documents) {
                        out.writeBytes("$twoHyphens$boundary$lineEnd")
                        out.writeBytes("Content-Disposition: form-data; name=\"${doc.partName}\"; filename=\"${doc.fileName}\"$lineEnd")
                        out.writeBytes("Content-Type: ${doc.mimeType}$lineEnd$lineEnd")
                        out.write(doc.bytes)
                        out.writeBytes(lineEnd)
                    }

                    out.writeBytes("$twoHyphens$boundary$twoHyphens$lineEnd")
                    out.flush()
                }

                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val respText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

                Log.d("MOB_API_RAW", "POST dossier-records/$dossierId/localisation (${if (isNewAddress) "new-address" else "standard"}) [Status $status]: $respText")

                when (status) {
                    in 200..299 -> CorrectionResult.Success
                    409 -> CorrectionResult.Conflict(
                        "Conflit de version (409) : le dossier a été modifié ailleurs. Les données vont être rechargées."
                    )
                    else -> {
                        val serverCode = runCatching { JSONObject(respText).optString("code") }.getOrNull()
                        val msg = if (!serverCode.isNullOrBlank()) {
                            "${safeHttpMessage(status)} ($serverCode)"
                        } else {
                            safeHttpMessage(status)
                        }
                        CorrectionResult.Error(status, msg)
                    }
                }
            } catch (e: Exception) {
                Log.d("MOB_API_RAW", "POST dossier-records/$dossierId/localisation FAILED: ${e.message}")
                CorrectionResult.Error(0, "Erreur réseau : impossible de confirmer l'enregistrement. Vérifiez l'état du dossier avant de réessayer.")
            } finally {
                connection?.disconnect()
            }
        }
    }

    override suspend fun submitOutOfArea(
        dossierId: String,
        investigatedAddress: String,
        destinationBrigadeUnitId: String,
        comment: String?,
        expectedVersion: Int,
        documents: List<UploadDocument>
    ): CorrectionResult {
        val token = AuthManager.getFreshAccessToken(context)
            ?: return CorrectionResult.Error(401, "Session absente ou jeton expiré. Reconnectez-vous.")

        val endpointUrl = "${apiBaseUrl}dossier-records/$dossierId/localisation/out-of-area"

        val payloadJson = JSONObject().apply {
            put("investigatedAddress", investigatedAddress)
            put("destinationBrigadeUnitId", destinationBrigadeUnitId)
            if (!comment.isNullOrBlank()) {
                put("comment", comment)
            } else {
                put("comment", JSONObject.NULL)
            }
            put("expectedVersion", expectedVersion)
        }.toString()

        val boundary = "----MOBBoundary${UUID.randomUUID().toString().replace("-", "")}"
        val lineEnd = "\r\n"
        val twoHyphens = "--"

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doInput = true
                    doOutput = true
                    useCaches = false
                    connectTimeout = 20_000
                    readTimeout = 30_000
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                }

                DataOutputStream(connection.outputStream).use { out ->
                    out.writeBytes("$twoHyphens$boundary$lineEnd")
                    out.writeBytes("Content-Disposition: form-data; name=\"payload\"$lineEnd")
                    out.writeBytes("Content-Type: application/json; charset=UTF-8$lineEnd$lineEnd")
                    out.write(payloadJson.toByteArray(Charsets.UTF_8))
                    out.writeBytes(lineEnd)

                    for (doc in documents) {
                        out.writeBytes("$twoHyphens$boundary$lineEnd")
                        out.writeBytes("Content-Disposition: form-data; name=\"${doc.partName}\"; filename=\"${doc.fileName}\"$lineEnd")
                        out.writeBytes("Content-Type: ${doc.mimeType}$lineEnd$lineEnd")
                        out.write(doc.bytes)
                        out.writeBytes(lineEnd)
                    }

                    out.writeBytes("$twoHyphens$boundary$twoHyphens$lineEnd")
                    out.flush()
                }

                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val respText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

                Log.d("MOB_API_RAW", "POST dossier-records/$dossierId/localisation/out-of-area [Status $status]: $respText")

                when (status) {
                    in 200..299 -> CorrectionResult.Success
                    409 -> CorrectionResult.Conflict(
                        "Conflit de version (409) : le dossier a été modifié ailleurs. Les données vont être rechargées."
                    )
                    else -> {
                        val serverCode = runCatching { JSONObject(respText).optString("code") }.getOrNull()
                        val msg = if (!serverCode.isNullOrBlank()) {
                            "${safeHttpMessage(status)} ($serverCode)"
                        } else {
                            safeHttpMessage(status)
                        }
                        CorrectionResult.Error(status, msg)
                    }
                }
            } catch (e: Exception) {
                Log.d("MOB_API_RAW", "POST dossier-records/$dossierId/localisation/out-of-area FAILED: ${e.message}")
                CorrectionResult.Error(0, "Erreur réseau : impossible d'enregistrer la localisation hors zone.")
            } finally {
                connection?.disconnect()
            }
        }
    }

    override suspend fun correctLocalisation(
        dossierId: String,
        localisationId: String,
        outcome: String,
        investigatedAddress: String,
        newAddress: String?,
        comment: String?,
        expectedVersion: Int,
        documents: List<UploadDocument>
    ): CorrectionResult {
        val token = AuthManager.getFreshAccessToken(context)
            ?: return CorrectionResult.Error(401, "Session absente ou jeton expiré. Reconnectez-vous.")

        val payloadJson = JSONObject().apply {
            put("outcome", outcome)
            put("investigatedAddress", investigatedAddress)
            if (outcome == "NewAddress" && !newAddress.isNullOrBlank()) {
                put("newAddress", newAddress)
            } else {
                put("newAddress", JSONObject.NULL)
            }
            if (!comment.isNullOrBlank()) {
                put("comment", comment)
            } else {
                put("comment", JSONObject.NULL)
            }
            put("expectedVersion", expectedVersion)
        }.toString()

        val boundary = "----MOBBoundary${UUID.randomUUID().toString().replace("-", "")}"
        val lineEnd = "\r\n"
        val twoHyphens = "--"

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("${apiBaseUrl}dossier-records/$dossierId/localisations/$localisationId/corrections")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doInput = true
                    doOutput = true
                    useCaches = false
                    connectTimeout = 20_000
                    readTimeout = 30_000
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                }

                DataOutputStream(connection.outputStream).use { out ->
                    // 1. payload JSON part
                    out.writeBytes("$twoHyphens$boundary$lineEnd")
                    out.writeBytes("Content-Disposition: form-data; name=\"payload\"$lineEnd")
                    out.writeBytes("Content-Type: application/json; charset=UTF-8$lineEnd$lineEnd")
                    out.write(payloadJson.toByteArray(Charsets.UTF_8))
                    out.writeBytes(lineEnd)

                    // 2. Document file parts
                    for (doc in documents) {
                        out.writeBytes("$twoHyphens$boundary$lineEnd")
                        out.writeBytes("Content-Disposition: form-data; name=\"${doc.partName}\"; filename=\"${doc.fileName}\"$lineEnd")
                        out.writeBytes("Content-Type: ${doc.mimeType}$lineEnd$lineEnd")
                        out.write(doc.bytes)
                        out.writeBytes(lineEnd)
                    }

                    out.writeBytes("$twoHyphens$boundary$twoHyphens$lineEnd")
                    out.flush()
                }

                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val respText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

                Log.d("MOB_API_RAW", "POST dossier-records/$dossierId/localisations/$localisationId/corrections [Status $status]: $respText")

                when (status) {
                    in 200..299 -> CorrectionResult.Success
                    409 -> CorrectionResult.Conflict(
                        "Conflit de version (409) : le dossier a été modifié ailleurs. Les données vont être rechargées."
                    )
                    else -> {
                        val serverCode = runCatching { JSONObject(respText).optString("code") }.getOrNull()
                        val msg = if (!serverCode.isNullOrBlank()) {
                            "${safeHttpMessage(status)} ($serverCode)"
                        } else {
                            safeHttpMessage(status)
                        }
                        CorrectionResult.Error(status, msg)
                    }
                }
            } catch (e: Exception) {
                Log.d("MOB_API_RAW", "POST dossier-records/$dossierId/localisations/$localisationId/corrections FAILED: ${e.message}")
                CorrectionResult.Error(0, "Erreur réseau : impossible de confirmer l'enregistrement. Vérifiez l'état du dossier avant de réessayer.")
            } finally {
                connection?.disconnect()
            }
        }
    }

    override suspend fun validateDossier(dossierId: String, expectedVersion: Int): CorrectionResult {
        val body = JSONObject().put("expectedVersion", expectedVersion).toString()
        return postJson("dossier-records/$dossierId/decisions/brigade/validate", body)
    }

    override suspend fun sendToCompany(dossierId: String, expectedVersion: Int): CorrectionResult {
        val body = JSONObject().put("expectedVersion", expectedVersion).toString()
        return postJson("dossier-records/$dossierId/transfers/to-company", body)
    }

    override suspend fun validateAndTransfer(dossierId: String, expectedVersion: Int): ApiJsonResult {
        val token = AuthManager.getFreshAccessToken(context)
            ?: return ApiJsonResult(401, null, "Session absente ou jeton expiré. Reconnectez-vous.")

        val bodyJson = JSONObject().put("expectedVersion", expectedVersion).toString()

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("${apiBaseUrl}dossier-records/$dossierId/decisions/brigade/validate-and-transfer")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
                connection.outputStream.use { it.write(bodyJson.toByteArray(Charsets.UTF_8)) }

                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val json = text.takeIf { it.isNotBlank() }?.let { runCatching { JSONObject(it) }.getOrNull() }

                Log.d("MOB_API_RAW", "POST dossier-records/$dossierId/decisions/brigade/validate-and-transfer [Status $status]: $text")

                ApiJsonResult(
                    statusCode = status,
                    body = json,
                    errorMessage = if (status in 200..299) null else safeHttpMessage(status)
                )
            } catch (_: Exception) {
                ApiJsonResult(0, null, "Erreur réseau : vérifiez l'état du dossier avant de réessayer.")
            } finally {
                connection?.disconnect()
            }
        }
    }

    override suspend fun getRegions(): List<OrgUnit> {
        val token = AuthManager.getFreshAccessToken(context) ?: return emptyList()
        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("${apiBaseUrl}organizational-units?type=REGION")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Authorization", "Bearer $token")
                }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

                Log.d("MOB_API_RAW", "GET organizational-units?type=REGION [Status $status]: $text")

                if (status in 200..299 && text.isNotBlank()) {
                    val arr = runCatching { org.json.JSONArray(text) }.getOrNull() ?: return@withContext emptyList()
                    val result = mutableListOf<OrgUnit>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val active = obj.optBoolean("isActive", true)
                        if (active) {
                            result.add(
                                OrgUnit(
                                    id = obj.optString("id"),
                                    type = obj.optString("type"),
                                    code = obj.optString("code"),
                                    name = obj.optString("name"),
                                    isActive = active
                                )
                            )
                        }
                    }
                    result
                } else emptyList()
            } catch (e: Exception) {
                Log.d("MOB_API_RAW", "GET organizational-units?type=REGION FAILED: ${e.message}")
                emptyList()
            } finally {
                connection?.disconnect()
            }
        }
    }

    override suspend fun getUnitChildren(parentId: String): List<OrgUnit> {
        if (parentId.isBlank()) return emptyList()
        val token = AuthManager.getFreshAccessToken(context) ?: return emptyList()
        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("${apiBaseUrl}organizational-units/$parentId/children")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Authorization", "Bearer $token")
                }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

                Log.d("MOB_API_RAW", "GET organizational-units/$parentId/children [Status $status]: $text")

                if (status in 200..299 && text.isNotBlank()) {
                    val arr = runCatching { org.json.JSONArray(text) }.getOrNull() ?: return@withContext emptyList()
                    val result = mutableListOf<OrgUnit>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val active = obj.optBoolean("isActive", true)
                        if (active) {
                            result.add(
                                OrgUnit(
                                    id = obj.optString("id"),
                                    type = obj.optString("type"),
                                    code = obj.optString("code"),
                                    name = obj.optString("name"),
                                    isActive = active
                                )
                            )
                        }
                    }
                    result
                } else emptyList()
            } catch (e: Exception) {
                Log.d("MOB_API_RAW", "GET organizational-units/$parentId/children FAILED: ${e.message}")
                emptyList()
            } finally {
                connection?.disconnect()
            }
        }
    }

    private suspend fun postJson(relativePath: String, jsonBody: String): CorrectionResult {
        val token = AuthManager.getFreshAccessToken(context)
            ?: return CorrectionResult.Error(401, "Session absente ou jeton expiré. Reconnectez-vous.")

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL(apiBaseUrl + relativePath)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doInput = true
                    doOutput = true
                    useCaches = false
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }

                connection.outputStream.use { out ->
                    out.write(jsonBody.toByteArray(Charsets.UTF_8))
                }

                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

                Log.d("MOB_API_RAW", "POST $relativePath [Status $status]: $text")

                when (status) {
                    in 200..299 -> CorrectionResult.Success
                    409 -> CorrectionResult.Conflict(
                        "Conflit de version (409) : le dossier a été modifié ailleurs. Les données vont être rechargées."
                    )
                    else -> {
                        val serverCode = runCatching { JSONObject(text).optString("code") }.getOrNull()
                        val msg = if (!serverCode.isNullOrBlank()) {
                            "${safeHttpMessage(status)} ($serverCode)"
                        } else {
                            safeHttpMessage(status)
                        }
                        CorrectionResult.Error(status, msg)
                    }
                }
            } catch (e: Exception) {
                Log.d("MOB_API_RAW", "POST $relativePath FAILED: ${e.message}")
                CorrectionResult.Error(0, "Erreur réseau : impossible d'enregistrer la décision. Vérifiez la connexion.")
            } finally {
                connection?.disconnect()
            }
        }
    }

    suspend fun getSecurityMe(): ApiJsonResult = getJson("security/me")

    suspend fun getCurrentScope(): ApiJsonResult = getJson("organizational-units/current-scope")

    override suspend fun updateDossierAddress(
        dossierId: String,
        newAddress: String,
        result: String
    ): Boolean = false

    private suspend fun getJson(relativePath: String): ApiJsonResult {
        val token = AuthManager.getFreshAccessToken(context)
            ?: return ApiJsonResult(401, null, "Session absente ou jeton expiré. Reconnectez-vous.")

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(apiBaseUrl + relativePath).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Authorization", "Bearer $token")
                }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() }

                Log.d("MOB_API_RAW", "GET $relativePath [Status $status]: $text")

                val json = text?.takeIf { it.isNotBlank() }?.let {
                    runCatching { JSONObject(it) }.getOrNull()
                }
                ApiJsonResult(
                    statusCode = status,
                    body = json,
                    errorMessage = if (status in 200..299) null else safeHttpMessage(status)
                )
            } catch (e: Exception) {
                Log.d("MOB_API_RAW", "GET $relativePath FAILED: ${e.message}")
                ApiJsonResult(0, null, "Impossible de joindre le serveur MOB. Vérifiez le réseau et le serveur.")
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun safeHttpMessage(status: Int): String = when (status) {
        401 -> "401 : session non autorisée. Reconnectez-vous."
        403 -> "403 : accès refusé. Vérifiez le rôle BRIGADE et le périmètre auprès de l'équipe MOB."
        404 -> "404 : route API introuvable. Vérifiez la version du serveur MOB."
        else -> "Erreur serveur MOB (HTTP $status)."
    }

    private fun workflowStateLabel(value: String): String = when (value) {
        "Staged" -> "Préparé"
        "InTransitToBrigade" -> "En transit vers brigade"
        "AtBrigadeUntreated" -> "À traiter par la brigade"
        "AtBrigadeTreated" -> "Traité par la brigade"
        "AtBrigadeValidated" -> "Validé par la brigade"
        "AtCompagnieReview" -> "Examen compagnie"
        "AtRegionReview" -> "Examen région"
        "AtCentralReview" -> "Examen central"
        "ReturnInProgress" -> "Retour en cours"
        "FinalValidated" -> "Validé définitivement"
        "Cancelled" -> "Annulé"
        else -> value.ifBlank { "—" }
    }

    private fun outcomeLabel(value: String): String = when (value) {
        "InitialAddress" -> "Adresse initiale confirmée"
        "NewAddress" -> "Nouvelle adresse"
        "UnknownAddress" -> "Adresse inconnue"
        "OutOfArea" -> "Hors zone / autre brigade compétente"
        "Deceased" -> "Décédé"
        "Abroad" -> "À l'étranger"
        "Incarcerated" -> "Écroué"
        else -> value.ifBlank { "—" }
    }
}
