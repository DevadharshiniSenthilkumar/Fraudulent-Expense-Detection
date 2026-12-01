package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ClaimEntity
import com.example.domain.AuditorVerdict
import com.example.domain.FusionWeights
import com.example.domain.HybridRiskEngine
import com.example.domain.LayerBreakdown
import com.example.ui.components.LayerBreakdownBars
import com.example.ui.components.RiskGaugeArc
import com.example.ui.components.ShapContributionList
import com.example.ui.components.VerdictChip
import com.example.ui.components.formatInr
import com.example.ui.theme.AmberRiskMedium
import com.example.ui.theme.CrimsonRiskHigh
import com.example.ui.theme.EmeraldRiskLow
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClaimDetailScreen(
    claim: ClaimEntity?,
    weights: FusionWeights,
    onBack: () -> Unit,
    onSubmitVerdict: (ClaimEntity, AuditorVerdict, String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(claim?.claimId ?: "Claim Forensics", style = MaterialTheme.typography.titleLarge)
                        if (claim != null) {
                            Text(
                                text = "${claim.employeeName} • ${claim.department} (${claim.grade})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Audit Queue"
                        )
                    }
                }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        if (claim == null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Text("Claim record not found.")
            }
            return@Scaffold
        }

        val liveExplain = remember(claim, weights) {
            HybridRiskEngine.scoreClaim(claim.toClaimInput(), weights)
        }
        var noteText by remember(claim.claimId) { mutableStateOf(claim.auditorNote) }

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
            ) {
                // Score Gauge + Summary Card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            RiskGaugeArc(score = claim.riskScore, bucket = claim.bucket)
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = formatInr(claim.amountInr),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${claim.category.displayName} • ${claim.vendorName}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "Latency: ${((claim.scoringLatencyMs * 10).roundToInt() / 10.0)}ms • Ratio: ${((claim.ratioToMedian * 10).roundToInt() / 10.0)}x norm",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                VerdictChip(verdict = claim.verdict)
                            }
                        }
                    }
                }

                // Stage 15: Top-3 "Why Flagged" Reasons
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
                            Text(
                                text = "Stage 15: Top-3 Explainability Reasons",
                                style = MaterialTheme.typography.titleMedium
                            )
                            claim.topReasons.forEachIndexed { idx, reason ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${idx + 1}. $reason",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Stage 13: 6-Layer Hybrid Breakdown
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
                                text = "Stage 13: 6-Layer Hybrid Breakdown",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "100 × (0.15·rule + 0.20·dup + 0.15·vendor + 0.20·anomaly + 0.30·prob)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LayerBreakdownBars(
                                breakdown = LayerBreakdown(
                                    ruleScore = claim.ruleScore,
                                    dupScore = claim.dupScore,
                                    vendorScore = claim.vendorScore,
                                    anomalyScore = claim.anomalyScore,
                                    fraudProb = claim.fraudProb
                                )
                            )
                        }
                    }
                }

                // Stage 15: SHAP Local Feature Attributions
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
                                text = "SHAP Local Feature Attributions",
                                style = MaterialTheme.typography.titleMedium
                            )
                            ShapContributionList(contributions = liveExplain.shapContributions)
                        }
                    }
                }

                // Stage 2 & 6: 5-Table Relational Context
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "Relational Context (5-Table Join)",
                                style = MaterialTheme.typography.titleMedium
                            )
                            ContextRow("Employee", "${claim.employeeId} • ${claim.employeeName} (${claim.department} / ${claim.grade})")
                            ContextRow("Approver", "${claim.approverId} • ${claim.approverName} (${claim.pairApprovalCount} pairs, ${(claim.approverApprovalRate * 100).roundToInt()}% rate)")
                            ContextRow("Vendor", "${claim.vendorId} • ${claim.vendorName} (${claim.vendorDistinctEmployees} users, age ${claim.vendorAgeDays}d)")
                            ContextRow("Policy Check", "Limit ${formatInr(claim.category.approvalLimit * claim.category.gradeMultiplier(claim.grade))} • Utilization ${(claim.limitUtilization * 100).roundToInt()}%")
                            ContextRow("Receipt & Timing", "${if (claim.hasReceipt) "Attached" else "MISSING"} • ${claim.claimDateLabel} • Lag ${claim.submitLagDays}d")
                            ContextRow("Description", claim.description)
                        }
                    }
                }

                // Stage 25 & 28: Human-in-the-Loop Auditor Feedback
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "Stage 25: Auditor Feedback Loop (/v1/feedback)",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Human-in-the-loop governance (Stage 28): model flags, humans decide.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = noteText,
                                onValueChange = { noteText = it },
                                label = { Text("Auditor investigation note") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auditor_note_input")
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = { onSubmitVerdict(claim, AuditorVerdict.CONFIRMED_FRAUD, noteText) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRiskHigh),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("verdict_confirmed_fraud_button")
                                ) {
                                    Icon(Icons.Filled.Error, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Fraud")
                                }
                                Button(
                                    onClick = { onSubmitVerdict(claim, AuditorVerdict.FALSE_POSITIVE, noteText) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldRiskLow),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("verdict_false_positive_button")
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Legit")
                                }
                                OutlinedButton(
                                    onClick = { onSubmitVerdict(claim, AuditorVerdict.NEEDS_INFO, noteText) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("verdict_needs_info_button")
                                ) {
                                    Icon(Icons.Filled.HelpOutline, contentDescription = null, tint = AmberRiskMedium)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Info")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(108.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
    }
}
