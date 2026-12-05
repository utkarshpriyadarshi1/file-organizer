package `in`.updev.fileorganizer.android.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.updev.fileorganizer.android.engine.FileOrganizerEngine
import `in`.updev.fileorganizer.android.ui.MainUiState

@Composable
fun OrganizerScreen(
    state: MainUiState,
    onSelectPattern: (String) -> Unit,
    onToggleDryRun: (Boolean) -> Unit,
    onExecuteOrganize: () -> Unit,
    onPickFolder: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Automatic File Organizer", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Target: ${state.selectedFolderLabel}", style = MaterialTheme.typography.bodySmall)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FileOrganizerEngine.layoutPresets.forEach { preset ->
                FilterChip(
                    selected = state.layoutPattern == preset,
                    onClick = { onSelectPattern(preset) },
                    label = { Text(preset) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Dry Run Mode (Preview Only)", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = state.dryRun, onCheckedChange = onToggleDryRun)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onExecuteOrganize, enabled = !state.isBusy) {
                Text(if (state.dryRun) "Run Dry Preview" else "Organize Files")
            }
            OutlinedButton(onClick = onPickFolder, enabled = !state.isBusy) {
                Text("Select Folder")
            }
        }

        Text("Routing Preview (${state.organizePreview.size} files)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(state.organizePreview.take(100), key = { it.file.id }) { item ->
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(item.file.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text("-> ${item.targetRelativePath}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
