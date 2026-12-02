package com.SohamProject.mysplits

import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.SohamProject.mysplits.ui.theme.Coral
import com.SohamProject.mysplits.ui.theme.Maroon
import com.SohamProject.mysplits.ui.theme.Mint
import com.SohamProject.mysplits.ui.theme.MintDark
import com.SohamProject.mysplits.ui.theme.Purple
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private fun formatMoney(value: Double): String = String.format(Locale.US, "%.2f", value)

fun generateQrBitmap(content: String, size: Int = 512): Bitmap? {
    if (content.isBlank()) return null
    return try {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val matrix = MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        for (x in 0 until size) {
            for (y in 0 until size) {
                bitmap.setPixel(
                    x, y,
                    if (matrix[x, y]) android.graphics.Color.BLACK
                    else android.graphics.Color.WHITE
                )
            }
        }
        bitmap
    } catch (e: Exception) {
        null
    }
}

fun shareGroupInvite(context: android.content.Context, groupName: String, joinCode: String) {
    if (joinCode.isBlank()) return
    val shareText = """
        Join my MySplits group "$groupName"!

        Open MySplits, tap Join, and enter this code: $joinCode
    """.trimIndent()

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Join my MySplits group")
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    context.startActivity(Intent.createChooser(intent, "Share invite via…"))
}

