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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.SohamProject.mysplits.ui.theme.Coral
import com.SohamProject.mysplits.ui.theme.Line
import com.SohamProject.mysplits.ui.theme.Mint
import com.SohamProject.mysplits.ui.theme.MintDark
import com.SohamProject.mysplits.ui.theme.MintSoft

enum class BottomTab { FRIENDS, GROUPS, ACTIVITY, ACCOUNT }

val BottomTab.isImplemented: Boolean
    get() = this != BottomTab.ACTIVITY

@Composable
fun MySplitsBottomBar(
    activeTab: BottomTab,
    onTabSelected: (BottomTab) -> Unit,
    onAddExpense: () -> Unit
) {
    val inactive = Color(0xFF5C6670)

    Surface(color = Color.White, shadowElevation = 0.dp) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Line)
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

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 48.dp, height = 36.dp)
                            .shadow(3.dp, RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .background(Mint)
                            .clickable(onClick = onAddExpense),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add expense",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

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
    val color = if (selected) Mint else inactiveColor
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
    val color = if (selected) Mint else inactiveColor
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
                    .border(1.5.dp, Color.White, CircleShape)
                    .background(Coral, CircleShape)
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
    val color = if (selected) Mint else inactiveColor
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
                .background(MintSoft),
            contentAlignment = Alignment.Center
        ) {
            Text("Y", style = MaterialTheme.typography.labelSmall, color = MintDark)
        }
        Text(
            "Account",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = color
        )
    }
}
