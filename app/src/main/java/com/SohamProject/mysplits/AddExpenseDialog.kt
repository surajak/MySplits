package com.SohamProject.mysplits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.util.Locale
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@Composable
fun AddExpenseDialog(
    members: List<Member>,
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

    val selectedPayerIds = remember(initialPayers) {
        mutableStateListOf<Int>().apply { addAll(initialPayers.keys) }
    }
    val payerAmounts = remember(initialPayers) {
        mutableStateMapOf<Int, String>().apply {
            initialPayers.forEach { (id, amount) -> put(id, formatAmount(amount)) }
        }
    }
    val involvedIds = remember(initialWeights) {
        mutableStateListOf<Int>().apply {
            if (initialWeights.isNotEmpty()) addAll(initialWeights.keys)
            else addAll(members.map { it.id })
        }
    }
    val involvedWeights = remember(initialWeights) {
        mutableStateMapOf<Int, String>().apply {
            if (initialWeights.isNotEmpty()) {
                initialWeights.forEach { (id, weight) -> put(id, formatAmount(weight)) }
            } else {
                members.forEach { put(it.id, formatAmount(it.defaultWeight)) }
            }
        }
    }

    fun isValidNumber(input: String) = input.all { it.isDigit() || it == '.' }

    fun redistributePayers(lockedId: Int, newValue: Double, total: Double) {
        val targets = selectedPayerIds.filter { it != lockedId }
        if (targets.isEmpty()) return
        val split = (total - newValue) / targets.size
        targets.forEach { id -> payerAmounts[id] = formatAmount(split) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialDescription.isEmpty()) "Add expense" else "Edit expense",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    placeholder = { Text("Dinner, tickets, fuel…") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = totalAmountString,
                    onValueChange = { input ->
                        if (isValidNumber(input)) {
                            totalAmountString = input
                            if (selectedPayerIds.size == 1) {
                                payerAmounts[selectedPayerIds.first()] = input
                            }
                        }
                    },
                    label = { Text("Total amount ($)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )

                HorizontalDivider()
                Text("Who paid?", fontWeight = FontWeight.Bold)
                members.forEach { member ->
                    val isSelected = selectedPayerIds.contains(member.id)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    selectedPayerIds.add(member.id)
                                } else {
                                    selectedPayerIds.remove(member.id)
                                    payerAmounts.remove(member.id)
                                }
                                val total = totalAmountString.toDoubleOrNull() ?: 0.0
                                if (selectedPayerIds.isNotEmpty()) {
                                    val split = total / selectedPayerIds.size
                                    selectedPayerIds.forEach { id -> payerAmounts[id] = formatAmount(split) }
                                }
                            }
                        )
                        Text(member.name, modifier = Modifier.weight(1f))
                        if (isSelected) {
                            OutlinedTextField(
                                value = payerAmounts[member.id] ?: "",
                                onValueChange = { input ->
                                    if (isValidNumber(input)) {
                                        payerAmounts[member.id] = input
                                        redistributePayers(
                                            member.id,
                                            input.toDoubleOrNull() ?: 0.0,
                                            totalAmountString.toDoubleOrNull() ?: 0.0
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

                HorizontalDivider()
                Text("Split between (weights)", fontWeight = FontWeight.Bold)
                members.forEach { member ->
                    val isInvolved = involvedIds.contains(member.id)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isInvolved,
                            onCheckedChange = { checked ->
                                if (checked) involvedIds.add(member.id) else involvedIds.remove(member.id)
                            }
                        )
                        Text(member.name, modifier = Modifier.weight(1f))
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

                val total = totalAmountString.toDoubleOrNull()
                val paid = payerAmounts.values.sumOf { it.toDoubleOrNull() ?: 0.0 }
                if (total != null && kotlin.math.abs(paid - total) > 0.01) {
                    Text(
                        "Paid amounts must add up to the total. Difference: ${formatAmount(kotlin.math.abs(paid - total))}",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            val total = totalAmountString.toDoubleOrNull()
            val finalPayers = payerAmounts.mapValues { it.value.toDoubleOrNull() ?: 0.0 }
            val paid = finalPayers.values.sum()
            val finalInvolved = involvedIds.associateWith { id ->
                involvedWeights[id]?.toDoubleOrNull() ?: 0.0
            }
            val valid = description.isNotBlank() &&
                total != null && total > 0 &&
                kotlin.math.abs(paid - total) <= 0.01 &&
                finalInvolved.isNotEmpty() &&
                finalInvolved.values.all { it > 0 }

            Button(
                onClick = { onConfirm(description, total!!, finalPayers, finalInvolved) },
                enabled = valid
            ) {
                Text(if (initialDescription.isEmpty()) "Add" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatAmount(value: Double): String = String.format(Locale.US, "%.2f", value)
