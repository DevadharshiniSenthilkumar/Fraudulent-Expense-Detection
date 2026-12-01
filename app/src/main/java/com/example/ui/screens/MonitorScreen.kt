package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AuditLogEntity
import com.example.data.BlueprintCatalog
import com.example.data.ClaimEntity
import com.example.ui.AuditUiState
import com.example.ui.QueueMetrics
import com.example.ui.components.ScoreHistogramCanvas
import com.example.ui.components.formatInr
import com.example.ui.theme.AmberRiskMedium
import com.example.ui.theme.CrimsonRiskHigh
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldRiskLow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun MonitorScreen(
    uiState: AuditUiState,
    claims: List<ClaimEntity>,
    metrics: QueueMetrics,
    auditLogs: List<AuditLogEntity>,
    onSimulateDrift: () -> Unit,
    onTriggerRetrain: () -> Unit,
    modifier: Modifier = Modifier
) {
    val drift = uiState.driftSnapshot
    val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
            item {
                Column {
                    Text("Telemetry, Drift & Governance", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Stages 5, 16, 22–24, 28–30 • ${drift.modelVersion}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Stage 22-24: Drift & Prometheus/Evidently Monitor
            item {
                val alertColor = if (drift.isDriftAlert) CrimsonRiskHigh else EmeraldRiskLow
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, alertColor.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Evidently Drift & Alertmanager", style = MaterialTheme.typography.titleMedium)
                            Surface(
                                color = alertColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (drift.isDriftAlert) "DRIFT ALERT (PSI > 0.20)" else "HEALTHY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = alertColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MetricTile("PSI Score", "${drift.psiScore}", alertColor, Modifier.weight(1f))
                            MetricTile("KS Stat", "${drift.ksStatistic} (p=${drift.ksPValue})", CyanSecondary, Modifier.weight(1f))
                            MetricTile("HIGH Share", "${drift.highFlagSharePct}%", AmberRiskMedium, Modifier.weight(1f))
                        }

                        Text(
                            text = "Last Retrained: ${drift.lastRetrainedLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = onSimulateDrift,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("simulate_drift_button")
                            ) {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Simulate Drift")
                            }
                            Button(
                                onClick = onTriggerRetrain,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("trigger_ct_retrain_button")
                            ) {
                                Icon(Icons.Filled.Autorenew, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("CT Retrain")
                            }
                        }
                    }
                }
            }

            // Stage 4 & 22: Score Distribution Histogram
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Risk Score Distribution (${claims.size} Claims)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        ScoreHistogramCanvas(scores = claims.map { it.riskScore })
                    }
                }
            }

            // Stage 30: Business KPI & ROI
            item {
                val savingsEstimate = metrics.fraudExposureInr * 0.84
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text("Stage 30: Executive Business KPIs", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            MetricTile("Fraud Caught Est.", formatInr(savingsEstimate), EmeraldRiskLow, Modifier.weight(1f))
                            MetricTile("Confirmation Rate", "${metrics.confirmationRatePct.roundToInt()}%", CyanSecondary, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            MetricTile("Manual Review Saved", "78%", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            MetricTile("PR-AUC (OOT)", "0.89", EmeraldRiskLow, Modifier.weight(1f))
                        }
                    }
                }
            }

            // Stage 5: Statistical Tests Summary
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text("Stage 5: Statistical Tests (Bonferroni α=0.0071)", style = MaterialTheme.typography.titleMedium)
                        BlueprintCatalog.statisticalTests.forEach { test ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(test.testName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${test.statisticLabel} • ${test.pValueFormatted}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (test.significantAfterBonferroni) EmeraldRiskLow else CyanSecondary
                                        )
                                    }
                                    Text(
                                        text = test.interpretation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Stage 16: Fairlearn Bias Audit & Stage 28 Governance
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Balance, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Stage 16: Fairlearn Bias & Parity Audit", style = MaterialTheme.typography.titleMedium)
                        }
                        BlueprintCatalog.fairnessAudit.forEach { grp ->
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${grp.groupName} (${grp.dimension})", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = "Flag ${grp.flagRatePct}% • FPR ${grp.falsePositiveRatePct}% • DPD ${grp.demographicParityDiff}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Stage 28 Governance: Model Card Approved • Human-in-the-loop required (no automated penalties).",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            // Stage 29: Immutable Structured Audit Log
            item {
                Text("Stage 29: Immutable JSON Audit Trail", style = MaterialTheme.typography.titleMedium)
            }

            items(auditLogs.take(15), key = { it.id }) { log ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${log.correlationId} • ${log.action}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = timeFormatter.format(Date(log.timestampMs)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Actor: ${log.actorRole} • Target: ${log.claimId} • ${log.modelVersion}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = log.payloadJson,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
        }
    }
}
