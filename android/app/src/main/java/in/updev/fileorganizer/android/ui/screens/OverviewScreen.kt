package `in`.updev.fileorganizer.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.updev.fileorganizer.android.engine.FileOrganizerEngine
import `in`.updev.fileorganizer.android.ui.MainUiState

@Composable
fun OverviewScreen(
    state: MainUiState,
    onPickFolder: () -> Unit,
    onRefreshScan: () -> Unit
) {
    val totalBytes = state.scannedFiles.sumOf { it.sizeBytes }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Offline Dashboard Overview", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(state.statusMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            ElevatedCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Indexed Files", style = MaterialTheme.typography.labelMedium)
                    Text("${state.scannedFiles.size}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
            }
            ElevatedCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Total Size", style = MaterialTheme.typography.labelMedium)
                    Text(FileOrganizerEngine.formatBytes(totalBytes), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onRefreshScan, enabled = !state.isBusy) {
                Text("Rescan Folder")
            }
            OutlinedButton(onClick = onPickFolder, enabled = !state.isBusy) {
                Text("Change Folder")
            }
        }

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Storage Category Breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (state.diskBreakdown.isEmpty()) {
                    Text("No files indexed in '${state.selectedFolderLabel}'. Pick a device folder to analyze.", style = MaterialTheme.typography.bodySmall)
                } else {
                    state.diskBreakdown.forEach { stat ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${stat.category} (${stat.fileCount})", fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodySmall)
                                Text(FileOrganizerEngine.formatBytes(stat.totalBytes), style = MaterialTheme.typography.bodySmall)
                            }
                            LinearProgressIndicator(
                                progress = { (stat.percentage / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Recent Offline Runs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (state.recentTasks.isEmpty()) {
                    Text("No completed local runs recorded yet.", style = MaterialTheme.typography.bodySmall)
                } else {
                    state.recentTasks.take(5).forEach { task ->
                        Text(
                            text = "[${task.taskType}] ${task.summary}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
