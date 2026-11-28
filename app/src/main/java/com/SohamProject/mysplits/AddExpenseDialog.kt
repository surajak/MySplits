package com.SohamProject.mysplits

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Note
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalTaxi
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.util.Locale

private val CategoryPink = Color(0xFFF06292)

@Composable
fun AddExpenseDialog(
    members: List<Member>,
    selfMemberId: Int? = null,
    groupName: String = "",
    initialDescription: String = "",
    initialAmount: Double? = null,
    initialPayers: Map<Int, Double> = emptyMap(),
    initialWeights: Map<Int, Double> = emptyMap(),
    onDismiss: () -> Unit,
    onConfirm: (String, Double, Map<Int, Double>, Map<Int, Double>) -> Unit
) {
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }
    var totalAmountString by remember(initialAmount) {
        mutableStateOf(initialAmount?.let { formatAmount(it) } ?: "")
    }
    var showPeople by remember { mutableStateOf(false) }
    var showSplit by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf("") }

    val orderedMembers = remember(members, selfMemberId) {
        val self = members.firstOrNull { it.id == selfMemberId }
        if (self != null) listOf(self) + members.filterNot { it.id == self.id } else members
    }
    val defaultPayerId = selfMemberId ?: orderedMembers.firstOrNull()?.id

    fun memberLabel(member: Member): String =
        if (member.id == selfMemberId) "YOU" else member.name

    val selectedPayerIds = remember(initialPayers, defaultPayerId) {
        mutableStateListOf<Int>().apply {
            if (initialPayers.isNotEmpty()) addAll(initialPayers.keys)
            else defaultPayerId?.let { add(it) }
        }
    }
    val payerAmounts = remember(initialPayers, defaultPayerId, initialAmount) {
        mutableStateMapOf<Int, String>().apply {
            if (initialPayers.isNotEmpty()) {
                initialPayers.forEach { (id, amount) -> put(id, formatAmount(amount)) }
            } else {
                defaultPayerId?.let { id ->
                    put(id, initialAmount?.let { formatAmount(it) } ?: "")
                }
            }
        }
    }
    val involvedIds = remember(initialWeights, orderedMembers) {
        mutableStateListOf<Int>().apply {
            if (initialWeights.isNotEmpty()) addAll(initialWeights.keys)
            else addAll(orderedMembers.map { it.id })
        }
    }
    val involvedWeights = remember(initialWeights, orderedMembers) {
        mutableStateMapOf<Int, String>().apply {
            if (initialWeights.isNotEmpty()) {
                initialWeights.forEach { (id, weight) -> put(id, formatAmount(weight)) }
            } else {
                orderedMembers.forEach { put(it.id, formatAmount(it.defaultWeight)) }
            }
        }
    }

    fun isValidNumber(input: String) = input.all { it.isDigit() || it == '.' }

    fun splitPayersEvenly() {
        val total = totalAmountString.toDoubleOrNull() ?: 0.0
        if (selectedPayerIds.isEmpty()) return
        val share = total / selectedPayerIds.size
        selectedPayerIds.forEach { id -> payerAmounts[id] = formatAmount(share) }
    }

    fun redistributePayers(lockedId: Int, newValue: Double, total: Double) {
        val targets = selectedPayerIds.filter { it != lockedId }
        if (targets.isEmpty()) return
        val split = (total - newValue) / targets.size
        targets.forEach { id -> payerAmounts[id] = formatAmount(split) }
    }

    fun handleKey(key: String) {
        when (key) {
            "del" -> if (totalAmountString.isNotEmpty()) {
                totalAmountString = totalAmountString.dropLast(1)
            }
            "." -> if (!totalAmountString.contains(".")) {
                totalAmountString = if (totalAmountString.isEmpty()) "0." else "$totalAmountString."
            }
            else -> if (totalAmountString.length < 12) {
                totalAmountString += key
            }
        }
        if (selectedPayerIds.size == 1) {
            payerAmounts[selectedPayerIds.first()] = totalAmountString
        }
    }

    val total = totalAmountString.toDoubleOrNull()
    val finalPayers = payerAmounts.mapValues { it.value.toDoubleOrNull() ?: 0.0 }
    val paid = finalPayers.values.sum()
    val finalInvolved = involvedIds.associateWith { id ->
        involvedWeights[id]?.toDoubleOrNull() ?: 0.0
    }
    val weightSum = finalInvolved.values.sum()
    val perPerson = if (total != null && weightSum > 0) total / weightSum else 0.0
    val valid = description.isNotBlank() &&
        total != null && total > 0 &&
        kotlin.math.abs(paid - total) <= 0.01 &&
        finalInvolved.isNotEmpty() &&
        finalInvolved.values.all { it > 0 }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                    Text(
                        if (initialDescription.isEmpty()) "Add an expense" else "Edit expense",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { onConfirm(description.trim(), total!!, finalPayers, finalInvolved) },
                        enabled = valid
                    ) {
                        Text("Save")
                    }
                }
                HorizontalDivider()

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "With you and:",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .clickable { showPeople = !showPeople }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                if (groupName.isBlank()) "Everyone" else groupName.take(20),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    if (showPeople) {
                        Spacer(Modifier.height(12.dp))
                        orderedMembers.forEach { member ->
                            val isInvolved = involvedIds.contains(member.id)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isInvolved,
                                    onCheckedChange = { checked ->
                                        if (checked) involvedIds.add(member.id)
                                        else involvedIds.remove(member.id)
                                    }
                                )
                                Text(memberLabel(member), modifier = Modifier.weight(1f))
                                if (isInvolved) {
                                    OutlinedTextField(
                                        value = involvedWeights[member.id] ?: "1.0",
                                        onValueChange = { input ->
                                            if (isValidNumber(input)) involvedWeights[member.id] = input
                                        },
                                        modifier = Modifier.width(76.dp),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CategoryPink.copy(alpha = 0.16f))
                                .border(1.dp, CategoryPink, RoundedCornerShape(12.dp))
                                .clickable { hint = "Category detection coming soon" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.LocalTaxi,
                                contentDescription = "Category",
                                tint = CategoryPink,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            placeholder = { Text("Taxi") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                    Text(
                        "Taxi · auto-detected category",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 60.dp, top = 4.dp)
                    )

                    Spacer(Modifier.height(20.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { hint = "Currency: USD · more currencies coming soon" }) {
                            Text(
                                "$",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            if (totalAmountString.isEmpty()) "0" else totalAmountString,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 44.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.End
                        )
                    }
                    HorizontalDivider()

                    Spacer(Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable { showSplit = !showSplit }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            "Paid by you and split equally",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        "(${formatAmount(perPerson)}/person)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp, top = 8.dp)
                    )

                    if (showSplit) {
                        Spacer(Modifier.height(12.dp))
                        Text("Who paid?", style = MaterialTheme.typography.titleSmall)
                        orderedMembers.forEach { member ->
                            val isSelected = selectedPayerIds.contains(member.id)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        if (checked) selectedPayerIds.add(member.id)
                                        else {
                                            selectedPayerIds.remove(member.id)
                                            payerAmounts.remove(member.id)
                                        }
                                        splitPayersEvenly()
                                    }
                                )
                                Text(memberLabel(member), modifier = Modifier.weight(1f))
                                if (isSelected) {
                                    OutlinedTextField(
                                        value = payerAmounts[member.id] ?: "",
                                        onValueChange = { input ->
                                            if (isValidNumber(input)) {
                                                payerAmounts[member.id] = input
                                                redistributePayers(
                                                    member.id,
                                                    input.toDoubleOrNull() ?: 0.0,
                                                    total ?: 0.0
                                                )
                                            }
                                        },
                                        modifier = Modifier.width(92.dp),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                                    )
                                }
                            }
                        }
                        if (total != null && kotlin.math.abs(paid - total) > 0.01) {
                            Text(
                                "Paid amounts must add up to the total. Difference: ${formatAmount(kotlin.math.abs(paid - total))}",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    if (hint.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            hint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(20.dp))
                    MetadataToolbar(
                        groupLabel = if (groupName.isBlank()) "Group" else groupName.take(12),
                        onHint = { hint = it }
                    )
                }

                HorizontalDivider()
                NumberKeypad(onKey = { handleKey(it) })
            }
        }
    }
}

@Composable
private fun MetadataToolbar(groupLabel: String, onHint: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        MetaAction(Icons.Default.CalendarToday, "Today") { onHint("Date picker coming soon") }
        MetaAction(Icons.Default.Groups, groupLabel) { onHint("Group switcher coming soon") }
        MetaAction(Icons.Default.PhotoCamera, "Receipt") { onHint("Receipt upload coming soon") }
        MetaAction(Icons.AutoMirrored.Filled.Note, "Notes") { onHint("Notes coming soon") }
    }
}

@Composable
private fun MetaAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun NumberKeypad(onKey: (String) -> Unit) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf(".", "0", "del")
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { key ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onKey(key) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (key == "del") {
                            Icon(
                                Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = "Delete last digit",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                key,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatAmount(value: Double): String = String.format(Locale.US, "%.2f", value)
