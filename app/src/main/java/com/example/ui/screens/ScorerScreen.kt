package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.ExpenseCategory
import com.example.domain.FusionWeights
import com.example.domain.HybridRiskEngine
import com.example.domain.ClaimInput
import com.example.ui.AuditUiState
import com.example.ui.LiveScorerDraft
import com.example.ui.components.LayerBreakdownBars
import com.example.ui.components.RiskGaugeArc
import com.example.ui.components.formatInr
import com.example.ui.theme.CrimsonRiskHigh
import com.example.ui.theme.CyanSecondary
import kotlin.math.roundToInt

@Composable
fun ScorerScreen(
    uiState: AuditUiState,
    onUpdateDraft: ((LiveScorerDraft) -> LiveScorerDraft) -> Unit,
    onLoadPreset: (String) -> Unit,
    onScoreAndIngest: () -> Unit,
    onApplyWeights: (FusionWeights) -> Unit,
    modifier: Modifier = Modifier
) {
    val draft = uiState.scorerDraft
    val previewResult = remember(draft, uiState.weights) {
        val amount = draft.amountText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 1000.0
        HybridRiskEngine.scoreClaim(
            ClaimInput(
                claimId = "LIVE-SIM",
                employeeId = draft.employeeId,
                employeeName = draft.employeeName,
                department = draft.department,
                grade = draft.grade,
                approverId = "APR-11",
                approverName = draft.approverName,
                vendorId = if (draft.isGhostVendor) "VND-904" else "VND-101",
                vendorName = draft.vendorName.ifBlank { "Vendor Corp" },
                category = draft.category,
                amountInr = amount,
                description = draft.description,
                claimDateLabel = if (draft.isWeekendOrHoliday) "2026-12-01 (Sun)" else "2026-12-01 (Tue)",
                isWeekendOrHoliday = draft.isWeekendOrHoliday,
                submitLagDays = draft.submitLagDays,
                hasReceipt = draft.hasReceipt,
                vendorDistinctEmployees = if (draft.isGhostVendor) 1 else 42,
                vendorAgeDays = if (draft.isGhostVendor) 12 else 410,
                vendorEmployeeSpendShare = if (draft.isGhostVendor) 0.82 else 0.14,
                sharedBankAccountFlag = draft.isSharedBankAccount,
                pairApprovalCount = if (draft.isCollusionPair) 24 else 5,
                approverApprovalRate = if (draft.isCollusionPair) 0.99 else 0.81,
                hasFuzzyDuplicateMatch = draft.isFuzzyDuplicate,
                exactHashMatchCount = 0,
                rolling30dClaimCount = draft.rolling30dCount,
                rolling30dSumInr = amount * 2.1
            ),
            uiState.weights
        )
    }

    var localWeights by remember(uiState.weights) { mutableStateOf(uiState.weights) }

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
                    Text(
                        text = "POST /v1/predict Real-Time Scorer",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Interactive 6-layer hybrid inference & Stage 13/14 YAML fusion tuning",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Score Output Hero Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RiskGaugeArc(score = previewResult.riskScore, bucket = previewResult.bucket)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Live Latency: ${((previewResult.scoringLatencyMs * 10).roundToInt() / 10.0)}ms (SLA <200ms)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyanSecondary
                                )
                                Text(
                                    text = "Approval Limit: ${formatInr(draft.category.approvalLimit * draft.category.gradeMultiplier(draft.grade))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                previewResult.topReasons.take(2).forEach { r ->
                                    Text(
                                        text = "• $r",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }

                        LayerBreakdownBars(breakdown = previewResult.breakdown)

                        Button(
                            onClick = onScoreAndIngest,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("ingest_live_claim_button")
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Score & Ingest to Audit Queue")
                        }
                    }
                }
            }

            // Preset Fraud Scenarios
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Load Fraud Scenario Preset", style = MaterialTheme.typography.titleSmall)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        listOf("Split Billing", "Ghost + Bank", "Weekend Office", "Duplicate + Collusion", "Legit Meal").forEach { preset ->
                            OutlinedButton(
                                onClick = { onLoadPreset(preset) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("preset_${preset.lowercase().replace(" ", "_")}")
                            ) {
                                Text(preset)
                            }
                        }
                    }
                }
            }

            // Claim Payload Builder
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
                        Text("Claim Request Payload", style = MaterialTheme.typography.titleMedium)

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = draft.amountText,
                                onValueChange = { v -> onUpdateDraft { it.copy(amountText = v.filter { ch -> ch.isDigit() || ch == '.' }) } },
                                label = { Text("Amount (INR ₹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("scorer_amount_input")
                            )
                            OutlinedTextField(
                                value = draft.vendorName,
                                onValueChange = { v -> onUpdateDraft { it.copy(vendorName = v) } },
                                label = { Text("Vendor Name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text("Expense Category", style = MaterialTheme.typography.labelMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            ExpenseCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = draft.category == cat,
                                    onClick = { onUpdateDraft { it.copy(category = cat) } },
                                    label = { Text(cat.displayName) }
                                )
                            }
                        }

                        Text("Employee Grade", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("L1", "L2", "L3", "L4").forEach { g ->
                                FilterChip(
                                    selected = draft.grade == g,
                                    onClick = { onUpdateDraft { it.copy(grade = g) } },
                                    label = { Text(g) }
                                )
                            }
                        }

                        FeatureToggleRow(
                            label = "Receipt Attached (Mandatory >₹2,500)",
                            checked = draft.hasReceipt,
                            onCheckedChange = { c -> onUpdateDraft { it.copy(hasReceipt = c) } }
                        )
                        FeatureToggleRow(
                            label = "Ghost Vendor (Single Employee Only)",
                            checked = draft.isGhostVendor,
                            onCheckedChange = { c -> onUpdateDraft { it.copy(isGhostVendor = c) } }
                        )
                        FeatureToggleRow(
                            label = "Shared Vendor Bank Account",
                            checked = draft.isSharedBankAccount,
                            onCheckedChange = { c -> onUpdateDraft { it.copy(isSharedBankAccount = c) } }
                        )
                        FeatureToggleRow(
                            label = "Fuzzy Duplicate (±3d, ±2% amt)",
                            checked = draft.isFuzzyDuplicate,
                            onCheckedChange = { c -> onUpdateDraft { it.copy(isFuzzyDuplicate = c) } }
                        )
                        FeatureToggleRow(
                            label = "Weekend / Holiday Submission",
                            checked = draft.isWeekendOrHoliday,
                            onCheckedChange = { c -> onUpdateDraft { it.copy(isWeekendOrHoliday = c) } }
                        )
                        FeatureToggleRow(
                            label = "Employee–Approver Collusion (>97% rate)",
                            checked = draft.isCollusionPair,
                            onCheckedChange = { c -> onUpdateDraft { it.copy(isCollusionPair = c) } }
                        )
                    }
                }
            }

            // Stage 13/14: Fusion Weights Config (RBAC gated for ML Engineer / Admin)
            item {
                val canTune = uiState.activeRole.canTuneWeightsAndRetrain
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
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Stage 13/14: YAML Fusion Weights", style = MaterialTheme.typography.titleMedium)
                            }
                            OutlinedButton(
                                onClick = {
                                    val defaults = FusionWeights()
                                    localWeights = defaults
                                    onApplyWeights(defaults)
                                },
                                enabled = canTune
                            ) {
                                Icon(Icons.Filled.RestartAlt, contentDescription = "Reset Weights")
                            }
                        }

                        if (!canTune) {
                            Surface(
                                color = CrimsonRiskHigh.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Read-only for ${uiState.activeRole.displayName}. Switch role to ML Engineer or Admin to deploy updated fusion weights.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrimsonRiskHigh,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        val norm = localWeights.normalized()
                        WeightSlider("Rules Engine", norm.ruleWeight, canTune) { v ->
                            localWeights = localWeights.copy(ruleWeight = v)
                        }
                        WeightSlider("Duplicate Detector", norm.dupWeight, canTune) { v ->
                            localWeights = localWeights.copy(dupWeight = v)
                        }
                        WeightSlider("Vendor Risk Graph", norm.vendorWeight, canTune) { v ->
                            localWeights = localWeights.copy(vendorWeight = v)
                        }
                        WeightSlider("Isolation Anomaly", norm.anomalyWeight, canTune) { v ->
                            localWeights = localWeights.copy(anomalyWeight = v)
                        }
                        WeightSlider("Supervised XGBoost", norm.supervisedWeight, canTune) { v ->
                            localWeights = localWeights.copy(supervisedWeight = v)
                        }

                        Button(
                            onClick = { onApplyWeights(localWeights) },
                            enabled = canTune,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("apply_fusion_weights_button")
                        ) {
                            Text("Hot-Reload Fusion Config & Re-Score All")
                        }
                    }
                }
            }

            // Stage 19: JSON API Response Preview
            item {
                val reasonsJson = previewResult.topReasons.joinToString(", ") { "\"${it.replace("\"", "'")}\"" }
                val jsonPreview = """
{
  "endpoint": "POST /v1/predict",
  "model_version": "${uiState.driftSnapshot.modelVersion}",
  "risk_score": ${(previewResult.riskScore * 10).roundToInt() / 10.0},
  "risk_bucket": "${previewResult.bucket.label}",
  "latency_ms": ${(previewResult.scoringLatencyMs * 10).roundToInt() / 10.0},
  "top_3_reasons": [$reasonsJson]
}
                """.trimIndent()
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("API Response Payload (/v1/predict)", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = jsonPreview,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun WeightSlider(
    name: String,
    normalizedValue: Double,
    enabled: Boolean,
    onValueChange: (Double) -> Unit
) {
    Column {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(name, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "${(normalizedValue * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium
            )
        }
        Slider(
            value = normalizedValue.toFloat(),
            onValueChange = { onValueChange(it.toDouble()) },
            valueRange = 0.05f..0.60f,
            enabled = enabled
        )
    }
}