@Composable
fun QrCodeDialog(groupName: String, joinCode: String, onDismiss: () -> Unit) {
    val qrBitmap = remember(joinCode) { generateQrBitmap(joinCode) }

    Dialog(onDismissRequest = onDismiss) {
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Join \"$groupName\"", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Scan this code or enter it in the app",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(20.dp))

                if (qrBitmap != null) {
                    androidx.compose.foundation.Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "QR code for $groupName",
                        modifier = Modifier.size(220.dp)
                    )
                } else {
                    Box(
                        Modifier
                            .size(220.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Could not generate QR code")
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    joinCode,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(16.dp))
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text("Close")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailsScreen(
    group: Group,
    viewModel: SplitViewModel,
    onBack: () -> Unit,
    activeTab: BottomTab = BottomTab.GROUPS,
    onTabSelected: (BottomTab) -> Unit = {}
) {
    val liveGroup by viewModel.getGroup(group.id).collectAsState(initial = group)
    val syncMessage by viewModel.syncMessage.collectAsState()

    val currentGroup = liveGroup
    if (currentGroup == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val members by viewModel.getMembers(group.id).collectAsState(initial = emptyList())
    val allMembers by viewModel.allMembers.collectAsState()
    val allGroups by viewModel.allGroups.collectAsState()
    val expenses by viewModel.getExpenses(group.id).collectAsState(initial = emptyList())
    val allPayers by viewModel.getPayers(group.id).collectAsState(initial = emptyList())
    val allShares by viewModel.getGroupShares(group.id).collectAsState(initial = emptyList())
    val selfPersonIds by viewModel.selfPersonIds.collectAsState()
    val currency by viewModel.currency.collectAsState()
    val accountName by viewModel.userName.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var showAddMemberDialog by remember { mutableStateOf(false) }
    var showMemberPickerDialog by remember { mutableStateOf(false) }
    var showChooseSelfDialog by remember { mutableStateOf(false) }
    var showSettlementDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var expenseToDelete by remember { mutableStateOf<Expense?>(null) }
    var expenseToView by remember { mutableStateOf<Expense?>(null) }
    var memberToDelete by remember { mutableStateOf<Member?>(null) }

    val listState = rememberLazyListState()
    var fabVisible by remember { mutableStateOf(true) }
    var lastFirstVisibleItemIndex by remember { mutableIntStateOf(0) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    BackHandler(onBack = onBack)

    LaunchedEffect(currentGroup.id, currentGroup.isOnline, currentGroup.remoteId) {
        if (currentGroup.isOnline) viewModel.startListeningToGroup(currentGroup)
    }

    DisposableEffect(currentGroup.remoteId) {
        onDispose { viewModel.stopListeningToGroup(currentGroup.remoteId ?: "") }
    }

    LaunchedEffect(syncMessage) {
        syncMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSyncMessage()
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .collect { index ->
                if (index > lastFirstVisibleItemIndex) {
                    fabVisible = false
                } else if (index < lastFirstVisibleItemIndex) {
                    fabVisible = true
                }
                lastFirstVisibleItemIndex = index
            }
    }

    val joinCode = currentGroup.joinCode.orEmpty()

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .background(Maroon)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 8.dp, top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Row {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Search coming soon")
                                }
                            }
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "Search", tint = Color.White)
                        }
                        IconButton(
                            onClick = {
                                PdfExporter.generateAndShare(
                                    context = context,
                                    group = currentGroup,
                                    members = members,
                                    expenses = expenses,
                                    payers = allPayers,
                                    shares = allShares,
                                    settlements = emptyList()
                                )
                            }
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Export PDF",
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Group settings coming soon")
                                }
                            }
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
                        }
                    }
                }
                Text(
                    viewModel.formatGroupName(currentGroup.name),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    modifier = Modifier.padding(start = 20.dp, top = 62.dp)
                )
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .offset(x = 20.dp, y = 96.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .border(3.dp, Color.White, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        currentGroup.name.take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MintDark
                    )
                }
            }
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
        floatingActionButton = {
            AnimatedVisibility(
                visible = fabVisible && selectedTab == 0,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                ExtendedFloatingActionButton(
                    onClick = { showAddExpenseDialog = true },
                    modifier = Modifier.padding(end = 16.dp, bottom = 16.dp),
                    shape = CircleShape,
                    containerColor = Color(0xFF1CC29F),
                    contentColor = Color.White,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 6.dp,
                        pressedElevation = 8.dp
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Receipt,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Add expense",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.15.sp
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 28.dp, bottom = 12.dp)
        ) {
            GroupSectionTabs(selectedTab = selectedTab, onSelect = { selectedTab = it })
            Spacer(Modifier.height(12.dp))

            if (selectedTab == 0) {
                ActionPillRow(
                    onSettle = { showSettlementDialog = true },
                    onPlaceholder = { label ->
                        scope.launch {
                            snackbarHostState.showSnackbar("$label coming soon")
                        }
                    }
                )
                Spacer(Modifier.height(16.dp))
                Text("Expenses", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(12.dp))

                if (expenses.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "No expenses yet. Add the first one to start splitting.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(items = expenses, key = { it.id }) { expense ->
                            val payersForExpense = allPayers.filter { it.expenseId == expense.id }
                            val payerNames = payersForExpense.mapNotNull { payer ->
                                members.find { it.id == payer.memberId }?.let { member ->
                                    if (viewModel.personIdOf(member) == selfPersonIds[currentGroup.id]) {
                                        "You"
                                    } else {
                                        member.name
                                    }
                                }
                            }

                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value == SwipeToDismissBoxValue.EndToStart) {
                                        expenseToDelete = expense
                                    }
                                    false
                                }
                            )

                            SwipeToDismissBox(
                                state = dismissState,
                                enableDismissFromStartToEnd = false,
                                backgroundContent = {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .clip(CardDefaults.shape)
                                            .background(MaterialTheme.colorScheme.errorContainer),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(end = 20.dp)
                                        )
                                    }
                                }
                            ) {
                                ExpenseCard(
                                    description = expense.description,
                                    payerNames = payerNames,
                                    amount = formatMoney(expense.totalAmount),
                                    date = expense.date,
                                    currency = currency,
                                    onClick = { expenseToView = expense }
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SyncCard(
                        isOnline = currentGroup.isOnline,
                        onToggle = { viewModel.toggleOnline(currentGroup) }
                    )

                    if (currentGroup.isOnline && joinCode.isNotBlank()) {
                        InviteCard(
                            joinCode = joinCode,
                            onQr = { showQrDialog = true },
                            onShare = {
                                shareGroupInvite(context, currentGroup.name, joinCode)
                            }
                        )
                    }

                    SpendingTrendsCard(
                        onMoreCharts = {
                            scope.launch {
                                snackbarHostState.showSnackbar("Detailed charts coming soon")
                            }
                        }
                    )

                    SummaryCard(
                        totalSpent = formatMoney(expenses.sumOf { it.totalAmount }),
                        members = members,
                        allShares = allShares,
                        allPayers = allPayers,
                        onSettle = { showSettlementDialog = true }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Members",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        if (currentGroup.isOnline && selfPersonIds[currentGroup.id] == null) {
                            TextButton(onClick = { showChooseSelfDialog = true }) {
                                Text("Choose yourself")
                            }
                        }
                        Button(onClick = { showMemberPickerDialog = true }) {
                            Text("Add member")
                        }
                    }
                    members.forEach { member ->
                        val isYou = selfPersonIds[currentGroup.id] ==
                            viewModel.personIdOf(member)
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                    memberToDelete = member
                                }
                                false
                            }
                        )
                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromStartToEnd = false,
                            backgroundContent = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CardDefaults.shape)
                                        .background(MaterialTheme.colorScheme.errorContainer),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(end = 20.dp)
                                    )
                                }
                            }
                        ) {
                            AssistChip(
                                onClick = {
                                    if (currentGroup.isOnline) {
                                        scope.launch {
                                            viewModel.rememberSelfMember(currentGroup.id, member.id)
                                            snackbarHostState.showSnackbar("You are ${member.name}")
                                        }
                                    }
                                },
                                label = {
                                    Text(
                                        "${member.name} · x${formatMoney(member.defaultWeight)}" +
                                            if (isYou) " · YOU" else ""
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
        }

        if (showAddExpenseDialog) {
            val selfMemberId = members.firstOrNull {
                viewModel.personIdOf(it) == selfPersonIds[currentGroup.id]
            }?.id
            AddExpenseDialog(
                viewModel = viewModel,
                members = members,
                selfMemberId = selfMemberId,
                groupName = currentGroup.name,
                onDismiss = { showAddExpenseDialog = false },
                onConfirm = { description, amount, payers, involved, date ->
                    viewModel.addExpense(
                        groupId = group.id,
                        description = description,
                        totalAmount = amount,
                        payerMap = payers,
                        involvedMap = involved,
                        date = date,
                        actorMemberId = selfMemberId,
                        currency = currency
                    )
                    showAddExpenseDialog = false
                }
            )
        }

        if (showMemberPickerDialog) {
            val existingPersonIds = (
                members.map { viewModel.personIdOf(it) } + selfPersonIds.values
                ).toSet()
            PickMemberDialog(
                candidates = allMembers
                    .filterNot { it.groupId == currentGroup.id }
                    .filterNot { viewModel.personIdOf(it) in existingPersonIds }
                    .distinctBy { viewModel.personIdOf(it) },
                groupNames = allGroups.associateBy { it.id }.mapValues { it.value.name },
                onPick = { member ->
                    showMemberPickerDialog = false
                    scope.launch {
                        val selfMemberId = members.firstOrNull {
                            viewModel.personIdOf(it) == selfPersonIds[currentGroup.id]
                        }?.id
                        viewModel.addExistingMember(currentGroup.id, member, selfMemberId)
                        snackbarHostState.showSnackbar("Added ${member.name} to ${currentGroup.name}")
                    }
                },
                onAddNew = {
                    showMemberPickerDialog = false
                    showAddMemberDialog = true
                },
                onDismiss = { showMemberPickerDialog = false }
            )
        }

        if (showAddMemberDialog) {
            AddMemberDialog(
                existingNames = members.map { it.name },
                onDismiss = { showAddMemberDialog = false },
                onConfirm = { name, weight ->
                    viewModel.addMember(group.id, name, weight)
                    showAddMemberDialog = false
                }
            )
        }

        if (showChooseSelfDialog) {
            ChooseSelfDialog(
                group = currentGroup,
                members = members,
                accountName = accountName,
                onChooseExisting = { member ->
                    showChooseSelfDialog = false
                    scope.launch {
                        viewModel.rememberSelfMember(currentGroup.id, member.id)
                        snackbarHostState.showSnackbar("You are ${member.name} in ${currentGroup.name}")
                    }
                },
                onAddNew = {
                    scope.launch {
                        val memberId = viewModel.addSelfAsNewMember(currentGroup.id)
                        viewModel.rememberSelfMember(currentGroup.id, memberId)
                        showChooseSelfDialog = false
                        snackbarHostState.showSnackbar("Added you to ${currentGroup.name}")
                    }
                },
                onDismiss = { showChooseSelfDialog = false }
            )
        }

        expenseToDelete?.let { expense ->
            AlertDialog(
                onDismissRequest = { expenseToDelete = null },
                title = { Text("Delete expense?") },
                text = { Text("Remove \"${expense.description}\" from this group?") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.deleteExpense(expense)
                            expenseToDelete = null
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) { Text("Delete") }
                },
                dismissButton = {
                    TextButton(onClick = { expenseToDelete = null }) { Text("Cancel") }
                }
            )
        }

        memberToDelete?.let { member ->
            AlertDialog(
                onDismissRequest = { memberToDelete = null },
                title = { Text("Remove member?") },
                text = { Text("Remove \"${member.name}\" from this group? Their expense history will remain but they won't be in future splits.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.deleteMember(member)
                            memberToDelete = null
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) { Text("Remove") }
                },
                dismissButton = {
                    TextButton(onClick = { memberToDelete = null }) { Text("Cancel") }
                }
            )
        }

        if (showSettlementDialog) {
            val settlementPlan by viewModel.getSettlementPlan(group.id)
                .collectAsState(initial = emptyList())
            AlertDialog(
                onDismissRequest = { showSettlementDialog = false },
                title = { Text("Settlement plan") },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (settlementPlan.isEmpty()) {
                            Text("Everyone is even. No payments needed.")
                        } else {
                            settlementPlan.forEach { settlement ->
                                Text(
                                    "${settlement.fromName} pays ${settlement.toName}: $${formatMoney(settlement.amount)}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSettlementDialog = false }) { Text("Done") }
                }
            )
        }

        if (showQrDialog) {
            QrCodeDialog(
                groupName = currentGroup.name,
                joinCode = joinCode,
                onDismiss = { showQrDialog = false }
            )
        }

        expenseToView?.let { expense ->
            val payersForExpense = allPayers.filter { it.expenseId == expense.id }
            val sharesForExpense = allShares.filter { it.expenseId == expense.id }

            val initialPayers = payersForExpense.associate { it.memberId to it.amountPaid }
            val involvedWeights = sharesForExpense.associate { it.memberId to it.weight }

            val selfMemberId = members.firstOrNull {
                viewModel.personIdOf(it) == selfPersonIds[currentGroup.id]
            }?.id

            var showEditDialog by remember { mutableStateOf(false) }

            if (showEditDialog) {
                AddExpenseDialog(
                    viewModel = viewModel,
                    members = members,
                    selfMemberId = selfMemberId,
                    groupName = currentGroup.name,
                    initialDescription = expense.description,
                    initialAmount = expense.totalAmount,
                    initialPayers = initialPayers,
                    initialWeights = involvedWeights,
                    onDismiss = { showEditDialog = false },
                    onConfirm = { description, amount, payers, involved, date ->
                        viewModel.editExpense(
                            groupId = group.id,
                            expense = expense,
                            newDescription = description,
                            newAmount = amount,
                            payerMap = payers,
                            involvedMap = involved,
                            actorMemberId = selfMemberId,
                            currency = currency
                        )
                        showEditDialog = false
                        expenseToView = null
                    }
                )
            }

            var confirmDelete by remember { mutableStateOf(false) }
            ExpenseDetailScreen(
                expense = expense,
                payers = payersForExpense,
                shares = sharesForExpense,
                members = members,
                selfPersonId = selfPersonIds[currentGroup.id],
                personIdOf = { member -> viewModel.personIdOf(member) },
                currency = currency,
                onDismiss = { expenseToView = null },
                onDelete = {
                    confirmDelete = true
                },
                onEdit = {
                    showEditDialog = true
                }
            )
            if (confirmDelete) {
                AlertDialog(
                    onDismissRequest = { confirmDelete = false },
                    title = { Text("Delete expense?") },
                    text = { Text("Remove \"${expense.description}\" from this group? This cannot be undone.") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                viewModel.deleteExpense(expense, selfMemberId, currency)
                                expenseToView = null
                                confirmDelete = false
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) { Text("Delete") }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
                    }
                )
            }
        }
    }
}

@Composable
private fun GroupSectionTabs(selectedTab: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("Expenses" to 0, "Group info" to 1).forEach { (label, index) ->
            val selected = selectedTab == index
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .clickable { onSelect(index) }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ActionPillRow(onSettle: () -> Unit, onPlaceholder: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(Coral)
                .clickable(onClick = onSettle)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text("Settle up", style = MaterialTheme.typography.labelLarge, color = Color.White)
        }
        listOf("Balances", "Totals", "Charts").forEach { label ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onPlaceholder(label) }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ExpenseCard(
    description: String,
    payerNames: List<String>,
    amount: String,
    date: Long,
    currency: String,
    onClick: () -> Unit
) {
    val detectedCategory = SpendingCategory.detectCategory(description)
    val month = SimpleDateFormat("MMM", Locale.US).format(Date(date))
    val day = SimpleDateFormat("dd", Locale.US).format(Date(date))

    ElevatedCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.width(38.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    month.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    day,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.width(8.dp))
            CategoryBadge(
                category = detectedCategory,
                modifier = Modifier.size(40.dp),
                size = 40.dp,
                cornerRadius = 8.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(description, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (payerNames.isEmpty()) "No payer recorded" else "Paid by ${payerNames.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Split details coming soon",
                    style = MaterialTheme.typography.labelSmall,
                    color = MintDark
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "Shared",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "${currency}${amount}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MintDark
                )
            }
        }
    }
}

@Composable
private fun SpendingTrendsCard(onMoreCharts: () -> Unit) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Spending trends", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            listOf("Jan" to 0.75f, "Feb" to 0.5f, "Mar" to 0.9f).forEach { (month, width) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        month,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.width(32.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(width)
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Mint)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            Button(
                onClick = onMoreCharts,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Purple)
            ) {
                Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("View more charts")
            }
        }
    }
}

