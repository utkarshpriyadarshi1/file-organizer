package `in`.updev.fileorganizer.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.viewmodel.compose.viewModel
import `in`.updev.fileorganizer.android.model.AppScreen
import `in`.updev.fileorganizer.android.ui.MainViewModel
import `in`.updev.fileorganizer.android.ui.screens.DuplicatesScreen
import `in`.updev.fileorganizer.android.ui.screens.HealthAndPlansScreen
import `in`.updev.fileorganizer.android.ui.screens.OrganizerScreen
import `in`.updev.fileorganizer.android.ui.screens.OverviewScreen
import `in`.updev.fileorganizer.android.ui.screens.WelcomeScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                FileOrganizerAndroidApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileOrganizerAndroidApp(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        viewModel.onTreeFolderPicked(uri)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "File Organizer",
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    TextButton(onClick = { viewModel.navigateTo(AppScreen.HEALTH) }) {
                        Text(state.activePlan.code, fontWeight = FontWeight.Bold)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                AppScreen.entries.forEach { screen ->
                    NavigationBarItem(
                        selected = state.activeScreen == screen,
                        onClick = { viewModel.navigateTo(screen) },
                        icon = {
                            Text(
                                text = screen.label.take(1),
                                fontWeight = FontWeight.Bold
                            )
                        },
                        label = { Text(screen.label, maxLines = 1) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (state.activeScreen) {
                AppScreen.WELCOME -> WelcomeScreen(
                    state = state,
                    onPickFolder = { folderPickerLauncher.launch(null) },
                    onNavigate = { viewModel.navigateTo(it) },
                    onToggleStartup = { viewModel.setShowWelcomeOnStartup(it) }
                )

                AppScreen.OVERVIEW -> OverviewScreen(
                    state = state,
                    onPickFolder = { folderPickerLauncher.launch(null) },
                    onRefreshScan = { viewModel.scanWorkspace() }
                )

                AppScreen.ORGANIZER -> OrganizerScreen(
                    state = state,
                    onSelectPattern = { viewModel.setLayoutPattern(it) },
                    onToggleDryRun = { viewModel.setDryRun(it) },
                    onExecuteOrganize = { viewModel.runOrganizer() },
                    onPickFolder = { folderPickerLauncher.launch(null) }
                )

                AppScreen.DUPLICATES -> DuplicatesScreen(
                    state = state,
                    onScanDuplicates = { viewModel.scanDuplicates() },
                    onToggleSelect = { viewModel.toggleDuplicateSelection(it) },
                    onAutoSelect = { viewModel.autoSelectDuplicates(it) },
                    onDeleteSelected = { viewModel.deleteSelectedDuplicates() }
                )

                AppScreen.HEALTH -> HealthAndPlansScreen(
                    state = state,
                    onRefreshHealth = { viewModel.refreshHealthMatrix() },
                    onToggleBillingCycle = { viewModel.toggleBillingCycle(it) },
                    onSelectTier = { tier -> viewModel.selectPlanTier(tier, state.billingCycle) }
                )
            }
        }
    }
}
