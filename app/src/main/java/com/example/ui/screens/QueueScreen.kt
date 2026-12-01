package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClaimEntity
import com.example.domain.UserRole
import com.example.ui.AuditUiState
import com.example.ui.QueueFilter
import com.example.ui.QueueMetrics
import com.example.ui.components.RiskBadge
import com.example.ui.components.RoleSelectorChip
import com.example.ui.components.VerdictChip
import com.example.ui.components.formatInr
import com.example.ui.theme.AmberRiskMedium
import com.example.ui.theme.CrimsonRiskHigh
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldRiskLow
import kotlin.math.roundToInt

@Composable
fun QueueScreen(
    uiState: AuditUiState,
    claims: List<ClaimEntity>,
    metrics: QueueMetrics,
    onRoleSelected: (UserRole) -> Unit,
    onFilterSelected: (QueueFilter) -> Unit,
    onSearchChanged: (String) -> Unit,
    onGenerateBatch: (count: Int, fraudRate: Double) -> Unit,
    onClaimClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showBatchDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
            item {
                HeroCommandHeader(
                    activeRole = uiState.activeRole,
                    metrics = metrics,
                    onRoleSelected = onRoleSelected,
                    onOpenBatchGenerator = { showBatchDialog = true }
                )
            }

            item {
                KpiRibbon(metrics = metrics)
            }

            item {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChanged,
                    placeholder = { Text("Search claim ID, employee, vendor, or reason...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChanged("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("queue_search_input")
                )
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    QueueFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = uiState.queueFilter == filter,
                            onClick = { onFilterSelected(filter) },
                            label = { Text(filter.label) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("filter_chip_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (claims.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No claims match current filter",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Clear filters or generate a fresh synthetic ETL batch.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(claims, key = { it.claimId }) { claim ->
                    ClaimTriageCard(
                        claim = claim,
                        onClick = { onClaimClick(claim.claimId) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showBatchDialog) {
        BatchGeneratorDialog(
            canBatch = uiState.activeRole.canBatchScore,
            roleName = uiState.activeRole.displayName,
            onDismiss = { showBatchDialog = false },
            onConfirm = { count, rate ->
                showBatchDialog = false
                onGenerateBatch(count, rate)
            }
        )
    }
}

@Composable
private fun HeroCommandHeader(
    activeRole: UserRole,
    metrics: QueueMetrics,
    onRoleSelected: (UserRole) -> Unit,
    onOpenBatchGenerator: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_forensics_hero_banner),
            contentDescription = "Financial forensics analytics backdrop",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(186.dp)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xEE070C18),
                            Color(0xCC0F172A),
                            Color(0x880B132B)
                        )
                    )
                )
        )
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .height(186.dp)
                .padding(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AUDITGUARD ENTERPRISE",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanSecondary
                    )
                    Text(
                        text = "Expense Fraud Triage",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                }
                RoleSelectorChip(
                    activeRole = activeRole,
                    onRoleSelected = onRoleSelected
                )
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "${metrics.highRiskCount} HIGH-RISK • ${metrics.pendingReviewCount} PENDING",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFCA5A5)
                    )
                    Text(
                        text = "Exposure: ${formatInr(metrics.fraudExposureInr)}",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
                Button(
                    onClick = onOpenBatchGenerator,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("open_batch_generator_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simulate ETL")
                }
            }
        }
    }
}

@Composable
private fun KpiRibbon(metrics: QueueMetrics) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        MiniKpiCard(
            label = "Recall (SLA ≥80%)",
            value = "${metrics.recallPct.roundToInt()}%",
            accent = if (metrics.recallPct >= 80.0) EmeraldRiskLow else AmberRiskMedium,
            modifier = Modifier.weight(1f)
        )
        MiniKpiCard(
            label = "FPR (POC ≤15%)",
            value = "${((metrics.falsePositiveRatePct * 10).roundToInt() / 10.0)}%",
            accent = if (metrics.falsePositiveRatePct <= 15.0) EmeraldRiskLow else CrimsonRiskHigh,
            modifier = Modifier.weight(1f)
        )
        MiniKpiCard(
            label = "p95 (<200ms)",
            value = "${((metrics.p95LatencyMs * 10).roundToInt() / 10.0)}ms",
            accent = CyanSecondary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MiniKpiCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ClaimTriageCard(
    claim: ClaimEntity,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("claim_card_${claim.claimId}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = claim.claimId,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${claim.employeeName} (${claim.grade})",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                RiskBadge(bucket = claim.bucket, score = claim.riskScore)
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${claim.category.displayName} • ${claim.vendorName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatInr(claim.amountInr),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (claim.reason1.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Why flagged: ${claim.reason1}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${claim.department} • ${claim.claimDateLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                VerdictChip(verdict = claim.verdict)
            }
        }
    }
}

@Composable
private fun BatchGeneratorDialog(
    canBatch: Boolean,
    roleName: String,
    onDismiss: () -> Unit,
    onConfirm: (count: Int, fraudRate: Double) -> Unit
) {
    var count by remember { mutableIntStateOf(20) }
    var fraudPct by remember { mutableFloatStateOf(20f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.AddCircleOutline, contentDescription = null) },
        title = { Text("Stage 2: Synthetic ETL Batch") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Simulates 5 relational tables (claims, employees, vendors, approvers, policies) -> Bronze/Silver/Gold -> 6-Layer Risk Scorer.",
                    style = MaterialTheme.typography.bodySmall
                )
                if (!canBatch) {
                    Surface(
                        color = CrimsonRiskHigh.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "RBAC Policy (Stage 21): $roleName role does not permit /v1/batch_predict. Switch to Finance Manager, ML Engineer, or Admin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonRiskHigh,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                Text("Batch Size: $count claims", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 20, 50).forEach { n ->
                        OutlinedButton(
                            onClick = { count = n },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("$n")
                        }
                    }
                }
                Text(
                    text = "Fraud Injection Rate: ${fraudPct.roundToInt()}% (Enterprise baseline 3–5%)",
                    style = MaterialTheme.typography.titleSmall
                )
                Slider(
                    value = fraudPct,
                    onValueChange = { fraudPct = it },
                    valueRange = 4f..35f
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(count, (fraudPct / 100.0)) },
                enabled = canBatch,
                modifier = Modifier.testTag("confirm_batch_generate_button")
            ) {
                Text("Run ETL & Score")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
