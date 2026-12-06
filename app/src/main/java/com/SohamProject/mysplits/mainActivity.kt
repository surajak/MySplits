package com.SohamProject.mysplits

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.SohamProject.mysplits.ui.theme.MySplitsTheme
import com.google.firebase.FirebaseApp

const val APP_VERSION_CODE = 12
const val APP_VERSION_NAME = "1.12"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        enableEdgeToEdge()
        setContent {
            val viewModel: SplitViewModel = viewModel()
            MySplitsApp(viewModel = viewModel)
        }
    }
}

@Composable
private fun MySplitsApp(viewModel: SplitViewModel) {
    val userName by viewModel.userName.collectAsState()
    val (selectedGroup, setSelectedGroup) = remember { mutableStateOf<Group?>(null) }
    val (selectedTab, setSelectedTab) = remember { mutableStateOf(BottomTab.GROUPS) }
    val (updateAvailable, setUpdateAvailable) = remember { mutableStateOf<AppVersion?>(null) }
    val themeMode by viewModel.themeMode.collectAsState()

    val handleTabSelected: (BottomTab) -> Unit = { tab ->
        setSelectedGroup(null)
        setSelectedTab(tab)
    }

    if (viewModel.userPhone.value.isBlank()) {
        WelcomeScreen(onConfirm = { name, phone ->
            viewModel.setUserName(name)
            viewModel.setUserPhone(phone)
        })
        return
    }

    UpdateChecker(
        currentVersionCode = APP_VERSION_CODE,
        currentVersionName = APP_VERSION_NAME,
        onUpdateAvailable = { version ->
            setUpdateAvailable(version)
        }
    )

    val context = LocalContext.current

    MySplitsTheme(themeMode = themeMode) {
        Scaffold(
            modifier = Modifier.fillMaxSize()
        ) {
            if (updateAvailable != null) {
                UpdateDialog(
                    version = updateAvailable,
                    onDismiss = { setUpdateAvailable(null) },
                    onUpdate = {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW).apply {
                                data = Uri.parse(updateAvailable?.apkUrl)
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                        )
                    },
                    isForce = updateAvailable.isForceUpdate
                )
            } else {
                when {
                    selectedTab == BottomTab.FRIENDS -> {
                        FriendsScreen(
                            viewModel = viewModel,
                            activeTab = selectedTab,
                            onTabSelected = handleTabSelected
                        )
                    }
                    selectedTab == BottomTab.ACCOUNT -> {
                        AccountScreen(
                            viewModel = viewModel,
                            activeTab = selectedTab,
                            onTabSelected = handleTabSelected
                        )
                    }
                    selectedTab == BottomTab.ACTIVITY -> {
                        ActivityScreen(
                            viewModel = viewModel,
                            activeTab = selectedTab,
                            onTabSelected = handleTabSelected
                        )
                    }
                    selectedGroup != null -> {
                        GroupDetailsScreen(
                            group = selectedGroup!!,
                            viewModel = viewModel,
                            onBack = { setSelectedGroup(null) },
                            activeTab = selectedTab,
                            onTabSelected = handleTabSelected
                        )
                    }
                    else -> {
                        GroupListScreen(
                            viewModel = viewModel,
                            onGroupClick = setSelectedGroup,
                            activeTab = selectedTab,
                            onTabSelected = handleTabSelected
                        )
                    }
                }
            }
        }
    }
}