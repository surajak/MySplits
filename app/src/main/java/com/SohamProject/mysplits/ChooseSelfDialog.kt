package com.SohamProject.mysplits

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.SohamProject.mysplits.ui.theme.Mint
import com.SohamProject.mysplits.ui.theme.MintSoft

@Composable
fun ChooseSelfDialog(
    group: Group,
    members: List<Member>,
    accountName: String,
    ownedPersonIds: Set<String>, // personIds already owned by current user
    onChooseExisting: (Member) -> Unit,
    onAddNew: () -> Unit,
    onDismiss: (() -> Unit)? = null
) {
    val newMemberName = accountName.ifBlank { "You" }

    // Filter out members already owned by current user
    val availableMembers = members.filter { member ->
        member.personId.isBlank() || member.personId !in ownedPersonIds
    }

    AlertDialog(
        onDismissRequest = { onDismiss?.invoke() },
        title = { Text("Which one are you?") },
        text = {
            Column {
                Text(
                    "Select your name in ${group.name}. Your choice stays on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.heightIn(min = 12.dp))

                if (availableMembers.isEmpty()) {
                    Text(
                        "All members in this group are already claimed. You'll be added as a new member.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp).fillMaxWidth()
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(items = availableMembers, key = { it.id }) { member ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { onChooseExisting(member) }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MintSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        member.name.take(1).uppercase(),
                                        color = Mint,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    member.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.heightIn(min = 12.dp))
                HorizontalDivider()
                Spacer(Modifier.heightIn(min = 4.dp))

                TextButton(
                    onClick = onAddNew,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("None of them — add me as $newMemberName")
                }
            }
        },
        confirmButton = {
            if (onDismiss != null) {
                TextButton(onClick = onDismiss) { Text("Later") }
            }
        }
    )
}
