package com.SohamProject.mysplits

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SentimentSatisfied
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class ActivityEntry {
    data class Log(val log: ActivityLog, val isSuperseded: Boolean) : ActivityEntry()
    data class ExpenseEntry(val expense: Expense) : ActivityEntry()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityScreen(
    viewModel: SplitViewModel,
    activeTab: BottomTab = BottomTab.ACTIVITY,
    onTabSelected: (BottomTab) -> Unit = {}
) {
    val allGroups by viewModel.allGroups.collectAsState(initial = emptyList())
    val allMembers by viewModel.allMembers.collectAsState(initial = emptyList())
    val selfPersonIds by viewModel.selfPersonIds.collectAsState()
    val allActivityLogs by viewModel.getActivityLogs().collectAsState(initial = emptyList())
    val allExpenses by viewModel.getAllExpenses().collectAsState(initial = emptyList())
    val allPayers by viewModel.getAllPayers().collectAsState(initial = emptyList())
    val allShares by viewModel.getAllShares().collectAsState(initial = emptyList())

    val currency by viewModel.currency.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val groupMap = allGroups.associateBy { it.id }
    val memberMap = allMembers.associateBy { it.id }

    val (selectedExpense, setSelectedExpense) = remember { mutableStateOf<Expense?>(null) }

    fun memberName(memberId: Int): String {
        val member = memberMap[memberId]
        return member?.name ?: "Unknown"
    }

    fun groupName(groupId: Int): String {
        val group = groupMap[groupId]
        return group?.name ?: "Unknown group"
    }

    // Build merged activity list: logs + remaining expenses without ADDED logs
    val expenseAddedLogIds = allActivityLogs
        .filter { it.type == "EXPENSE_ADDED" }
        .map { it.expenseId }
        .toSet()

    val editedExpenseIds = allActivityLogs
        .filter { it.type == "EXPENSE_EDITED" }
        .map { it.expenseId }
        .toSet()

    val deletedExpenseIds = allActivityLogs
        .filter { it.type == "EXPENSE_DELETED" }
        .map { it.expenseId }
        .toSet()

    val allExpenseIds = allPayers.map { it.expenseId }.toSet()

    // Entries for display: logs + expenses without ADDED log
    val activityEntries = remember(allActivityLogs, allExpenseIds) {
        val entries = mutableListOf<ActivityEntry>()

        // Add all logs
        allActivityLogs.forEach { log ->
            val isSuperseded = when (log.type) {
                "EXPENSE_ADDED" -> editedExpenseIds.contains(log.expenseId!!) || deletedExpenseIds.contains(log.expenseId!!)
                "EXPENSE_EDITED" -> deletedExpenseIds.contains(log.expenseId!!) || allActivityLogs.any { it.type == "EXPENSE_EDITED" && it.expenseId == log.expenseId && it.timestamp > log.timestamp }
                "EXPENSE_DELETED" -> false
                "MEMBER_JOINED" -> false
                else -> false
            }
            entries.add(ActivityEntry.Log(log, isSuperseded))
        }

        // Add legacy expenses (those without ADDED log)
        allExpenseIds.filterNot { expenseAddedLogIds.contains(it) }.forEach { expenseId ->
            val expense = allExpenses.firstOrNull { it.id == expenseId }
            expense?.let {
                entries.add(ActivityEntry.ExpenseEntry(it))
            }
        }
        
        entries
    }

    // Sort by timestamp descending
    val sortedEntries = activityEntries.sortedByDescending { entry ->
        when (entry) {
            is ActivityEntry.Log -> entry.log.timestamp
            is ActivityEntry.ExpenseEntry -> entry.expense.date
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Activity", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            MySplitsBottomBar(
                activeTab = activeTab,
                onTabSelected = { tab ->
                    if (tab.isImplemented) {
                        onTabSelected(tab)
                    } else {
                        scope.launch {
                            snackbarHostState.showSnackbar("${tab.name.lowercase()} coming soon")
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            Text(
                "Recent activity",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))

            if (sortedEntries.isEmpty()) {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SentimentSatisfied,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            "No activity yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Expenses, edits, and member joins will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                // Group entries by date header
                val groupedEntries = sortedEntries.groupBy { entry ->
                    val date = when (entry) {
                        is ActivityEntry.Log -> Date(entry.log.timestamp)
                        is ActivityEntry.ExpenseEntry -> Date(entry.expense.date)
                    }
                    relativeDateHeader(date)
                }
                val sortedDateHeaders = groupedEntries.keys.toList().sortedByDescending { header ->
                    groupedEntries[header]?.firstOrNull()?.let { entry ->
                        when (entry) {
                            is ActivityEntry.Log -> -entry.log.timestamp
                            is ActivityEntry.ExpenseEntry -> -entry.expense.date
                        }
                    } ?: 0L
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sortedDateHeaders.forEach { dateHeader ->
                        val entries = groupedEntries[dateHeader] ?: emptyList()
                        // Date header
                        item {
                            Text(
                                dateHeader,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                            )
                        }
                        // Entries for this date
                        entries.forEach { entry ->
                            item(
                                key = when (entry) {
                                    is ActivityEntry.Log -> "log-${entry.log.id}"
                                    is ActivityEntry.ExpenseEntry -> "exp-${entry.expense.id}"
                                }
                            ) {
                                when (entry) {
                                    is ActivityEntry.Log -> ActivityLogCard(
                                        log = entry.log,
                                        isSuperseded = entry.isSuperseded,
                                        groupName = groupName(entry.log.groupId),
                                        memberName = { memberName(entry.log.actorMemberId ?: -1) },
                                        currency = entry.log.currency ?: currency,
                                        selfPersonIds = selfPersonIds,
                                        allMembers = allMembers,
                                        onClick = { }
                                    )
                                    is ActivityEntry.ExpenseEntry -> ExpenseCard(
                                        expense = entry.expense,
                                        groupName = groupName(entry.expense.groupId),
                                        currency = currency,
                                        onClick = { setSelectedExpense(entry.expense) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedExpense?.let { expense ->
        ExpenseDetailScreen(
            expense = expense,
            payers = allPayers.filter { it.expenseId == expense.id },
            shares = allShares.filter { it.expenseId == expense.id },
            members = allMembers,
            selfPersonId = selfPersonIds[expense.groupId],
            personIdOf = { member -> viewModel.personIdOf(member) },
            currency = currency,
            onDismiss = { setSelectedExpense(null) }
        )
    }
}

private fun relativeDateHeader(date: Date): String {
    val now = Date()
    val cal = java.util.Calendar.getInstance().apply { time = now }
    val eventCal = java.util.Calendar.getInstance().apply { time = date }

    val today = cal.get(java.util.Calendar.DAY_OF_YEAR)
    val todayYear = cal.get(java.util.Calendar.YEAR)
    val eventDay = eventCal.get(java.util.Calendar.DAY_OF_YEAR)
    val eventYear = eventCal.get(java.util.Calendar.YEAR)

    return when {
        eventYear == todayYear && eventDay == today -> "Today"
        eventYear == todayYear && eventDay == today - 1 -> "Yesterday"
        eventYear == todayYear -> SimpleDateFormat("MMM d", Locale.getDefault()).format(date)
        else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(date)
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ActivityLogCard(
    log: ActivityLog,
    isSuperseded: Boolean,
    groupName: String,
    memberName: () -> String,
    currency: String,
    selfPersonIds: Map<Int, String>, // groupId -> personId for current user
    allMembers: List<Member>, // to look up member by id
    onClick: () -> Unit
) {
    // Check if the actor (member who performed action) is owned by current user
    val actorMember = log.actorMemberId?.let { id -> allMembers.firstOrNull { it.id == id } }
    val isActorOwned = actorMember?.let { member ->
        member.personId.isNotBlank() && selfPersonIds[log.groupId] == member.personId
    } ?: false

    val icon: androidx.compose.ui.graphics.vector.ImageVector
    val text: String
    val amount: String
    val amountColor: Color

    when (log.type) {
        "EXPENSE_ADDED" -> {
            val desc = log.newDescription ?: ""
            val amt = log.newAmount ?: 0.0
            icon = Icons.Default.Add
            text = "${memberName()} added \"$desc\"${if (isActorOwned) " (You)" else ""}"
            amount = "${currency}$amt"
            amountColor = MaterialTheme.colorScheme.primary
        }
        "EXPENSE_EDITED" -> {
            val oldDesc = log.oldDescription ?: ""
            val newDesc = log.newDescription ?: ""
            val oldAmt = log.oldAmount ?: 0.0
            val newAmt = log.newAmount ?: 0.0
            icon = Icons.Default.Edit
            text = "${memberName()} edited \"$oldDesc\" → \"$newDesc\"${if (isActorOwned) " (You)" else ""}"
            amount = "${currency}$oldAmt → ${currency}$newAmt"
            amountColor = MaterialTheme.colorScheme.tertiary
        }
        "EXPENSE_DELETED" -> {
            val desc = log.oldDescription ?: ""
            val amt = log.oldAmount ?: 0.0
            icon = Icons.Default.Delete
            text = "${memberName()} deleted \"$desc\"${if (isActorOwned) " (You)" else ""}"
            amount = "${currency}$amt"
            amountColor = MaterialTheme.colorScheme.error
        }
        "MEMBER_JOINED" -> {
            val name = log.memberName ?: ""
            icon = Icons.Default.PersonAdd
            text = "$name joined the group${if (isActorOwned) " (You)" else ""}"
            amount = ""
            amountColor = MaterialTheme.colorScheme.secondary
        }
        else -> {
            icon = Icons.Default.SentimentSatisfied
            text = "Activity"
            amount = ""
            amountColor = MaterialTheme.colorScheme.onSurfaceVariant
        }
    }

    val cardColor = if (isSuperseded) {
        MaterialTheme.colorScheme.surfaceContainerLowest
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }

    val textStyle: androidx.compose.ui.text.TextStyle = if (isSuperseded) {
        androidx.compose.ui.text.TextStyle(
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = MaterialTheme.typography.bodyMedium.fontSize,
            fontWeight = MaterialTheme.typography.bodyMedium.fontWeight,
            fontStyle = MaterialTheme.typography.bodyMedium.fontStyle,
            letterSpacing = MaterialTheme.typography.bodyMedium.letterSpacing,
            textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
        )
    } else {
        androidx.compose.ui.text.TextStyle(
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = MaterialTheme.typography.bodyMedium.fontSize,
            fontWeight = MaterialTheme.typography.bodyMedium.fontWeight,
            fontStyle = MaterialTheme.typography.bodyMedium.fontStyle,
            letterSpacing = MaterialTheme.typography.bodyMedium.letterSpacing
        )
    }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (isSuperseded) 0.6f else 1f },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = cardColor)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = amountColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = text,
                    style = textStyle,
                    modifier = Modifier.weight(1f)
                )
            }
            if (amount.isNotBlank()) {
                Text(
                    text = amount,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = amountColor
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = groupName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "•",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = relativeDate(log.timestamp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isSuperseded) {
                Text(
                    text = "Superseded",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.error),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ExpenseCard(
    expense: Expense,
    groupName: String,
    currency: String,
    onClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Added expense",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = groupName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "•",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = relativeDate(expense.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${currency}${String.format(Locale.US, "%.2f", expense.totalAmount)}",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun relativeDate(timestamp: Long): String {
    val eventDate = Date(timestamp)
    val now = Date()
    val cal = java.util.Calendar.getInstance().apply { time = now }
    val eventCal = java.util.Calendar.getInstance().apply { time = eventDate }

    val today = cal.get(java.util.Calendar.DAY_OF_YEAR)
    val todayYear = cal.get(java.util.Calendar.YEAR)
    val eventDay = eventCal.get(java.util.Calendar.DAY_OF_YEAR)
    val eventYear = eventCal.get(java.util.Calendar.YEAR)

    return when {
        eventYear == todayYear && eventDay == today -> {
            val hm = SimpleDateFormat("h:mm a", Locale.getDefault())
            "Today ${hm.format(eventDate)}"
        }
        eventYear == todayYear && eventDay == today - 1 -> {
            val hm = SimpleDateFormat("h:mm a", Locale.getDefault())
            "Yesterday ${hm.format(eventDate)}"
        }
        eventYear == todayYear -> {
            val md = SimpleDateFormat("MMM d", Locale.getDefault())
            md.format(eventDate)
        }
        else -> {
            val ymd = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
            "Last year ${ymd.format(eventDate)}"
        }
    }
}