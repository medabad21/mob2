package com.example.mob1.presentation.dossier

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.mob1.domain.model.Dossier
import com.example.mob1.presentation.components.*
import com.example.mob1.presentation.login.WelcomeScreen
import com.example.mob1.ui.theme.MOB1Theme
import com.example.mob1.ui.theme.app

@Composable
fun DossierScreen(
    viewModel: DossierViewModel,
    onConnectClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    MOB1Theme(darkTheme = uiState.isDarkTheme) {
        val c = MaterialTheme.app
        val selected = uiState.selectedDossier

        if (!uiState.isLoggedIn) {
            WelcomeScreen(
                onConnectClick = onConnectClick,
                isLoading = uiState.isAuthLoading,
                errorMessage = uiState.authError
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(c.background)
                    .navigationBarsPadding()
            ) {
                TopHeader(
                    isDarkTheme = uiState.isDarkTheme,
                    onToggleTheme = viewModel::toggleTheme,
                    userName = uiState.loggedInUser,
                    userLogin = uiState.loggedInUser,
                    onLogout = onLogoutClick
                )

                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    Column(Modifier.widthIn(max = 1440.dp).fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
                        if (selected != null) {
                            Box(Modifier.padding(horizontal = 8.dp)) {
                                BreadcrumbBar(
                                    parts = listOf("Dossier"),
                                    onBack = { viewModel.selectDossier(null) }
                                )
                            }
                        } else {
                            Spacer(Modifier.height(8.dp))
                        }

                        AnimatedContent(
                            targetState = selected,
                            transitionSpec = {
                                if (targetState != null) {
                                    (slideInHorizontally { it / 6 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 6 } + fadeOut())
                                } else {
                                    (slideInHorizontally { -it / 6 } + fadeIn()) togetherWith (slideOutHorizontally { it / 6 } + fadeOut())
                                }
                            },
                            label = "screenTransition",
                            modifier = Modifier.weight(1f)
                        ) { dossier ->
                            if (dossier != null) {
                                DossierDetailContent(dossier, viewModel)
                            } else {
                                DossierListContent(uiState, viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DossierListContent(uiState: DossierUiState, viewModel: DossierViewModel) {
    val c = MaterialTheme.app
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxWidth < 600.dp

        Column(Modifier.fillMaxSize()) {
            // Top Section Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Localisation réservistes",
                        style = MaterialTheme.typography.titleLarge,
                        color = c.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Consultez et traitez les dossiers de votre périmètre.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.textSecondary
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Error Banner when Wi-Fi/API is offline
            if (uiState.errorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.WifiOff, null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = uiState.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        TextButton(onClick = { viewModel.loadDossiers() }) {
                            Text("Réessayer", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // KPI row
            val total = uiState.totalDossiersCount
            val toTreat = uiState.dossiers.count { it.treatment.startsWith("À traiter") || it.treatment.contains("Untreated") }
            val done = uiState.dossiers.count { it.treatment.contains("Traité") || it.treatment.contains("Validé") || (it.result != "—" && !it.treatment.startsWith("À traiter")) }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard("Total dossiers", "$total", Icons.Default.Folder, c.primary, c.primarySoft, Modifier.weight(1f))
                StatCard("À traiter", "$toTreat", Icons.Default.Pending, c.warning, c.warningSoft, Modifier.weight(1f))
                StatCard("Traités", "$done", Icons.Default.CheckCircle, c.success, c.successSoft, Modifier.weight(1f))
            }

            Spacer(Modifier.height(12.dp))

            // Search + actions toolbar & Refresh Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SearchField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::onSearchQueryChanged,
                    modifier = Modifier.weight(1f)
                )

                // Refresh Button to fetch live API data on demand
                IconButton(
                    onClick = { viewModel.loadDossiers() },
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.surface)
                        .border(1.dp, c.border, RoundedCornerShape(14.dp))
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Actualiser les données", tint = c.primary)
                }

                if (uiState.isFiltersOpen) {
                    // Traitement dropdown
                    var treatmentMenuOpen by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, c.border, RoundedCornerShape(14.dp))
                            .background(c.surface)
                            .clickable { treatmentMenuOpen = true }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(uiState.treatmentFilter, style = MaterialTheme.typography.bodyLarge, color = c.textPrimary, maxLines = 1)
                            Icon(Icons.Default.ArrowDropDown, null, tint = c.textMuted)
                        }
                        DropdownMenu(expanded = treatmentMenuOpen, onDismissRequest = { treatmentMenuOpen = false }) {
                            listOf(
                                "Tous",
                                "À traiter par la brigade",
                                "Traité par la brigade",
                                "En transit vers brigade",
                                "Validé par la brigade",
                                "Examen compagnie",
                                "Examen région"
                            ).forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt, style = MaterialTheme.typography.bodyLarge) },
                                    onClick = { viewModel.setTreatmentFilter(opt); treatmentMenuOpen = false }
                                )
                            }
                        }
                    }

                    // Résultat dropdown
                    var resultMenuOpen by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .weight(1.2f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, c.border, RoundedCornerShape(14.dp))
                            .background(c.surface)
                            .clickable { resultMenuOpen = true }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(uiState.resultFilter, style = MaterialTheme.typography.bodyLarge, color = c.textPrimary, maxLines = 1)
                            Icon(Icons.Default.ArrowDropDown, null, tint = c.textMuted)
                        }
                        DropdownMenu(expanded = resultMenuOpen, onDismissRequest = { resultMenuOpen = false }) {
                            listOf(
                                "Tous",
                                "Adresse initiale confirmée",
                                "Adresse inconnue",
                                "Décédé",
                                "À l'étranger",
                                "Écroué",
                                "Nouvelle adresse",
                                "Hors zone / autre brigade compétente"
                            ).forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt, style = MaterialTheme.typography.bodyLarge) },
                                    onClick = { viewModel.setResultFilter(opt); resultMenuOpen = false }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Table card or Centered Loading Indicator
            AppCard(Modifier.weight(1f).fillMaxWidth()) {
                if (uiState.isLoading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = c.primary)
                            Spacer(Modifier.height(12.dp))
                            Text("Chargement des données...", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                        }
                    }
                } else if (uiState.pagedDossiers.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.SearchOff, null, tint = c.textMuted, modifier = Modifier.size(48.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Aucun dossier disponible", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                            Text("Vérifiez votre connexion Wi-Fi ou actualisez.", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                        }
                    }
                } else {
                    LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                        items(uiState.pagedDossiers, key = { it.id }) { dossier ->
                            DossierRowItem(dossier, compact) { viewModel.selectDossier(dossier) }
                            HorizontalDivider(color = c.border.copy(alpha = 0.6f))
                        }
                    }
                }

                PaginationFooter(uiState, viewModel)
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.app
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Search, null, tint = c.textMuted, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text("Rechercher par nom, matricule ou CIN…", style = MaterialTheme.typography.bodyLarge, color = c.textMuted)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.textPrimary),
                cursorBrush = SolidColor(c.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Effacer",
                tint = c.textMuted,
                modifier = Modifier.size(20.dp).clickable { onValueChange("") }
            )
        }
    }
}

