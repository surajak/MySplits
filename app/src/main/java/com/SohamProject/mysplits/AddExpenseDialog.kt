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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.util.Locale

private val CategoryPink = Color(0xFFF06292)

private enum class SplitMode { SHARES, PERCENTAGE, AMOUNT }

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
    var showSplitOptions by remember { mutableStateOf(false) }
    var splitMode by remember { mutableStateOf(SplitMode.SHARES) }
    var showKeypad by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf("") }
    val touchedPercentIds = remember { mutableStateListOf<Int>() }
    val touchedAmountIds = remember { mutableStateListOf<Int>() }
    val focusManager = LocalFocusManager.current

    fun hideKeypad() {
        showKeypad = false
    }

    fun hideKeypadAndKeyboard() {
        showKeypad = false
        focusManager.clearFocus()
    }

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
                initialWeights.forEach { (id, weight) ->
                    put(id, formatSplitValue(maxOf(1.0, kotlin.math.round(weight))))
                }
            } else {
                orderedMembers.forEach { put(it.id, formatSplitValue(it.defaultWeight)) }
            }
        }
    }

    val total = totalAmountString.toDoubleOrNull()

    fun isValidNumber(input: String) = input.all { it.isDigit() || it == '.' }

    fun rebalanceInvolvedValues() {
        val ids = involvedIds.toList()
        if (ids.isEmpty()) return
        when (splitMode) {
            SplitMode.SHARES -> ids.forEach { id ->
                if (involvedWeights[id]?.toDoubleOrNull() == null) {
                    involvedWeights[id] = formatSplitValue(1.0)
                }
            }
            SplitMode.PERCENTAGE -> {
                val lockedIds = touchedPercentIds.filter { it in ids }
                val lockedSum = lockedIds.sumOf { involvedWeights[it]?.toDoubleOrNull() ?: 0.0 }
                val remainingIds = ids.filterNot { lockedIds.contains(it) }
                val remaining = maxOf(0.0, 100.0 - lockedSum)
                if (remainingIds.isNotEmpty()) {
                    val share = remaining / remainingIds.size
                    var running = 0.0
                    remainingIds.forEachIndexed { index, id ->
                        val raw = if (index == remainingIds.lastIndex) {
                            remaining - running
                        } else {
                            share
                        }
                        val value = formatSplitValue(raw).toDoubleOrNull() ?: raw
                        involvedWeights[id] = formatSplitValue(value)
                        running += value
                    }
                }
            }
            SplitMode.AMOUNT -> {
                val targetTotal = total ?: 0.0
                val lockedIds = touchedAmountIds.filter { it in ids }
                val lockedSum = lockedIds.sumOf { involvedWeights[it]?.toDoubleOrNull() ?: 0.0 }
                val remainingIds = ids.filterNot { lockedIds.contains(it) }
                val remaining = maxOf(0.0, targetTotal - lockedSum)
                if (remainingIds.isNotEmpty()) {
                    val share = remaining / remainingIds.size
                    var running = 0.0
                    remainingIds.forEachIndexed { index, id ->
                        val raw = if (index == remainingIds.lastIndex) {
                            remaining - running
                        } else {
                            share
                        }
                        val value = formatSplitValue(raw).toDoubleOrNull() ?: raw
                        involvedWeights[id] = formatSplitValue(value)
                        running += value
                    }
                }
            }
        }
    }

    fun addInvolvedMember(id: Int) {
        touchedPercentIds.clear()
        touchedAmountIds.clear()
        involvedIds.add(id)
        involvedWeights[id] = when (splitMode) {
            SplitMode.SHARES -> formatSplitValue(1.0)
            SplitMode.PERCENTAGE -> formatSplitValue(100.0 / involvedIds.size)
            SplitMode.AMOUNT -> formatSplitValue((total ?: 0.0) / involvedIds.size)
        }
        rebalanceInvolvedValues()
    }

    fun removeInvolvedMember(id: Int) {
        touchedPercentIds.clear()
        touchedAmountIds.clear()
        involvedIds.remove(id)
        involvedWeights.remove(id)
        rebalanceInvolvedValues()
    }

    fun adjustShares(id: Int, delta: Int) {
        hideKeypadAndKeyboard()
        val current = involvedWeights[id]?.toDoubleOrNull() ?: 1.0
        involvedWeights[id] = maxOf(1.0, current + delta).toLong().toString()
    }

    fun changeSplitMode(next: SplitMode) {
        if (next == splitMode) return
        touchedPercentIds.clear()
        touchedAmountIds.clear()
        val ids = involvedIds.toList()
        val values = ids.map { involvedWeights[it]?.toDoubleOrNull() ?: 0.0 }
        val valueSum = values.sum()
        val targetTotal = total ?: 0.0
        val count = ids.size.coerceAtLeast(1)
        val nextValues = when {
            splitMode == SplitMode.SHARES && next == SplitMode.PERCENTAGE ->
                values.map { if (valueSum > 0) it / valueSum * 100.0 else 100.0 / count }
            splitMode == SplitMode.SHARES && next == SplitMode.AMOUNT ->
                values.map { if (valueSum > 0) targetTotal * it / valueSum else targetTotal / count }
            splitMode == SplitMode.PERCENTAGE && next == SplitMode.SHARES ->
                values.map { maxOf(1.0, kotlin.math.round(it / 100.0 * count)) }
            splitMode == SplitMode.PERCENTAGE && next == SplitMode.AMOUNT ->
                values.map { targetTotal * it / 100.0 }
            splitMode == SplitMode.AMOUNT && next == SplitMode.SHARES ->
                values.map {
                    if (targetTotal > 0) {
                        maxOf(1.0, kotlin.math.round(it / targetTotal * count))
                    } else {
                        1.0
                    }
                }
            splitMode == SplitMode.AMOUNT && next == SplitMode.PERCENTAGE ->
                values.map { if (targetTotal > 0) it / targetTotal * 100.0 else 100.0 / count }
            else -> values
        }
        ids.forEachIndexed { index, id -> involvedWeights[id] = formatSplitValue(nextValues[index]) }
        splitMode = next
        rebalanceInvolvedValues()
    }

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
        if (splitMode == SplitMode.AMOUNT) rebalanceInvolvedValues()
    }

    val finalPayers = payerAmounts.mapValues { it.value.toDoubleOrNull() ?: 0.0 }
    val paid = finalPayers.values.sum()
    val finalInvolved = involvedIds.associateWith { id ->
        involvedWeights[id]?.toDoubleOrNull() ?: 0.0
    }
    val weightSum = finalInvolved.values.sum()
    val perPerson = if (total != null && weightSum > 0) total / weightSum else 0.0
    val splitTotalValid = when (splitMode) {
        SplitMode.SHARES -> weightSum > 0 && finalInvolved.values.all { value ->
            value >= 1.0 && kotlin.math.abs(value - value.toLong()) < 0.001
        }
        SplitMode.PERCENTAGE -> kotlin.math.abs(weightSum - 100.0) <= 0.05
        SplitMode.AMOUNT -> total != null && kotlin.math.abs(weightSum - total) <= 0.05
    }

    val youLabel = if (selfMemberId != null && !involvedIds.contains(selfMemberId)) {
        "without you and:"
    } else {
        "with you and:"
    }
    val otherMembers = orderedMembers.filterNot { it.id == selfMemberId }
    val allOthersSelected = otherMembers.isNotEmpty() &&
        otherMembers.all { involvedIds.contains(it.id) }
    val peopleScope = if (groupName.isBlank()) "everyone" else groupName.take(20)
    val peopleLabel = if (allOthersSelected) {
        "All of $peopleScope"
    } else {
        "some of $peopleScope"
    }

    val payerLabels = orderedMembers
        .filter { selectedPayerIds.contains(it.id) }
        .map { member -> if (member.id == selfMemberId) "you" else member.name }
    val payerButtonLabel = payerLabels.joinToString(", ").ifBlank { "who" }
    val splitButtonLabel = when (splitMode) {
        SplitMode.SHARES -> "equally"
        SplitMode.PERCENTAGE -> "by %"
        SplitMode.AMOUNT -> "by amount"
    }

    val valid = description.isNotBlank() &&
        total != null && total > 0 &&
        kotlin.math.abs(paid - total) <= 0.01 &&
        finalInvolved.isNotEmpty() &&
        finalInvolved.values.all { it > 0 } &&
        splitTotalValid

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
                            youLabel,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .clickable {
                                    hideKeypadAndKeyboard()
                                    showPeople = !showPeople
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                peopleLabel,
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
                                        hideKeypadAndKeyboard()
                                        if (checked) addInvolvedMember(member.id)
                                        else removeInvolvedMember(member.id)
                                    }
                                )
                                Text(memberLabel(member), modifier = Modifier.weight(1f))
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
                                .clickable {
                                    hideKeypadAndKeyboard()
                                    hint = "Category detection coming soon"
                                },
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
                            onValueChange = {
                                description = it
                                showKeypad = false
                            },
                            placeholder = { Text("Taxi") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { focusState ->
                                    if (focusState.isFocused) showKeypad = false
                                },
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
                    Row(
                        modifier = Modifier.clickable {
                            focusManager.clearFocus()
                            showKeypad = true
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = {
                            hideKeypadAndKeyboard()
                            hint = "Currency: USD · more currencies coming soon"
                        }) {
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Paid by ", style = MaterialTheme.typography.titleSmall)
                        InlineToggleButton(
                            label = payerButtonLabel,
                            expanded = showSplit,
                            onClick = {
                                hideKeypadAndKeyboard()
                                showSplit = !showSplit
                            }
                        )
                        Text(" and split ", style = MaterialTheme.typography.titleSmall)
                        InlineToggleButton(
                            label = splitButtonLabel,
                            expanded = showSplitOptions,
                            onClick = {
                                hideKeypadAndKeyboard()
                                showSplitOptions = !showSplitOptions
                            }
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
                                        hideKeypadAndKeyboard()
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
                                            showKeypad = false
                                            if (isValidNumber(input)) {
                                                payerAmounts[member.id] = input
                                                redistributePayers(
                                                    member.id,
                                                    input.toDoubleOrNull() ?: 0.0,
                                                    total ?: 0.0
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .width(92.dp)
                                            .onFocusChanged { focusState ->
                                                if (focusState.isFocused) showKeypad = false
                                            },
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

                    if (showSplitOptions) {
                        Spacer(Modifier.height(12.dp))
                        Text("Split equally", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        val splitModeEntries = listOf(
                            "By shares" to SplitMode.SHARES,
                            "By %" to SplitMode.PERCENTAGE,
                            "By amount" to SplitMode.AMOUNT
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            splitModeEntries.forEach { (label, mode) ->
                                val selected = splitMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            }
                                        )
                                        .clickable {
                                            hideKeypadAndKeyboard()
                                            changeSplitMode(mode)
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        val splitUnit = when (splitMode) {
                            SplitMode.SHARES -> "share"
                            SplitMode.PERCENTAGE -> "%"
                            SplitMode.AMOUNT -> "$"
                        }
                        orderedMembers
                            .filter { involvedIds.contains(it.id) }
                            .forEach { member ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        memberLabel(member),
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (splitMode == SplitMode.SHARES) {
                                        IconButton(
                                            onClick = { adjustShares(member.id, -1) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Remove,
                                                contentDescription = "Reduce share",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = involvedWeights[member.id] ?: "",
                                        onValueChange = { input ->
                                            showKeypad = false
                                            if (splitMode == SplitMode.SHARES) {
                                                val shares = input.toIntOrNull()
                                                if (shares != null && shares >= 1) {
                                                    involvedWeights[member.id] = shares.toString()
                                                }
                                            } else if (isValidNumber(input)) {
                                                involvedWeights[member.id] = input
                                                if (input.toDoubleOrNull() != null) {
                                                    when (splitMode) {
                                                        SplitMode.PERCENTAGE -> {
                                                            if (!touchedPercentIds.contains(member.id)) {
                                                                touchedPercentIds.add(member.id)
                                                            }
                                                            rebalanceInvolvedValues()
                                                        }
                                                        SplitMode.AMOUNT -> {
                                                            if (!touchedAmountIds.contains(member.id)) {
                                                                touchedAmountIds.add(member.id)
                                                            }
                                                            rebalanceInvolvedValues()
                                                        }
                                                        SplitMode.SHARES -> Unit
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .width(if (splitMode == SplitMode.SHARES) 64.dp else 88.dp)
                                            .onFocusChanged { focusState ->
                                                if (focusState.isFocused) showKeypad = false
                                            },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                                    )
                                    if (splitMode == SplitMode.SHARES) {
                                        IconButton(
                                            onClick = { adjustShares(member.id, 1) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Add,
                                                contentDescription = "Add share",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        splitUnit,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        Spacer(Modifier.height(8.dp))
                        val splitTotalText = when (splitMode) {
                            SplitMode.SHARES -> "Total shares: ${formatSplitValue(weightSum)}"
                            SplitMode.PERCENTAGE -> "Total: ${formatSplitValue(weightSum)}%"
                            SplitMode.AMOUNT ->
                                "Total: ${'$'}${formatSplitValue(weightSum)} of ${'$'}${formatSplitValue(total ?: 0.0)}"
                        }
                        Text(
                            splitTotalText,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (splitTotalValid) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                        if (!splitTotalValid) {
                            Text(
                                when (splitMode) {
                                    SplitMode.SHARES -> "Shares must be whole numbers of 1 or more."
                                    SplitMode.PERCENTAGE -> "Percentages must add up to 100%."
                                    SplitMode.AMOUNT -> "Amounts must add up to the total expense."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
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
                        onHint = {
                            hideKeypadAndKeyboard()
                            hint = it
                        }
                    )
                }

                if (showKeypad) {
                    HorizontalDivider()
                    NumberKeypad(onKey = { handleKey(it) })
                }
            }
        }
    }
}

@Composable
private fun InlineToggleButton(
    label: String,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = if (expanded) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (expanded) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            color = contentColor
        )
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

private fun formatSplitValue(value: Double): String =
    if (kotlin.math.abs(value - value.toLong()) < 0.001) {
        value.toLong().toString()
    } else {
        formatAmount(value)
    }

private fun formatAmount(value: Double): String = String.format(Locale.US, "%.2f", value)
