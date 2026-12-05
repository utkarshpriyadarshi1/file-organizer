package `in`.updev.fileorganizer.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import `in`.updev.fileorganizer.android.engine.FileOrganizerEngine
import `in`.updev.fileorganizer.android.ui.MainUiState

@Composable
fun DuplicatesScreen(
    state: MainUiState,
    onScanDuplicates: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onAutoSelect: (Boolean) -> Unit,
    onDeleteSelected: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Duplicate Cleaner", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Size-filtered SHA-256 detection in '${state.selectedFolderLabel}'", style = MaterialTheme.typography.bodySmall)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onScanDuplicates, enabled = !state.isBusy) {
                Text("Scan Duplicates")
            }
            if (state.selectedDuplicateIds.isNotEmpty()) {
                Button(
                    onClick = onDeleteSelected,
                    enabled = !state.isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete (${state.selectedDuplicateIds.size})")
                }
            }
        }

        if (state.duplicateGroups.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onAutoSelect(true) }) {
                    Text("Keep Oldest")
                }
                OutlinedButton(onClick = { onAutoSelect(false) }) {
                    Text("Keep Latest")
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            items(state.duplicateGroups, key = { it.sha256 }) { group ->
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "SHA-256: ${group.sha256.take(16)}... (${FileOrganizerEngine.formatBytes(group.sizeBytes)})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        group.files.forEach { file ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = file.id in state.selectedDuplicateIds,
                                    onCheckedChange = { onToggleSelect(file.id) }
                                )
                                Text(file.relativePath, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
