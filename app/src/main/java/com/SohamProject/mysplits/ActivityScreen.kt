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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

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

    fun isSelfMember(memberId: Int, groupId: Int): Boolean {
        val member = memberMap[memberId] ?: return false
        val personId = viewModel.personIdOf(member)
        return selfPersonIds.any { (gid, pid) -> gid == groupId && pid == personId }
    }

    fun groupName(groupId: Int): String {
        val group = groupMap[groupId]
        return group?.name ?: "Unknown group"
    }

    fun expenseEventText(expense: Expense): AnnotatedString {
        val payersForExpense = allPayers.filter { it.expenseId == expense.id }
        val payerNames = payersForExpense.mapNotNull { payer ->
            if (isSelfMember(payer.memberId, expense.groupId)) "You" else memberName(payer.memberId)
        }.distinct()
        val payerText = when {
            payerNames.isEmpty() -> "Someone"
            payerNames.size == 1 -> payerNames.first()
            else -> payerNames.joinToString(", ")
        }
        return buildAnnotatedString {
            append(payerText)
            append(" spent ${currency}${String.format(Locale.US, "%.2f", expense.totalAmount)} on ${expense.description}")
            val youIndices = mutableListOf<Int>()
            var searchFrom = 0
            while (true) {
                val idx = payerText.indexOf("You", searchFrom)
                if (idx == -1) break
                youIndices.add(idx)
                searchFrom = idx + 3
            }
            youIndices.forEach { start ->
                addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, start + 3)
            }
        }
    }

    if (allExpenses.isEmpty()) {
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
                            "Expenses you add will appear here, latest first.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }
    } else {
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
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text(
                            "Today",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                        )
                    }
                    items(
                        items = allExpenses,
                        key = { it.id }
                    ) { expense ->
                        ElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { setSelectedExpense(expense) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = expenseEventText(expense),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = groupName(expense.groupId),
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

private fun relativeDate(timestamp: Long): String {
    val eventDate = java.util.Date(timestamp)
    val now = java.util.Date()
    val cal = java.util.Calendar.getInstance()
    cal.time = now

    val eventCal = java.util.Calendar.getInstance()
    eventCal.time = eventDate

    val today = cal.get(java.util.Calendar.DAY_OF_YEAR)
    val todayYear = cal.get(java.util.Calendar.YEAR)
    val eventDay = eventCal.get(java.util.Calendar.DAY_OF_YEAR)
    val eventYear = eventCal.get(java.util.Calendar.YEAR)

    return when {
        eventYear == todayYear && eventDay == today -> {
            val hm = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
            "Today ${hm.format(eventDate)}"
        }
        eventYear == todayYear && eventDay == today - 1 -> {
            val hm = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
            "Yesterday ${hm.format(eventDate)}"
        }
        eventYear == todayYear -> {
            val md = java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault())
            md.format(eventDate)
        }
        else -> {
            val ymd = java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault())
            "Last year ${ymd.format(eventDate)}"
        }
    }
}