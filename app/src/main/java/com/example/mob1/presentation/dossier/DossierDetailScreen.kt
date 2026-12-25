package com.example.mob1.presentation.dossier

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit .sp
import com.example.mob1.domain.model.Dossier
import com.example.mob1.domain.model.DossierDetailInfo
import com.example.mob1.domain.model.OrgUnit
import com.example.mob1.domain.model.UploadDocument
import com.example.mob1.presentation.components.*
import com.example.mob1.ui.theme.MOB1Theme
import com.example.mob1.ui.theme.app

/**
 * Master/detail layout for tablets: identity panel on the left,
 * actions + expandable sections on the right.
 * Header (menu, back, theme) is provided by [DossierScreen].
 */
@Composable
fun DossierDetailContent(dossier: Dossier, viewModel: DossierViewModel? = null) {
    val detail by (viewModel?.selectedDetail?.collectAsState() ?: remember { mutableStateOf(null) })
    val isSubmitting by (viewModel?.isSubmittingCorrection?.collectAsState() ?: remember { mutableStateOf(false) })
    val correctionMessage by (viewModel?.correctionMessage?.collectAsState() ?: remember { mutableStateOf(null) })

    val regions by (viewModel?.regions?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val companies by (viewModel?.companies?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val brigades by (viewModel?.brigades?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val selectedRegion by (viewModel?.selectedRegion?.collectAsState() ?: remember { mutableStateOf(null) })
    val selectedCompany by (viewModel?.selectedCompany?.collectAsState() ?: remember { mutableStateOf(null) })
    val selectedBrigade by (viewModel?.selectedBrigade?.collectAsState() ?: remember { mutableStateOf(null) })

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val stacked = maxWidth < 760.dp   // portrait: stack panels vertically

        val profile: @Composable (Modifier) -> Unit = { m -> ProfilePanel(dossier, m) }
        val sections: @Composable (Modifier) -> Unit = { m ->
            SectionsPanel(
                dossier = dossier,
                detail = detail,
                isSubmitting = isSubmitting,
                correctionMessage = correctionMessage,
                regions = regions,
                companies = companies,
                brigades = brigades,
                selectedRegion = selectedRegion,
                selectedCompany = selectedCompany,
                selectedBrigade = selectedBrigade,
                modifier = m,
                onLoadRegions = { viewModel?.loadRegions() },
                onSelectRegion = { r -> viewModel?.selectRegion(r) },
                onSelectCompany = { c -> viewModel?.selectCompany(c) },
                onSelectBrigade = { b -> viewModel?.selectBrigade(b) },
                onSubmitLocalisation = { outcomeCode, investigatedAddr, newAddr, comment, docs ->
                    viewModel?.submitLocalisation(
                        dossierId = dossier.id,
                        outcomeCode = outcomeCode,
                        investigatedAddress = investigatedAddr,
                        newAddress = newAddr,
                        comment = comment,
                        documents = docs
                    )
                },
                onSubmitOutOfArea = { investigatedAddr, destUnitId, comment, docs ->
                    if (!destUnitId.isNullOrBlank()) {
                        viewModel?.submitOutOfArea(
                            dossierId = dossier.id,
                            investigatedAddress = investigatedAddr,
                            destinationBrigadeUnitId = destUnitId,
                            comment = comment,
                            documents = docs
                        )
                    }
                },
                onSubmitCorrection = { outcomeCode, investigatedAddr, newAddr, comment, docs ->
                    viewModel?.submitCorrection(
                        dossierId = dossier.id,
                        outcomeCode = outcomeCode,
                        investigatedAddress = investigatedAddr,
                        newAddress = newAddr,
                        comment = comment,
                        documents = docs
                    )
                },
                onValidateDossier = { viewModel?.validateDossier(dossier.id) },
                onSendToCompany = { viewModel?.sendToCompany(dossier.id) },
                onValidateAndTransfer = { viewModel?.validateAndTransfer(dossier.id) }
            )
        }

        if (stacked) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                profile(Modifier.fillMaxWidth())
                sections(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 28.dp).padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                profile(Modifier.weight(0.36f).fillMaxHeight().verticalScroll(rememberScrollState()))
                sections(Modifier.weight(0.64f).fillMaxHeight().verticalScroll(rememberScrollState()))
            }
        }
    }
}

