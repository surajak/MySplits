package com.SohamProject.mysplits

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.SohamProject.mysplits.ui.theme.Mint
import com.SohamProject.mysplits.ui.theme.MintDark
import com.SohamProject.mysplits.ui.theme.MintSoft
import kotlinx.coroutines.launch

private enum class FriendSort { ALPHABETICAL, LATEST }

private data class FriendItem(
    val id: Int,
    val personId: String,
    val label: String,
    val groupName: String,
    val isOffline: Boolean,
    val isSelf: Boolean = false,
    val isOwned: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendsScreen(
    viewModel: SplitViewModel,
    activeTab: BottomTab = BottomTab.FRIENDS,
    onTabSelected: (BottomTab) -> Unit = {}
) {
    val members by viewModel.allMembers.collectAsState()
    val groups by viewModel.allGroups.collectAsState()
    val userName by viewModel.userName.collectAsState()
    val selfPersonIds by viewModel.selfPersonIds.collectAsState()
    var sortMode by remember { mutableStateOf(FriendSort.ALPHABETICAL) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var showGroupPicker by remember { mutableStateOf(false) }
    var pendingGroup by remember { mutableStateOf<Group?>(null) }
    var showAddMember by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FriendItem?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var friendToDelete by remember { mutableStateOf<FriendItem?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val friends = remember(members, groups, sortMode, userName, selfPersonIds) {
        val groupMap = groups.associateBy { it.id }
        val selfPersonIdSet = selfPersonIds.values.toSet()
        val selfGroups = members
            .filter { viewModel.personIdOf(it) in selfPersonIdSet }
            .mapNotNull { groupMap[it.groupId]?.name }
            .distinct()
            .joinToString(", ")
        val selfItem = FriendItem(
            id = Int.MIN_VALUE,
            personId = "",
            label = "You",
            groupName = selfGroups.ifBlank {
                userName.ifBlank { "Add your name in Account" }
            },
            isOffline = false,
            isSelf = true
        )

        fun isSelfMember(member: Member): Boolean =
            selfPersonIds[member.groupId] == viewModel.personIdOf(member)

        val items = members.filterNot { isSelfMember(it) }
            .groupBy { viewModel.personIdOf(it) }
            .map { (personId, rows) ->
                val representative = rows.minBy { it.id }
                val groupNames = rows
                    .mapNotNull { groupMap[it.groupId]?.name }
                    .distinct()
                    .joinToString(", ")
                    .ifBlank { "Unknown group" }
                // Check if this personId is owned by current user
                val isOwned = personId.isNotBlank() && personId in selfPersonIdSet
                FriendItem(
                    id = representative.id,
                    personId = personId,
                    label = representative.name,
                    groupName = groupNames,
                    isOffline = rows.any { groupMap[it.groupId]?.isOnline != true },
                    isOwned = isOwned
                )
            }

        val sortedItems = when (sortMode) {
            FriendSort.ALPHABETICAL ->
                items.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
            FriendSort.LATEST -> items.sortedByDescending { it.id }
        }
        listOf(selfItem) + sortedItems
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Friends", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Everyone across your groups",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (groups.isEmpty()) {
                            scope.launch {
                                snackbarHostState.showSnackbar("Create a group before adding members")
                            }
                        } else {
                            showGroupPicker = true
                        }
                    }) {
                        Icon(
                            Icons.Default.PersonAdd,
                            contentDescription = "Add member"
                        )
                    }
                    Box {
                        TextButton(onClick = { sortMenuExpanded = true }) {
                            Icon(
                                Icons.AutoMirrored.Filled.Sort,
                                contentDescription = "Sort friends",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (sortMode == FriendSort.ALPHABETICAL) "Alphabetical" else "Latest added",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Alphabetical") },
                                onClick = {
                                    sortMode = FriendSort.ALPHABETICAL
                                    sortMenuExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Latest added") },
                                onClick = {
                                    sortMode = FriendSort.LATEST
                                    sortMenuExpanded = false
                                }
                            )
                        }
                    }
                },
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
        if (friends.isEmpty()) {
            EmptyFriendsState(modifier = Modifier.padding(padding).navigationBarsPadding())
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items = friends, key = { it.id }) { friend ->
                    if (friend.isSelf) {
                        FriendCard(
                            friend = friend,
                            onClick = { onTabSelected(BottomTab.ACCOUNT) }
                        )
                    } else {
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                    friendToDelete = friend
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
                            FriendCard(
                                friend = friend,
                                onClick = {
                                    renameTarget = friend
                                    renameInput = friend.label
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showGroupPicker) {
        AlertDialog(
            onDismissRequest = { showGroupPicker = false },
            title = { Text("Add member to group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    groups.forEach { group ->
                        TextButton(
                            onClick = {
                                pendingGroup = group
                                showGroupPicker = false
                                showAddMember = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(viewModel.formatGroupName(group.name), modifier = Modifier.weight(1f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGroupPicker = false }) { Text("Cancel") }
            }
        )
    }

    pendingGroup?.let { group ->
        if (showAddMember) {
            // Find self member ID for this group
            val selfMemberId = members.firstOrNull { it.groupId == group.id && viewModel.personIdOf(it) in selfPersonIds.values }?.id
            AddMemberDialog(
                existingNames = members.filter { it.groupId == group.id }.map { it.name },
                onDismiss = { showAddMember = false },
                onConfirm = { name, weight ->
                    viewModel.addMember(group.id, name, weight, selfMemberId)
                    showAddMember = false
                    scope.launch {
                        snackbarHostState.showSnackbar("Member added to ${viewModel.formatGroupName(group.name)}")
                    }
                }
            )
        }
    }

    renameTarget?.let { friend ->
        RenameFriendDialog(
            currentName = friend.label,
            input = renameInput,
            onInputChange = { renameInput = it },
            onDismiss = { renameTarget = null },
            onConfirm = {
                renameTarget = null
                scope.launch {
                    viewModel.renamePerson(friend.personId, renameInput)
                    snackbarHostState.showSnackbar("Name updated in every group")
                }
            }
        )
    }

    friendToDelete?.let { friend ->
        AlertDialog(
            onDismissRequest = { friendToDelete = null },
            title = { Text("Remove friend?") },
            text = { Text("Remove \"${friend.label}\" from all groups? Their expense history will remain but they won't appear in your friends list.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteFriend(friend.personId)
                        friendToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { friendToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun RenameFriendDialog(
    currentName: String,
    input: String,
    onInputChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename $currentName") },
        text = {
            Column {
                Text(
                    "This name changes in every group where this person appears.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = onInputChange,
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = input.isNotBlank()) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun FriendCard(friend: FriendItem, onClick: () -> Unit) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (friend.isSelf) MintSoft
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (friend.isSelf) Mint
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (friend.isSelf) "Y" else friend.label.take(1).uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = if (friend.isSelf) androidx.compose.ui.graphics.Color.White
                    else MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    friend.label,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontStyle = if (friend.isSelf) FontStyle.Italic else FontStyle.Normal
                    ),
                    color = if (friend.isSelf) MintDark
                    else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    friend.groupName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    if (friend.isSelf) "Tap to edit in Account"
                    else "Tap to rename",
                    style = MaterialTheme.typography.labelSmall,
                    color = MintDark
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                if (friend.isOffline) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "offline",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (friend.isOwned && !friend.isSelf) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "Owned",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyFriendsState(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(44.dp)
                )
            }
            Text("No friends yet", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Add members inside a group. They will appear here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
