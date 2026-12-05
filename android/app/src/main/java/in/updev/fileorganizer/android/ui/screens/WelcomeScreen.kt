package `in`.updev.fileorganizer.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.updev.fileorganizer.android.model.AppScreen
import `in`.updev.fileorganizer.android.ui.MainUiState

@Composable
fun WelcomeScreen(
    state: MainUiState,
    onPickFolder: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onToggleStartup: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Welcome to File Organizer",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "100% Standalone Offline Cross-Platform Engine on Android (Kotlin + SQLite WAL). No server required.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
                    Button(onClick = { onNavigate(AppScreen.OVERVIEW) }) {
                        Text("Open Dashboard")
                    }
                    OutlinedButton(onClick = { onNavigate(AppScreen.HEALTH) }) {
                        Text("Health & Plans")
                    }
                }
            }
        }

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Active Workspace Folder",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = state.selectedFolderLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Pick any Downloads, Documents, or SD Card folder using Android's native Storage Access Framework.",
                    style = MaterialTheme.typography.bodySmall
                )
                Button(onClick = onPickFolder) {
                    Text("Choose Device Folder")
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ElevatedCard(
                onClick = { onNavigate(AppScreen.ORGANIZER) },
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Auto Organizer", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("Sort files using pattern rules", style = MaterialTheme.typography.bodySmall)
                }
            }
            ElevatedCard(
                onClick = { onNavigate(AppScreen.DUPLICATES) },
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Duplicate Cleaner", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("SHA-256 byte-level deduplication", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = state.showWelcomeOnStartup,
                onCheckedChange = onToggleStartup
            )
            Text("Show Welcome page on startup", style = MaterialTheme.typography.bodySmall)
        }
    }
}