@Composable
private fun ProfilePanel(dossier: Dossier, modifier: Modifier) {
    val c = MaterialTheme.app
    AppCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header Row with Avatar & Name/Grade
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.primarySoft),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = dossier.name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() },
                        style = MaterialTheme.typography.titleLarge,
                        color = c.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dossier.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = c.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusChip(dossier.grade, ChipTone.Neutral, showDot = false)
                        StatusChip(dossier.treatment, ChipTone.Warning)
                    }
                }
            }

            Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))

            // Details List
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                InfoRow(Icons.Default.Badge, "Matricule", dossier.mle)
                InfoRow(Icons.Default.Fingerprint, "CIN", dossier.cin)
                InfoRow(Icons.Default.Public, "Région", dossier.region)
                InfoRow(Icons.Default.Business, "Unité", dossier.company)
                InfoRow(Icons.Default.Update, "Dernière mise à jour", "25/11/2026 11:20")
            }
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String) {
    val c = MaterialTheme.app
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(c.surfaceAlt),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = c.textSecondary, modifier = Modifier.size(20.dp)) }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(label, style = MaterialTheme.typography.bodySmall, color = c.textMuted)
            Text(value, style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
        }
    }
}

private enum class DecisionAction {
    VALIDATE,
    SEND_TO_COMPANY,
    VALIDATE_AND_TRANSFER
}

