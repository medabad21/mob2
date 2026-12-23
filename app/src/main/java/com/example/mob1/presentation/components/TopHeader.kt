package com.example.mob1.presentation.components

import android.app.Activity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mob1.R
import com.example.mob1.ui.theme.app

/**
 * Top navigation bar: brand on the left, navigation pills in the center-left, actions + user menu on the right.
 */
@Composable
fun TopHeader(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    userName: String = "Synthetic Brigade",
    userLogin: String = "user-brigade",
    onLogout: (() -> Unit)? = null
) {
    val c = MaterialTheme.app
    var menuOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.sidebar)
            .statusBarsPadding()
            .height(76.dp)
            .padding(horizontal = 28.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Brand
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.logogr),
                contentDescription = "Logo MOB",
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text("MOB", style = MaterialTheme.typography.titleMedium, color = c.sidebarText, fontWeight = FontWeight.Bold)
            Text("v1.0", style = MaterialTheme.typography.bodySmall, color = c.sidebarTextMuted)
        }

        Spacer(Modifier.width(36.dp))

        // Navigation pills
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(c.sidebarSurface)
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            NavPill(Icons.Default.Folder, "Traitement dossier", selected = true)
        }

        Spacer(Modifier.weight(1f))

        // Actions (OpenInNew icon removed as requested)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            BarIconButton(
                icon = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                description = "Changer le thème",
                onClick = onToggleTheme
            )

            Spacer(Modifier.width(6.dp))

            // User chip with dropdown -> exits application on logout
            Box {
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(c.sidebarSurface)
                        .clickable { menuOpen = true }
                        .padding(start = 5.dp, end = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InitialsAvatar(userName, size = 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(userName, style = MaterialTheme.typography.labelLarge, color = c.sidebarText, maxLines = 1)
                        Text(userLogin, style = MaterialTheme.typography.bodySmall, color = c.sidebarTextMuted, maxLines = 1)
                    }
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Default.KeyboardArrowDown, null, tint = c.sidebarTextMuted, modifier = Modifier.size(20.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Déconnexion", color = c.danger) },
                        leadingIcon = { Icon(Icons.Default.Logout, null, tint = c.danger) },
                        onClick = {
                            menuOpen = false
                            if (onLogout != null) {
                                onLogout()
                            } else {
                                (context as? Activity)?.finishAffinity()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NavPill(icon: ImageVector, label: String, selected: Boolean) {
    val c = MaterialTheme.app
    Row(
        modifier = Modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(if (selected) c.sidebarActive else Color.Transparent)
            .clickable { }
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (selected) Color.White else c.sidebarTextMuted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else c.sidebarTextMuted
        )
    }
}

@Composable
private fun BarIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val c = MaterialTheme.app
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(c.sidebarSurface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = c.sidebarText, modifier = Modifier.size(22.dp))
    }
}

/** Page-level breadcrumb row; shows a "Retour" button when [onBack] is provided. */
@Composable
fun BreadcrumbBar(parts: List<String>, onBack: (() -> Unit)? = null) {
    val c = MaterialTheme.app
    Row(
        modifier = Modifier.fillMaxWidth().height(64.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Row(
                modifier = Modifier
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(c.surface)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.ArrowBack, "Retour", tint = c.textPrimary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Retour", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
            }
            Spacer(Modifier.width(16.dp))
        }
        parts.forEachIndexed { i, part ->
            val last = i == parts.lastIndex
            Text(
                part,
                style = MaterialTheme.typography.titleSmall,
                color = if (last) c.textPrimary else c.textMuted,
                fontWeight = if (last) FontWeight.Bold else FontWeight.Medium
            )
            if (!last) {
                Icon(Icons.Default.ChevronRight, null, tint = c.textMuted, modifier = Modifier.padding(horizontal = 6.dp).size(18.dp))
            }
        }
    }
}