@Composable
private fun RowScope.HeaderCell(text: String, weight: Float) {
    val c = MaterialTheme.app
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = c.textMuted,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.weight(weight)
    )
}

@Composable
private fun DossierRowItem(dossier: Dossier, compact: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.app
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Reservist
        Row(Modifier.weight(3f), verticalAlignment = Alignment.CenterVertically) {
            InitialsAvatar(dossier.name)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(dossier.name, style = MaterialTheme.typography.titleSmall, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${dossier.mle} · ${dossier.cin}", style = MaterialTheme.typography.bodySmall, color = c.textMuted)
            }
        }

        // Region / Company
        if (!compact) {
            Column(Modifier.weight(2.2f)) {
                Text(dossier.region, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(dossier.company, style = MaterialTheme.typography.bodySmall, color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        // Treatment chip
        Box(Modifier.weight(2.4f)) {
            val tone = when {
                dossier.treatment.contains("Traité") || dossier.treatment.contains("Validé") -> ChipTone.Success
                dossier.treatment.contains("transit") -> ChipTone.Primary
                else -> ChipTone.Warning
            }
            StatusChip(dossier.treatment, tone)
        }

        // Result text
        Text(
            text = dossier.result,
            style = MaterialTheme.typography.bodyMedium,
            color = if (dossier.result == "—") c.textMuted else c.textPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Chevron arrow indicator for navigation
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = "Voir détail",
            tint = c.textMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun PaginationFooter(uiState: DossierUiState, viewModel: DossierViewModel) {
    val c = MaterialTheme.app
    val totalItems = uiState.filteredDossiers.size
    val startItem = if (totalItems == 0) 0 else uiState.page * uiState.pageSize + 1
    val endItem = minOf((uiState.page + 1) * uiState.pageSize, totalItems)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.surface)
            .border(1.dp, c.border)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Affichage $startItem - $endItem sur $totalItems dossiers",
            style = MaterialTheme.typography.bodySmall,
            color = c.textMuted
        )

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconButton(
                onClick = { viewModel.goToPage(uiState.page - 1) },
                enabled = uiState.page > 0
            ) { Icon(Icons.Default.ChevronLeft, "Page précédente", tint = if (uiState.page > 0) c.textPrimary else c.textMuted) }

            Text(
                text = "${uiState.page + 1} / ${uiState.totalPages}",
                style = MaterialTheme.typography.labelLarge,
                color = c.textPrimary
            )

            IconButton(
                onClick = { viewModel.goToPage(uiState.page + 1) },
                enabled = uiState.page < uiState.totalPages - 1
            ) { Icon(Icons.Default.ChevronRight, "Page suivante", tint = if (uiState.page < uiState.totalPages - 1) c.textPrimary else c.textMuted) }
        }
    }
}

@Preview(name = "Tablet Landscape", showBackground = true, widthDp = 1280, heightDp = 800)
@Preview(name = "Phone Portrait", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
fun DossierScreenPreview() {
    MOB1Theme {
        Box(Modifier.fillMaxSize()) {
            Text("Preview Placeholder")
        }
    }
}