@Composable
private fun SectionsPanel(
    dossier: Dossier,
    detail: DossierDetailInfo?,
    isSubmitting: Boolean,
    correctionMessage: String?,
    regions: List<OrgUnit>,
    companies: List<OrgUnit>,
    brigades: List<OrgUnit>,
    selectedRegion: OrgUnit?,
    selectedCompany: OrgUnit?,
    selectedBrigade: OrgUnit?,
    modifier: Modifier,
    onLoadRegions: () -> Unit = {},
    onSelectRegion: (OrgUnit?) -> Unit = {},
    onSelectCompany: (OrgUnit?) -> Unit = {},
    onSelectBrigade: (OrgUnit?) -> Unit = {},
    onSubmitLocalisation: (String, String, String?, String?, List<UploadDocument>) -> Unit = { _, _, _, _, _ -> },
    onSubmitOutOfArea: (String, String?, String?, List<UploadDocument>) -> Unit = { _, _, _, _ -> },
    onSubmitCorrection: (String, String, String?, String?, List<UploadDocument>) -> Unit = { _, _, _, _, _ -> },
    onValidateDossier: () -> Unit = {},
    onSendToCompany: () -> Unit = {},
    onValidateAndTransfer: () -> Unit = {}
) {
    val c = MaterialTheme.app
    var isExamining by remember { mutableStateOf(false) }
    var showConfirmationDialog by remember { mutableStateOf(false) }
    var pendingDecisionAction by remember { mutableStateOf<DecisionAction?>(null) }

    val stateName = detail?.workflowState.orEmpty()
    val isUntreated = stateName == "AtBrigadeUntreated"
    val isTreated = stateName == "AtBrigadeTreated" && detail?.hasPendingTransfer == false
    val isValidated = stateName == "AtBrigadeValidated"

    val allOutcomeCodes = mapOf(
        "Adresse initiale confirmée" to "InitialAddress",
        "Nouvelle adresse" to "NewAddress",
        "Adresse inconnue" to "UnknownAddress",
        "Décédé" to "Deceased",
        "À l'étranger" to "Abroad",
        "Écroué" to "Incarcerated",
        "Hors zone / autre brigade compétente" to "OutOfArea"
    )

    val outcomeCodes = if (isTreated) {
        allOutcomeCodes.filterKeys { it != "Hors zone / autre brigade compétente" }
    } else {
        allOutcomeCodes
    }
    val outcomes = outcomeCodes.keys.toList()

    var selectedOutcome by remember { mutableStateOf(outcomes[0]) }
    var investigatedInput by remember(detail, dossier) {
        mutableStateOf(
            detail?.initialInvestigatedAddress?.ifBlank { detail?.referenceAddress }?.ifBlank { dossier.address }
                ?: dossier.address
        )
    }
    var nouvelleAdresseInput by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val selectedCode = outcomeCodes[selectedOutcome] ?: "InitialAddress"
    val requiredParts = detail?.requiredDocumentsByOutcome?.get(selectedCode)
        ?: when (selectedCode) {
            "InitialAddress", "NewAddress" -> listOf("ResidenceCertificate")
            "UnknownAddress", "Abroad", "OutOfArea" -> listOf("PV")
            "Deceased" -> listOf("PV", "DeathCertificate")
            "Incarcerated" -> listOf("PV", "IncarcerationBulletin")
            else -> emptyList()
        }

    val context = LocalContext.current
    var pickedDocs by remember { mutableStateOf<Map<String, UploadDocument>>(emptyMap()) }
    var activePartToPick by remember { mutableStateOf<String?>(null) }
    var fileError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedCode) {
        pickedDocs = pickedDocs.filterKeys { it in requiredParts }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val partName = activePartToPick ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult

        val contentResolver = context.contentResolver
        val mimeType = contentResolver.getType(uri) ?: "application/octet-stream"
        if (mimeType !in listOf("application/pdf", "image/jpeg", "image/png")) {
            fileError = "Format non supporté. Utilisez PDF, JPEG ou PNG."
            return@rememberLauncherForActivityResult
        }

        val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
        if (bytes == null || bytes.isEmpty()) {
            fileError = "Impossible de lire le fichier sélectionné."
            return@rememberLauncherForActivityResult
        }
        if (bytes.size > 200_000) {
            fileError = "Fichier trop volumineux (${bytes.size} octets). Limite : 200 000 octets."
            return@rememberLauncherForActivityResult
        }

        var fileName = "${partName.lowercase()}.pdf"
        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                fileName = cursor.getString(idx) ?: fileName
            }
        }

        fileError = null
        pickedDocs = pickedDocs + (partName to UploadDocument(partName, fileName, mimeType, bytes))
    }

    // Decision Confirmation Dialogs (Op 09, 10, 11)
    if (pendingDecisionAction != null) {
        val action = pendingDecisionAction!!
        val (dialogTitle, dialogText) = when (action) {
            DecisionAction.VALIDATE -> "Validation du dossier" to "Êtes-vous sûr de vouloir valider le dossier de ${dossier.name} ? Le dossier restera à la brigade."
            DecisionAction.SEND_TO_COMPANY -> "Transmission à la compagnie" to "Êtes-vous sûr de vouloir transmettre le dossier de ${dossier.name} à la compagnie ? L'accès à la fiche sera transféré."
            DecisionAction.VALIDATE_AND_TRANSFER -> "Validation et transmission" to "Êtes-vous sûr de vouloir valider et transmettre le dossier de ${dossier.name} à la compagnie ?"
        }

        AlertDialog(
            onDismissRequest = { pendingDecisionAction = null },
            title = { Text(dialogTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = c.textPrimary) },
            text = { Text(dialogText, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDecisionAction = null
                        when (action) {
                            DecisionAction.VALIDATE -> onValidateDossier()
                            DecisionAction.SEND_TO_COMPANY -> onSendToCompany()
                            DecisionAction.VALIDATE_AND_TRANSFER -> onValidateAndTransfer()
                        }
                    },
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary)
                ) {
                    Text("Confirmer")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { pendingDecisionAction = null },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Annuler")
                }
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = c.surface
        )
    }

    // Confirmation Dialog for Localisation / Correction
    if (showConfirmationDialog) {
        val addressDetailText = if (selectedCode == "NewAddress") {
            if (nouvelleAdresseInput.isNotBlank()) "Nouvelle adresse : $nouvelleAdresseInput" else "Nouvelle adresse"
        } else if (selectedCode == "OutOfArea") {
            "Hors zone -> Destination: ${selectedBrigade?.name ?: "Non sélectionnée"}"
        } else {
            "Adresse examinée : $investigatedInput"
        }

        AlertDialog(
            onDismissRequest = { showConfirmationDialog = false },
            title = {
                Text(
                    "Confirmation de l'enregistrement",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Êtes-vous sûr de vouloir enregistrer ces modifications pour le dossier de ${dossier.name} ?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "• Résultat : $selectedOutcome",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textPrimary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "• Statut d'adresse : $addressDetailText",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmationDialog = false
                        val docsToSend = requiredParts.mapNotNull { pickedDocs[it] }
                        val invAddr = investigatedInput.trim()
                        val newAddr = if (selectedCode == "NewAddress") nouvelleAdresseInput.trim() else null
                        val cmt = comment.trim().ifBlank { null }

                        if (isUntreated && selectedCode == "OutOfArea") {
                            if (selectedBrigade != null) {
                                onSubmitOutOfArea(invAddr, selectedBrigade.id, cmt, docsToSend)
                            }
                        } else if (isUntreated) {
                            onSubmitLocalisation(selectedCode, invAddr, newAddr, cmt, docsToSend)
                        } else if (isTreated && detail?.currentLocalisationId != null) {
                            onSubmitCorrection(selectedCode, invAddr, newAddr, cmt, docsToSend)
                        }
                        isExamining = false
                    },
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary)
                ) {
                    Text("Confirmer")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showConfirmationDialog = false },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Annuler")
                }
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = c.surface
        )
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Reservist Summary Card (Matching the photo design)
        ReservistSummaryCard(dossier)

        // 2. Examen de l'adresse Card
        if (!isExamining) {
            // Primary action card (Collapsed state)
            AppCard(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(c.primarySoft),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Default.HomeWork, null, tint = c.primary, modifier = Modifier.size(26.dp)) }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text("Examen de l'adresse", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                            Text("Vérifier et valider l'adresse du réserviste.", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                    }

                    val isPendingTransfer = stateName == "InTransitToBrigade" || detail?.hasPendingTransfer == true

                    if (isPendingTransfer) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(c.surfaceAlt)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Pending, null, tint = c.textMuted, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Transfert en cours...", style = MaterialTheme.typography.bodySmall, color = c.textMuted, fontWeight = FontWeight.Medium)
                        }
                    } else if (isTreated) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { pendingDecisionAction = DecisionAction.VALIDATE_AND_TRANSFER },
                                enabled = !isSubmitting,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Valider et transmettre", style = MaterialTheme.typography.labelLarge)
                            }

                            Button(
                                onClick = { isExamining = true },
                                enabled = !isSubmitting,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Corriger le résultat", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    } else if (isValidated) {
                        Button(
                            onClick = { pendingDecisionAction = DecisionAction.SEND_TO_COMPANY },
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Transmettre à la compagnie", style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        Button(
                            onClick = { isExamining = true },
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                            contentPadding = PaddingValues(horizontal = 22.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Examiner", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        } else {
            // Primary action card (Expanded Examination Form)
            AppCard(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Examen de l'adresse", style = MaterialTheme.typography.titleMedium, color = c.textPrimary, fontWeight = FontWeight.Bold)
                        Button(
                            onClick = { isExamining = false },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Text("Réduire", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    // Résultat dropdown
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text("Résultat", style = MaterialTheme.typography.bodySmall, color = c.textSecondary, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, c.border, RoundedCornerShape(10.dp))
                                .background(c.surfaceAlt)
                                .clickable { dropdownExpanded = true }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(selectedOutcome, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
                                Icon(Icons.Default.ArrowDropDown, null, tint = c.textMuted)
                            }

                            DropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false }
                            ) {
                                outcomes.forEach { outcome ->
                                    DropdownMenuItem(
                                        text = { Text(outcome, style = MaterialTheme.typography.bodyMedium) },
                                        onClick = {
                                            selectedOutcome = outcome
                                            dropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Adresse examinée (Read-only)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text("Adresse examinée", style = MaterialTheme.typography.bodySmall, color = c.textSecondary, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = investigatedInput,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = c.border,
                                focusedBorderColor = c.primary,
                                unfocusedContainerColor = c.surfaceAlt,
                                focusedContainerColor = c.surfaceAlt
                            ),
                            singleLine = true
                        )
                    }

                    // Conditional Input Field when "Nouvelle adresse" selected
                    if (selectedCode == "NewAddress") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text("Saisir la nouvelle adresse *", style = MaterialTheme.typography.bodySmall, color = c.textSecondary, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = nouvelleAdresseInput,
                                onValueChange = { if (it.length <= 1000) nouvelleAdresseInput = it },
                                placeholder = { Text("Entrer la nouvelle adresse...") },
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = c.border,
                                    focusedBorderColor = c.primary
                                ),
                                singleLine = true
                            )
                        }
                    }

                    // Cascading Dropdowns for "Hors zone" (Région -> Compagnie -> Brigade)
                    if (selectedCode == "OutOfArea") {
                        LaunchedEffect(Unit) {
                            onLoadRegions()
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, c.border, RoundedCornerShape(10.dp))
                                .background(c.surfaceAlt)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Destination hors zone", style = MaterialTheme.typography.titleSmall, color = c.textPrimary, fontWeight = FontWeight.Bold)

                            // 1. Région Dropdown
                            var regionExpanded by remember { mutableStateOf(false) }
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text("Région *", style = MaterialTheme.typography.bodySmall, color = c.textMuted)
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, c.border, RoundedCornerShape(10.dp))
                                        .background(c.surface)
                                        .clickable { regionExpanded = true }
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(selectedRegion?.name ?: "Sélectionner une région...", style = MaterialTheme.typography.bodyMedium, color = if (selectedRegion != null) c.textPrimary else c.textMuted)
                                        Icon(Icons.Default.ArrowDropDown, null, tint = c.textMuted)
                                    }

                                    DropdownMenu(
                                        expanded = regionExpanded,
                                        onDismissRequest = { regionExpanded = false }
                                    ) {
                                        regions.forEach { reg ->
                                            DropdownMenuItem(
                                                text = { Text("${reg.code} - ${reg.name}", style = MaterialTheme.typography.bodyMedium) },
                                                onClick = {
                                                    onSelectRegion(reg)
                                                    regionExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // 2. Compagnie Dropdown
                            if (selectedRegion != null) {
                                var companyExpanded by remember { mutableStateOf(false) }
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text("Compagnie *", style = MaterialTheme.typography.bodySmall, color = c.textMuted)
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, c.border, RoundedCornerShape(10.dp))
                                            .background(c.surface)
                                            .clickable { companyExpanded = true }
                                            .padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(selectedCompany?.name ?: "Sélectionner une compagnie...", style = MaterialTheme.typography.bodyMedium, color = if (selectedCompany != null) c.textPrimary else c.textMuted)
                                            Icon(Icons.Default.ArrowDropDown, null, tint = c.textMuted)
                                        }

                                        DropdownMenu(
                                            expanded = companyExpanded,
                                            onDismissRequest = { companyExpanded = false }
                                        ) {
                                            companies.forEach { comp ->
                                                DropdownMenuItem(
                                                    text = { Text("${comp.code} - ${comp.name}", style = MaterialTheme.typography.bodyMedium) },
                                                    onClick = {
                                                        onSelectCompany(comp)
                                                        companyExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 3. Brigade Dropdown
                            if (selectedCompany != null) {
                                var brigadeExpanded by remember { mutableStateOf(false) }
                                val selectableBrigades = brigades.filter { it.id != detail?.dossierId && it.isActive }
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text("Brigade de destination *", style = MaterialTheme.typography.bodySmall, color = c.textMuted)
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, c.border, RoundedCornerShape(10.dp))
                                            .background(c.surface)
                                            .clickable { brigadeExpanded = true }
                                            .padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(selectedBrigade?.name ?: "Sélectionner une brigade...", style = MaterialTheme.typography.bodyMedium, color = if (selectedBrigade != null) c.textPrimary else c.textMuted)
                                            Icon(Icons.Default.ArrowDropDown, null, tint = c.textMuted)
                                        }

                                        DropdownMenu(
                                            expanded = brigadeExpanded,
                                            onDismissRequest = { brigadeExpanded = false }
                                        ) {
                                            selectableBrigades.forEach { br ->
                                                DropdownMenuItem(
                                                    text = { Text("${br.code} - ${br.name}", style = MaterialTheme.typography.bodyMedium) },
                                                    onClick = {
                                                        onSelectBrigade(br)
                                                        brigadeExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text("Commentaire (facultatif)", style = MaterialTheme.typography.bodySmall, color = c.textSecondary, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = comment,
                            onValueChange = { if (it.length <= 2000) comment = it },
                            modifier = Modifier.fillMaxWidth().height(80.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = c.border,
                                focusedBorderColor = c.primary
                            )
                        )
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Documents justificatifs", style = MaterialTheme.typography.bodySmall, color = c.textSecondary, fontWeight = FontWeight.Medium)
                            Text("${requiredParts.count { pickedDocs.containsKey(it) }} / ${requiredParts.size} ajoutés", style = MaterialTheme.typography.bodySmall, color = c.textMuted)
                        }
                        Spacer(Modifier.height(8.dp))

                        if (requiredParts.isEmpty()) {
                            Text("Aucun document requis pour cette option.", style = MaterialTheme.typography.bodySmall, color = c.textMuted)
                        } else {
                            requiredParts.forEach { partName ->
                                val doc = pickedDocs[partName]
                                val partLabel = when (partName) {
                                    "ResidenceCertificate" -> "Certificat de résidence"
                                    "DeathCertificate" -> "Certificat de décès"
                                    "IncarcerationBulletin" -> "Bulletin d'écrou"
                                    "PV" -> "Procès-verbal (PV)"
                                    else -> partName
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, c.border, RoundedCornerShape(10.dp))
                                        .background(c.surfaceAlt)
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Default.Description, null, tint = c.primary, modifier = Modifier.size(24.dp))
                                            Spacer(Modifier.width(12.dp))
                                            Column {
                                                Text(partLabel, style = MaterialTheme.typography.titleSmall, color = c.textPrimary, fontWeight = FontWeight.Medium)
                                                if (doc != null) {
                                                    Text(doc.fileName, style = MaterialTheme.typography.bodySmall, color = c.success)
                                                    Text("${doc.bytes.size / 1024} Ko", style = MaterialTheme.typography.bodySmall, color = c.textMuted)
                                                } else {
                                                    Text("Aucun fichier sélectionné", style = MaterialTheme.typography.bodySmall, color = c.textMuted)
                                                }
                                            }
                                        }

                                        if (doc != null) {
                                            TextButton(
                                                onClick = {
                                                    pickedDocs = pickedDocs - partName
                                                }
                                            ) {
                                                Text("Supprimer")
                                            }
                                        } else {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(
                                                    onClick = {
                                                        fileError = null
                                                        val testName = when (partName) {
                                                            "ResidenceCertificate" -> "certificat_residence_test.pdf"
                                                            "DeathCertificate" -> "certificat_deces_test.pdf"
                                                            "IncarcerationBulletin" -> "bulletin_ecrou_test.pdf"
                                                            "PV" -> "pv_investigation_test.pdf"
                                                            else -> "document_test.pdf"
                                                        }
                                                        val dummyPdfHeader = "%PDF-1.4\n1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj\n2 0 obj<</Type/Pages/Count 1/Kids[3 0 R]>>endobj\n3 0 obj<</Type/Page/MediaBox[0 0 612 792]/Parent 2 0 R/Resources<<>>>>endobj\nxref\n0 4\n0000000000 65535 f \n0000000009 00000 n \n0000000052 00000 n \n00000000101 00000 n \ntrailer<</Size 4/Root 1 0 R>>\nstartxref\n178\n%%EOF"
                                                        val dummyBytes = dummyPdfHeader.toByteArray(Charsets.ISO_8859_1)
                                                        pickedDocs = pickedDocs + (partName to UploadDocument(partName, testName, "application/pdf", dummyBytes))
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier.height(36.dp)
                                                ) {
                                                    Text("Test", fontSize = 11.sp)
                                                }
                                                Button(
                                                    onClick = {
                                                        activePartToPick = partName
                                                        filePicker.launch(arrayOf("application/pdf", "image/jpeg", "image/png"))
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier.height(36.dp)
                                                ) {
                                                    Text("Ajouter", fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                        }

                        Spacer(Modifier.height(2.dp))
                        Text("PDF, JPEG ou PNG · 200 Ko maximum par fichier · Documents obligatoires", style = MaterialTheme.typography.bodySmall, color = c.textMuted, fontSize = 11.sp)
                        if (fileError != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(fileError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isUntreated) {
                                Button(
                                    onClick = {
                                        fileError = null
                                        if (investigatedInput.isBlank()) {
                                            fileError = "Veuillez renseigner l'adresse examinée."
                                            return@Button
                                        }
                                        if (selectedCode == "NewAddress" && nouvelleAdresseInput.isBlank()) {
                                            fileError = "Veuillez saisir la nouvelle adresse."
                                            return@Button
                                        }
                                        if (selectedCode == "OutOfArea" && selectedBrigade == null) {
                                            fileError = "Veuillez sélectionner la brigade de destination."
                                            return@Button
                                        }
                                        val missingDocs = requiredParts.filter { !pickedDocs.containsKey(it) }
                                        if (missingDocs.isNotEmpty()) {
                                            val missingNames = missingDocs.map { p ->
                                                when (p) {
                                                    "ResidenceCertificate" -> "Certificat de résidence"
                                                    "DeathCertificate" -> "Certificat de décès"
                                                    "IncarcerationBulletin" -> "Bulletin d'écrou"
                                                    "PV" -> "PV"
                                                    else -> p
                                                }
                                            }.joinToString(", ")
                                            fileError = "Veuillez ajouter le document obligatoire ($missingNames)."
                                            return@Button
                                        }
                                        showConfirmationDialog = true
                                    },
                                    enabled = !isSubmitting,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                                    modifier = Modifier.height(46.dp)
                                ) {
                                    Text(if (isSubmitting) "Envoi..." else "Enregistrer la localisation", fontWeight = FontWeight.Medium)
                                }
                            } else if (isTreated) {
                                if (detail?.currentLocalisationId != null) {
                                    Button(
                                        onClick = {
                                            fileError = null
                                            if (selectedCode == "NewAddress" && nouvelleAdresseInput.isBlank()) {
                                                fileError = "Veuillez saisir la nouvelle adresse."
                                                return@Button
                                            }
                                            val missingDocs = requiredParts.filter { !pickedDocs.containsKey(it) }
                                            if (missingDocs.isNotEmpty()) {
                                                val missingNames = missingDocs.map { p ->
                                                    when (p) {
                                                        "ResidenceCertificate" -> "Certificat de résidence"
                                                        "DeathCertificate" -> "Certificat de décès"
                                                        "IncarcerationBulletin" -> "Bulletin d'écrou"
                                                        "PV" -> "PV"
                                                        else -> p
                                                    }
                                                }.joinToString(", ")
                                                fileError = "Veuillez ajouter le document obligatoire ($missingNames)."
                                                return@Button
                                            }
                                            showConfirmationDialog = true
                                        },
                                        enabled = !isSubmitting,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                                        modifier = Modifier.height(46.dp)
                                    ) {
                                        Text(if (isSubmitting) "Envoi..." else "Corriger le résultat", fontWeight = FontWeight.Medium)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                }

                                Button(
                                    onClick = { pendingDecisionAction = DecisionAction.VALIDATE_AND_TRANSFER },
                                    enabled = !isSubmitting,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                                    modifier = Modifier.height(46.dp)
                                ) {
                                    Text("Valider et transmettre", fontWeight = FontWeight.Medium)
                                }
                            } else if (isValidated) {
                                Button(
                                    onClick = { pendingDecisionAction = DecisionAction.SEND_TO_COMPANY },
                                    enabled = !isSubmitting,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                                    modifier = Modifier.height(46.dp)
                                ) {
                                    Text(if (isSubmitting) "Envoi..." else "Transmettre à la compagnie", fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                        if (!correctionMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                correctionMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (correctionMessage!!.contains("succès")) c.success else MaterialTheme.colorScheme.error,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReservistSummaryCard(dossier: Dossier) {
    val c = MaterialTheme.app
    val subtitleText = listOf(dossier.mle, dossier.cin).filter { it.isNotBlank() }.joinToString(" · ")

    AppCard(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Circle Person Icon Avatar
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(c.surfaceAlt),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonOutline,
                        contentDescription = null,
                        tint = c.textPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(Modifier.width(16.dp))

                Column {
                    // Bold Name
                    Text(
                        text = dossier.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = c.textPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    if (subtitleText.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        // Mle BR ... · CIN ...
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary
                        )
                    }

                    if (dossier.treatment.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        // Status/Treatment Text in Green/Tone
                        Text(
                            text = dossier.treatment,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (dossier.treatment.contains("Traité") || dossier.treatment.contains("Validé")) c.success else c.warning,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExpandableSection(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = MaterialTheme.app
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "chevron")

    AppCard(Modifier.fillMaxWidth().animateContentSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .clickable { expanded = !expanded }
                .padding(horizontal = 22.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(c.surfaceAlt),
                    contentAlignment = Alignment.Center
                ) { Icon(icon, null, tint = c.primary, modifier = Modifier.size(20.dp)) }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                    if (subtitle != null) {
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.textMuted)
                    }
                }
            }
            Icon(
                Icons.Default.KeyboardArrowDown,
                contentDescription = if (expanded) "Réduire" else "Développer",
                tint = c.textSecondary,
                modifier = Modifier.rotate(rotation)
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(Modifier.fillMaxWidth().padding(start = 76.dp, end = 22.dp, bottom = 20.dp), content = content)
        }
    }
}

@Preview(name = "Tablet Landscape", showBackground = true, widthDp = 1280, heightDp = 800)
@Preview(name = "Phone Stacked", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
fun DossierDetailPreview() {
    MOB1Theme {
        DossierDetailContent(
            dossier = Dossier(
                id = "1",
                name = "El Mansouri Youssef",
                mle = "123456",
                cin = "AB123456",
                grade = "Sergent",
                region = "Rabat-Salé-Kénitra",
                company = "1ère Compagnie",
                treatment = "En cours"
            )
        )
    }
}
