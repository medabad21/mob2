package com.example.mob1.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mob1.ui.theme.app

/** Elevated-looking card: flat surface + hairline border (modern, works in dark mode). */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = MaterialTheme.app
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(20.dp)),
        content = content
    )
}

/** Round avatar with the person's initials (first letters of the first two words). */
@Composable
fun InitialsAvatar(name: String, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    val c = MaterialTheme.app
    val initials = name.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(c.primarySoft),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleSmall,
            color = c.primary,
            fontWeight = FontWeight.Bold
        )
    }
}

enum class ChipTone { Neutral, Primary, Success, Warning, Danger }

/** Pill status chip with a leading dot. */
@Composable
fun StatusChip(text: String, tone: ChipTone = ChipTone.Neutral, showDot: Boolean = true) {
    val c = MaterialTheme.app
    val (bg, fg) = when (tone) {
        ChipTone.Neutral -> c.surfaceAlt to c.textSecondary
        ChipTone.Primary -> c.primarySoft to c.primary
        ChipTone.Success -> c.successSoft to c.success
        ChipTone.Warning -> c.warningSoft to c.warning
        ChipTone.Danger -> c.dangerSoft to c.danger
    }
    Surface(shape = CircleShape, color = bg) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showDot) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(fg))
                Spacer(Modifier.width(7.dp))
            }
            Text(text, style = MaterialTheme.typography.labelMedium, color = fg, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** KPI tile shown at the top of the dashboard-style list screen. */
@Composable
fun StatCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    accentSoft: Color,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.app
    AppCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Spacer(Modifier.height(2.dp))
                Text(value, style = MaterialTheme.typography.headlineSmall, color = c.textPrimary)
            }
        }
    }
}

/** Touch-friendly (48dp) square icon button used in the header. */
@Composable
fun HeaderIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit = {},
    tint: Color = MaterialTheme.app.textSecondary,
    background: Color = MaterialTheme.app.surface
) {
    val c = MaterialTheme.app
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .border(1.dp, c.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(22.dp))
    }
}
