package com.SohamProject.mysplits

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement

@Composable
fun AddMemberDialog(
    existingNames: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (String, Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var weightString by remember { mutableStateOf("1.0") }

    val trimmedName = name.trim()
    val weight = weightString.toDoubleOrNull()
    val alreadyAdded = existingNames.any { it.equals(trimmedName, ignoreCase = true) }
    val valid = trimmedName.isNotBlank() && weight != null && weight > 0 && !alreadyAdded

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add member", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    placeholder = { Text("e.g. Asha") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = weightString,
                    onValueChange = {
                        if (it.all { char -> char.isDigit() || char == '.' }) weightString = it
                    },
                    label = { Text("Weight (1.0 = normal)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                if (weight != null && weight <= 0) {
                    Text(
                        "Weight must be greater than zero.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (alreadyAdded) {
                    Text(
                        "Already added in this group.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(trimmedName, weight!!) }, enabled = valid) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
