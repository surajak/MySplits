package com.SohamProject.mysplits

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.SohamProject.mysplits.ui.theme.MySplitsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MySplitsTheme {
                val viewModel: SplitViewModel = viewModel()
                MySplitsApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun MySplitsApp(viewModel: SplitViewModel) {
    val (selectedGroup, setSelectedGroup) = remember { mutableStateOf<Group?>(null) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (selectedGroup == null) {
            GroupListScreen(
                viewModel = viewModel,
                onGroupClick = setSelectedGroup
            )
        } else {
            GroupDetailsScreen(
                group = selectedGroup!!,
                viewModel = viewModel,
                onBack = { setSelectedGroup(null) }
            )
        }
    }
}
