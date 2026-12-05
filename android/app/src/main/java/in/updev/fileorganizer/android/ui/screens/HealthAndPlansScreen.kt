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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.updev.fileorganizer.android.model.HealthState
import `in`.updev.fileorganizer.android.model.PlanTier
import `in`.updev.fileorganizer.android.ui.MainUiState

@Composable
fun HealthAndPlansScreen(
    state: MainUiState,
    onRefreshHealth: () -> Unit,
    onToggleBillingCycle: (Boolean) -> Unit,
    onSelectTier: (PlanTier) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Application Health Matrix", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Overall Status: ${state.overallHealth.name}", style = MaterialTheme.typography.bodySmall)
            }
            OutlinedButton(onClick = onRefreshHealth) {
                Text("Refresh")
            }
        }

        state.healthChecks.forEach { check ->
            val containerColor = when (check.status) {
                HealthState.HEALTHY -> MaterialTheme.colorScheme.surfaceVariant
                HealthState.DEGRADED -> MaterialTheme.colorScheme.tertiaryContainer
                HealthState.CRITICAL -> MaterialTheme.colorScheme.errorContainer
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = containerColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${check.name} (${check.category})", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text(check.status.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    }
                    LinearProgressIndicator(
                        progress = { (check.utilizationPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(check.summary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Plans & Pricing Tiers", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Annual", style = MaterialTheme.typography.bodySmall)
                Switch(
                    checked = state.billingCycle == "ANNUAL",
                    onCheckedChange = onToggleBillingCycle
                )
            }
        }

        PlanTier.entries.forEach { tier ->
            val isCurrent = tier == state.activePlan
            val priceLabel = when {
                tier.monthlyPriceUsd == 0 -> "$0 forever"
                state.billingCycle == "ANNUAL" -> "$${tier.annualPriceUsd}/yr"
                else -> "$${tier.monthlyPriceUsd}/mo"
            }

            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${tier.displayName} - $priceLabel", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (isCurrent) {
                            Text("ACTIVE", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Text(tier.tagline, style = MaterialTheme.typography.bodySmall)
                    tier.features.forEach { feat ->
                        Text("• $feat", style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = { onSelectTier(tier) },
                        enabled = !isCurrent,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Text(if (isCurrent) "Current Plan" else "Select ${tier.displayName}")
                    }
                }
            }
        }
    }
}
