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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Note
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Date
import java.util.Locale

private enum class SplitMode { SHARES, PERCENTAGE, AMOUNT }

private val FieldShape = RoundedCornerShape(12.dp)

@Composable
fun AddExpenseDialog(
    viewModel: SplitViewModel,
    members: List<Member>,
    selfMemberId: Int? = null,
    groupName: String = "",
    initialDescription: String = "",
    initialAmount: Double? = null,
    initialPayers: Map<Int, Double> = emptyMap(),
    initialWeights: Map<Int, Double> = emptyMap(),
    onDismiss: () -> Unit,
    onConfirm: (String, Double, Map<Int, Double>, Map<Int, Double>, Long) -> Unit
) {
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }
    var totalAmountString by remember(initialAmount) {
        mutableStateOf(initialAmount?.let { formatAmount(it) } ?: "")
    }
    var showPeople by remember { mutableStateOf(false) }
    var showSplit by remember { mutableStateOf(false) }
    var showSplitOptions by remember { mutableStateOf(false) }
    var splitMode by remember { mutableStateOf(SplitMode.SHARES) }
    var hint by remember { mutableStateOf("") }
    var showCurrencyPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf(System.currentTimeMillis()) }
    val currency by viewModel.currency.collectAsState()
    val touchedPercentIds = remember { mutableStateListOf<Int>() }
    val touchedAmountIds = remember { mutableStateListOf<Int>() }
    val touchedPayerIds = remember { mutableStateListOf<Int>() }

    fun closeSplitDropdowns() {
        showSplit = false
        showSplitOptions = false
    }

    val orderedMembers = remember(members, selfMemberId) {
        val self = members.firstOrNull { it.id == selfMemberId }
        if (self != null) listOf(self) + members.filterNot { it.id == self.id } else members
    }
    val defaultPayerId = selfMemberId ?: orderedMembers.firstOrNull()?.id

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
        val target = totalAmountString.toDoubleOrNull() ?: 0.0
        if (selectedPayerIds.isEmpty()) return
        val share = target / selectedPayerIds.size
        selectedPayerIds.forEach { id -> payerAmounts[id] = formatAmount(share) }
    }

    fun redistributePayers(lockedId: Int, newValue: Double, targetTotal: Double) {
        val targets = selectedPayerIds.filter { it != lockedId }
        if (targets.isEmpty()) return
        val split = (targetTotal - newValue) / targets.size
        targets.forEach { id -> payerAmounts[id] = formatAmount(split) }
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
    val peopleScope = if (groupName.isBlank()) {
        "everyone"
    } else {
        viewModel.formatGroupName(groupName).take(20)
    }
    val peopleLabel = if (allOthersSelected) {
        "All of $peopleScope"
    } else {
        "some of $peopleScope"
    }

    val payerLabels = orderedMembers
        .filter { selectedPayerIds.contains(it.id) }
        .map { member -> if (member.id == selfMemberId) "You" else member.name }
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

    LaunchedEffect(totalAmountString, selectedPayerIds.size) {
        if (totalAmountString.isNotEmpty() && selectedPayerIds.size == 1 && touchedPayerIds.isEmpty()) {
            val target = totalAmountString.toDoubleOrNull() ?: 0.0
            val id = selectedPayerIds.first()
            payerAmounts[id] = formatAmount(target)
        } else if (totalAmountString.isNotEmpty() && selectedPayerIds.size > 1 && touchedPayerIds.isEmpty()) {
            splitPayersEvenly()
        }
    }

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
                        .padding(horizontal = 16.dp, vertical = 8.dp),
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
                        onClick = { onConfirm(description.trim(), total!!, finalPayers, finalInvolved, selectedDate) },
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
                        .padding(horizontal = 16.dp, vertical = 16.dp)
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
                                    closeSplitDropdowns()
                                    showPeople = !showPeople
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isInvolved,
                                    onCheckedChange = { checked ->
                                        closeSplitDropdowns()
                                        if (checked) addInvolvedMember(member.id)
                                        else removeInvolvedMember(member.id)
                                    }
                                )
                                Text(
                                    text = if (member.id == selfMemberId) "You" else member.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontStyle = if (member.id == selfMemberId) FontStyle.Italic else FontStyle.Normal
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    val detectedCategory = SpendingCategory.detectCategory(description)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clickable { closeSplitDropdowns() },
                            contentAlignment = Alignment.Center
                        ) {
                            CategoryBadge(
                                category = detectedCategory,
                                modifier = Modifier.size(40.dp),
                                size = 40.dp,
                                cornerRadius = 8.dp
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        OutlinedTextField(
                            value = description,
                            onValueChange = {
                                closeSplitDropdowns()
                                description = it
                            },
                            placeholder = { Text("Enter expense title") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { focusState ->
                                    if (focusState.isFocused) closeSplitDropdowns()
                                },
                            singleLine = true,
                            shape = FieldShape
                        )
                    }
                    Text(
                        "${detectedCategory.displayName} · auto-detected category",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 52.dp, top = 8.dp)
                    )

                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            closeSplitDropdowns()
                            showCurrencyPicker = true
                        }) {
                            Text(
                                currency,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        OutlinedTextField(
                            value = totalAmountString,
                            onValueChange = {
                                closeSplitDropdowns()
                                totalAmountString = it
                            },
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { focusState ->
                                    if (focusState.isFocused) closeSplitDropdowns()
                                },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = FieldShape
                        )
                    }
                    HorizontalDivider()

                    Spacer(Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Paid by", style = MaterialTheme.typography.titleSmall)
                        InlineToggleButton(
                            label = payerButtonLabel,
                            expanded = showSplit,
                            onClick = {
                                closeSplitDropdowns()
                                showSplit = !showSplit
                            }
                        )
                        Text("and split", style = MaterialTheme.typography.titleSmall)
                        InlineToggleButton(
                            label = splitButtonLabel,
                            expanded = showSplitOptions,
                            onClick = {
                                closeSplitDropdowns()
                                showSplitOptions = !showSplitOptions
                            }
                        )
                    }
                    Text(
                        "(${formatAmount(perPerson)}/person)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp)
                    )

                    if (showSplit) {
                        Spacer(Modifier.height(12.dp))
                        Text("Who paid?", style = MaterialTheme.typography.titleSmall)
                        orderedMembers.forEach { member ->
                            val isSelected = selectedPayerIds.contains(member.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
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
                                Text(
                                    text = if (member.id == selfMemberId) "You" else member.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontStyle = if (member.id == selfMemberId) FontStyle.Italic else FontStyle.Normal
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    OutlinedTextField(
                                        value = payerAmounts[member.id] ?: "",
                                        onValueChange = { input ->
                                            touchedPayerIds.add(member.id)
                                            if (isValidNumber(input)) {
                                                payerAmounts[member.id] = input
                                                redistributePayers(
                                                    member.id,
                                                    input.toDoubleOrNull() ?: 0.0,
                                                    total ?: 0.0
                                                )
                                            }
                                        },
                                        modifier = Modifier.width(88.dp),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = FieldShape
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            splitModeEntries.forEach { (label, mode) ->
                                val selected = splitMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(FieldShape)
                                        .background(
                                            if (selected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            }
                                        )
                                        .clickable { changeSplitMode(mode) }
                                        .padding(horizontal = 8.dp, vertical = 12.dp),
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
                        Spacer(Modifier.height(12.dp))
                        val splitUnit = when (splitMode) {
                            SplitMode.SHARES -> "share"
                            SplitMode.PERCENTAGE -> "%"
                            SplitMode.AMOUNT -> currency
                        }
                        orderedMembers
                            .filter { involvedIds.contains(it.id) }
                            .forEach { member ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (member.id == selfMemberId) "You" else member.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontStyle = if (member.id == selfMemberId) FontStyle.Italic else FontStyle.Normal
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (splitMode == SplitMode.SHARES) {
                                        IconButton(
                                            onClick = { adjustShares(member.id, -1) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Remove,
                                                contentDescription = "Reduce share"
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = involvedWeights[member.id] ?: "",
                                        onValueChange = { input ->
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
                                        modifier = Modifier.width(88.dp),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = FieldShape
                                    )
                                    if (splitMode == SplitMode.SHARES) {
                                        IconButton(
                                            onClick = { adjustShares(member.id, 1) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Add,
                                                contentDescription = "Add share"
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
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
                                "Total: $currency${formatSplitValue(weightSum)} of $currency${formatSplitValue(total ?: 0.0)}"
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

                    Spacer(Modifier.height(24.dp))
                    MetadataToolbar(
                        groupLabel = if (groupName.isBlank()) {
                            "Group"
                        } else {
                            viewModel.formatGroupName(groupName).take(12)
                        },
                        closeDropdowns = ::closeSplitDropdowns,
                        onHint = { hint = it },
                        onTodaySelected = { showDatePicker = true }
                    )
                }

                if (showCurrencyPicker) {
                    AlertDialog(
                        onDismissRequest = { showCurrencyPicker = false },
                        title = { Text("Select currency") },
                        text = {
                            Column(
                                modifier = Modifier.fillMaxWidth().height(300.dp)
                            ) {
                                viewModel.currencyOptions.forEach { option ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.setCurrency(option.symbol)
                                                showCurrencyPicker = false
                                            }
                                            .padding(vertical = 12.dp, horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = option.symbol,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = option.name,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            Text(
                                                text = option.country,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    HorizontalDivider()
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showCurrencyPicker = false }) { Text("Done") }
                        }
                    )
                }

                if (showDatePicker) {
                    CalendarDateTimePicker(
                        onDateTimeSelected = { dateTime ->
                            selectedDate = dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            showDatePicker = false
                            hint = "Date set to ${SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.getDefault()).format(Date(selectedDate))}"
                        },
                        onDismiss = { showDatePicker = false }
                    )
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
            .clip(FieldShape)
            .background(backgroundColor)
            .border(1.dp, MaterialTheme.colorScheme.outline, FieldShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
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
private fun MetadataToolbar(
    groupLabel: String,
    closeDropdowns: () -> Unit,
    onHint: (String) -> Unit,
    onTodaySelected: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        MetaAction(Icons.Default.CalendarToday, "Today") {
            closeDropdowns()
            onTodaySelected()
        }
        MetaAction(Icons.Default.Groups, groupLabel) {
            closeDropdowns()
            onHint("Group switcher coming soon")
        }
        MetaAction(Icons.Default.PhotoCamera, "Receipt") {
            closeDropdowns()
            onHint("Receipt upload coming soon")
        }
        MetaAction(Icons.AutoMirrored.Filled.Note, "Notes") {
            closeDropdowns()
            onHint("Notes coming soon")
        }
    }
}

@Composable
private fun MetaAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(FieldShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarDateTimePicker(
    onDateTimeSelected: (LocalDateTime) -> Unit,
    onDismiss: () -> Unit
) {
    var showTimePicker by remember { mutableStateOf(false) }
    var pickedDate by remember { mutableStateOf<LocalDate?>(null) }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = System.currentTimeMillis()
    )

    if (!showTimePicker) {
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(
                    enabled = datePickerState.selectedDateMillis != null,
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            pickedDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            showTimePicker = true
                        }
                    }
                ) {
                    Text("Next")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    } else {
        val now = LocalTime.now()
        val timePickerState = rememberTimePickerState(
            initialHour = now.hour,
            initialMinute = now.minute,
            is24Hour = false
        )

        AlertDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(
                    onClick = {
                        val date = pickedDate ?: LocalDate.now()
                        val time = LocalTime.of(timePickerState.hour, timePickerState.minute)
                        onDateTimeSelected(LocalDateTime.of(date, time))
                        onDismiss()
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Back") }
            },
            text = {
                TimePicker(state = timePickerState)
            }
        )
    }
}

private fun formatSplitValue(value: Double): String =
    if (kotlin.math.abs(value - value.toLong()) < 0.001) {
        value.toLong().toString()
    } else {
        formatAmount(value)
    }

private fun formatAmount(value: Double): String = String.format(Locale.US, "%.2f", value)
