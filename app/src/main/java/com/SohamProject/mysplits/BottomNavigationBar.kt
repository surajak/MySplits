package com.SohamProject.mysplits

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Groups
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
import androidx.compose.ui.unit.dp

enum class BottomTab { FRIENDS, GROUPS, ACTIVITY, ACCOUNT }

val BottomTab.isImplemented: Boolean
    get() = true

@Composable
fun MySplitsBottomBar(
    activeTab: BottomTab,
    onTabSelected: (BottomTab) -> Unit
) {
    val inactive = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 0.dp) {
        Column(
            modifier = Modifier.navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomTabItem(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Person,
                    label = "Friends",
                    selected = activeTab == BottomTab.FRIENDS,
                    inactiveColor = inactive,
                    onClick = { onTabSelected(BottomTab.FRIENDS) }
                )
                BottomTabItem(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.Groups,
                    label = "Groups",
                    selected = activeTab == BottomTab.GROUPS,
                    inactiveColor = inactive,
                    onClick = { onTabSelected(BottomTab.GROUPS) }
                )

                ActivityTabItem(
                    modifier = Modifier.weight(1f),
                    selected = activeTab == BottomTab.ACTIVITY,
                    inactiveColor = inactive,
                    onClick = { onTabSelected(BottomTab.ACTIVITY) }
                )
                AccountTabItem(
                    modifier = Modifier.weight(1f),
                    selected = activeTab == BottomTab.ACCOUNT,
                    inactiveColor = inactive,
                    onClick = { onTabSelected(BottomTab.ACCOUNT) }
                )
            }
        }
    }
}

@Composable
private fun BottomTabItem(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    selected: Boolean,
    inactiveColor: Color,
    onClick: () -> Unit
) {
    val color = if (selected) MaterialTheme.colorScheme.primary else inactiveColor
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(24.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = color
        )
    }
}

@Composable
private fun ActivityTabItem(
    modifier: Modifier = Modifier,
    selected: Boolean,
    inactiveColor: Color,
    onClick: () -> Unit
) {
    val color = if (selected) MaterialTheme.colorScheme.primary else inactiveColor
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                Icons.Outlined.BarChart,
                contentDescription = "Activity",
                tint = color,
                modifier = Modifier.size(24.dp)
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .offset(x = 8.dp, y = (-8).dp)
                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    .background(MaterialTheme.colorScheme.error, CircleShape)
            )
        }
        Text(
            "Activity",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = color
        )
    }
}

@Composable
private fun AccountTabItem(
    modifier: Modifier = Modifier,
    selected: Boolean,
    inactiveColor: Color,
    onClick: () -> Unit
) {
    val color = if (selected) MaterialTheme.colorScheme.primary else inactiveColor
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Y",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Text(
            "Account",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = color
        )
    }
}