@Composable
private fun SyncCard(isOnline: Boolean, onToggle: (Boolean) -> Unit) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Sync with other devices", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (isOnline) "Shared with your group members" else "Data stays on this device",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = isOnline, onCheckedChange = onToggle)
            }
        }
    }
}

@Composable
private fun InviteCard(joinCode: String, onQr: () -> Unit, onShare: () -> Unit) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Invite code", style = MaterialTheme.typography.titleMedium)
            Text(
                joinCode,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                "Share this code only with people you trust.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onQr, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.QrCode, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("QR code")
                }
                Button(onClick = onShare, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(
    totalSpent: String,
    members: List<Member>,
    allShares: List<ExpenseShare>,
    allPayers: List<ExpensePayer>,
    onSettle: () -> Unit
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Summary", style = MaterialTheme.typography.titleMedium)
            Text(
                "Total spent: $$totalSpent",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = onSettle, modifier = Modifier.fillMaxWidth()) {
                Text("Settle up")
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            members.forEach { member ->
                val owed = allShares.filter { it.memberId == member.id }.sumOf { it.amountOwed }
                val paid = allPayers.filter { it.memberId == member.id }.sumOf { it.amountPaid }
                val balance = paid - owed
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(member.name, modifier = Modifier.weight(2f))
                    Text(
                        "${if (balance >= 0) "+" else "-"}$${formatMoney(kotlin.math.abs(balance))}",
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.End,
                        color = if (balance >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
