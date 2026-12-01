package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BlueprintCatalog
import com.example.data.BlueprintPhase
import com.example.data.BlueprintStage
import com.example.data.DeliverableEntity
import com.example.ui.AuditUiState
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldRiskLow

@Composable
fun BlueprintScreen(
    uiState: AuditUiState,
    deliverables: List<DeliverableEntity>,
    onPhaseSelected: (BlueprintPhase?) -> Unit,
    onQueryChanged: (String) -> Unit,
    onToggleDeliverable: (DeliverableEntity) -> Unit,
    onCopiedArtifact: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val query = uiState.blueprintQuery.trim().lowercase()
    val filteredStages = remember(uiState.selectedBlueprintPhase, query) {
        BlueprintCatalog.stages.filter { stage ->
            val phaseMatch = uiState.selectedBlueprintPhase == null || stage.phase == uiState.selectedBlueprintPhase
            val queryMatch = query.isEmpty() ||
                stage.title.lowercase().contains(query) ||
                stage.summary.lowercase().contains(query) ||
                stage.deliverable.lowercase().contains(query) ||
                stage.bullets.any { it.lowercase().contains(query) } ||
                "stage ${stage.number}".contains(query)
            phaseMatch && queryMatch
        }
    }

    val completedCount = deliverables.count { it.isCompleted }
    val totalDeliverables = deliverables.size.coerceAtLeast(1)

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
            item {
                Column {
                    Text("32-Stage Enterprise Blueprint", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Full MLOps architecture, code artifacts & final deliverables tracker",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Final Deliverables Checklist Progress Card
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
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Final Deliverables Checklist", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "$completedCount / ${deliverables.size} Ready",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldRiskLow
                            )
                        }
                        LinearProgressIndicator(
                            progress = { completedCount.toFloat() / totalDeliverables.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        deliverables.forEach { item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onToggleDeliverable(item) }
                                    .padding(vertical = 4.dp)
                                    .testTag("deliverable_row_${item.id}")
                            ) {
                                Checkbox(
                                    checked = item.isCompleted,
                                    onCheckedChange = { onToggleDeliverable(item) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.id}. ${item.title} (${item.stageRange})",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = item.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Search + Phase Filter
            item {
                OutlinedTextField(
                    value = uiState.blueprintQuery,
                    onValueChange = onQueryChanged,
                    placeholder = { Text("Search any of 32 stages, tools (DVC, Feast, SHAP, FastAPI)...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search Blueprint") },
                    trailingIcon = {
                        if (uiState.blueprintQuery.isNotEmpty()) {
                            IconButton(onClick = { onQueryChanged("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("blueprint_search_input")
                )
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = uiState.selectedBlueprintPhase == null,
                        onClick = { onPhaseSelected(null) },
                        label = { Text("All 32 Stages") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                    BlueprintPhase.entries.forEach { phase ->
                        FilterChip(
                            selected = uiState.selectedBlueprintPhase == phase,
                            onClick = { onPhaseSelected(phase) },
                            label = { Text(phase.label) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }

            items(filteredStages, key = { it.number }) { stage ->
                StageCard(
                    stage = stage,
                    onCopiedArtifact = onCopiedArtifact
                )
            }
        }
    }
}

@Composable
private fun StageCard(
    stage: BlueprintStage,
    onCopiedArtifact: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(stage.codeArtifact != null && stage.number in listOf(2, 13, 19)) }
    val clipboard = LocalClipboardManager.current

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { expanded = !expanded }
            .testTag("blueprint_stage_${stage.number}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "STAGE ${stage.number} • ${stage.phase.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanSecondary
                    )
                    Text(
                        text = stage.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse stage" else "Expand stage"
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stage.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(visible = expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 10.dp)
                ) {
                    stage.bullets.forEach { bullet ->
                        Text(
                            text = "• $bullet",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Deliverable: ${stage.deliverable}",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(9.dp)
                        )
                    }

                    if (stage.codeArtifact != null && stage.codeArtifactTitle != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = stage.codeArtifactTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    TextButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(stage.codeArtifact))
                                            onCopiedArtifact(stage.codeArtifactTitle)
                                        },
                                        modifier = Modifier.testTag("copy_artifact_${stage.number}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "Copy code"
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Copy")
                                    }
                                }
                                Text(
                                    text = stage.codeArtifact,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
