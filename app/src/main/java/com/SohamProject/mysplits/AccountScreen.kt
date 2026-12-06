package com.SohamProject.mysplits

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Update
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.SohamProject.mysplits.ui.theme.Mint
import com.SohamProject.mysplits.ui.theme.MintSoft
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    viewModel: SplitViewModel,
    activeTab: BottomTab = BottomTab.ACCOUNT,
    onTabSelected: (BottomTab) -> Unit = {}
) {
    val savedName by viewModel.userName.collectAsState()
    var draftName by remember(savedName) { mutableStateOf(savedName) }
    var showNameEdit by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showCurrencyPicker by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val saveName: () -> Unit = {
        val trimmed = draftName.trim()
        if (trimmed.isBlank()) {
            scope.launch { snackbarHostState.showSnackbar("Enter your name") }
        } else {
            viewModel.setUserName(trimmed)
            scope.launch { snackbarHostState.showSnackbar("Name saved") }
        }
    }

    var checkingUpdate by remember { mutableStateOf(false) }
    var manualUpdateResult by remember { mutableStateOf<AppVersion?>(null) }

    fun checkForUpdate() {
        checkingUpdate = true
        scope.launch {
            try {
                val db = com.google.firebase.database.FirebaseDatabase.getInstance()
                    .getReference("app_version")
                db.addListenerForSingleValueEvent(object : com.google.firebase.database.ValueEventListener {
                    override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
                        if (snapshot.exists()) {
                            val data = snapshot.getValue(Map::class.java) ?: return
                            val remoteCode = data["versionCode"]?.toString()?.toIntOrNull() ?: 0
                            val remoteName = data["versionName"]?.toString() ?: ""
                            val apkUrl = data["apkUrl"]?.toString()
                            val force = data["isForceUpdate"]?.toString()?.toBoolean() ?: false
                            val notes = data["notes"]?.toString()

                            if (remoteCode > APP_VERSION_CODE) {
                                val newVersion = AppVersion(
                                    versionCode = remoteCode,
                                    versionName = remoteName,
                                    apkUrl = apkUrl,
                                    isForceUpdate = force,
                                    notes = notes
                                )
                                manualUpdateResult = newVersion
                                scope.launch {
                                    snackbarHostState.showSnackbar("Update available: v$remoteName")
                                }
                            } else {
                                manualUpdateResult = null
                                scope.launch {
                                    snackbarHostState.showSnackbar("App is up to date (v$APP_VERSION_NAME)")
                                }
                            }
                        }
                        checkingUpdate = false
                    }

                    override fun onCancelled(error: com.google.firebase.database.DatabaseError) {
                        checkingUpdate = false
                        manualUpdateResult = null
                        scope.launch {
                            snackbarHostState.showSnackbar("Update check failed: ${error.message ?: error.code ?: error.details ?: "unknown error"}")
                        }
                    }
                })
            } catch (e: Exception) {
                checkingUpdate = false
                manualUpdateResult = null
                scope.launch {
                    snackbarHostState.showSnackbar("Update check failed: ${e.message ?: e.cause?.message ?: "unknown error"}")
                }
            }
        }
    }

    val themeMode by viewModel.themeMode.collectAsState()
    val currency by viewModel.currency.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Account", style = MaterialTheme.typography.titleLarge) },
                actions = {
                    if (showNameEdit) {
                        TextButton(
                            onClick = saveName,
                            enabled = draftName.isNotBlank()
                        ) {
                            Text("Save")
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .clickable(onClick = { showNameEdit = !showNameEdit }),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MintSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            savedName.take(1).uppercase().ifBlank { "Y" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Mint
                        )
                    }
                    Column {
                        Text(
                            savedName.ifBlank { "Your name" },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontStyle = FontStyle.Normal
                            )
                        )
                        Row(
                            modifier = Modifier.padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                "Shown as ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "You",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontStyle = FontStyle.Italic
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                " in Friends",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Edit name",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (showNameEdit) {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    label = { Text("Name") },
                    placeholder = { Text("Enter your name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Button(
                    onClick = saveName,
                    enabled = draftName.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Mint)
                ) {
                    Text("Save name", style = MaterialTheme.typography.labelLarge)
                }

                Spacer(Modifier.height(8.dp))
            }

            SettingsSection {
                SettingsRow(
                    icon = Icons.Default.Settings,
                    label = "Theme",
                    subtitle = themeMode.replaceFirstChar { it.uppercase() },
                    trailing = {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "Expand theme",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = {
                        showThemePicker = !showThemePicker
                    }
                )
                if (showThemePicker) {
                    ThemePickerCard(
                        selected = themeMode,
                        options = viewModel.themeOptions,
                        onSelect = { mode ->
                            viewModel.setThemeMode(mode)
                            showThemePicker = false
                        },
                        onDismiss = { showThemePicker = false }
                    )
                }
                SettingsRow(
                    icon = Icons.Default.AttachMoney,
                    label = "Default currency",
                    subtitle = currency,
                    trailing = {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "Expand currency",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = { showCurrencyPicker = !showCurrencyPicker }
                )
                if (showCurrencyPicker) {
                    CurrencyPickerCard(
                        selected = currency,
                        options = viewModel.currencyOptions,
                        onSelect = { sym ->
                            viewModel.setCurrency(sym)
                            showCurrencyPicker = false
                        },
                        onDismiss = { showCurrencyPicker = false }
                    )
                }
                SettingsRow(
                    icon = Icons.Default.Update,
                    label = "Check for app update",
                    subtitle = "Version $APP_VERSION_NAME ($APP_VERSION_CODE)",
                    trailing = {
                        if (checkingUpdate) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                manualUpdateResult?.let { "Update available" } ?: "Check",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (manualUpdateResult != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    onClick = {
                        showThemePicker = false
                        showCurrencyPicker = false
                        checkForUpdate()
                    }
                )
                SettingsRow(
                    icon = Icons.Default.Info,
                    label = "Credits",
                    subtitle = "Open source libraries",
                    trailing = {
                        Text("Coming soon", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                    onClick = {
                        showThemePicker = false
                        showCurrencyPicker = false
                        scope.launch { snackbarHostState.showSnackbar("Credits coming soon") }
                    }
                )
            }

            ManualUpdateDialog(
                version = manualUpdateResult,
                onDismiss = { manualUpdateResult = null }
            )

            Text(
                "MySplits · v$APP_VERSION_NAME ($APP_VERSION_CODE)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun CurrencyPickerCard(
    selected: String,
    options: List<SplitViewModel.CurrencyOption>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Pinned default at top
            val sorted = options.sortedBy { it.symbol == selected }
            items(
                items = sorted,
                key = { it.symbol }
            ) { option ->
                val isSelected = option.symbol == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = { onSelect(option.symbol) })
                        .padding(vertical = 14.dp, horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = option.symbol,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (isSelected)
                            MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = option.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.weight(1f))
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Done,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun ThemePickerCard(
    selected: String,
    options: List<SplitViewModel.ThemeOption>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            items(
                items = options,
                key = { it.mode }
            ) { option ->
                val isSelected = option.mode == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = { onSelect(option.mode) })
                        .padding(vertical = 14.dp, horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.icon,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isSelected)
                                MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.weight(1f))
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Done,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
fun SettingsSection(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        content()
    }
}

@Composable
fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    subtitle: String,
    trailing: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MintSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Mint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            trailing()
        }
    }
}

@Composable
private fun ManualUpdateDialog(
    version: AppVersion?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    version?.let { v ->
        UpdateDialog(
            version = v,
            onDismiss = onDismiss,
            onUpdate = {
                context.startActivity(
                    android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                        data = android.net.Uri.parse(v.apkUrl)
                        flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                )
            },
            isForce = v.isForceUpdate
        )
    }
}