package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AuditorVerdict
import com.example.domain.LayerBreakdown
import com.example.domain.RiskBucket
import com.example.domain.ShapContribution
import com.example.domain.UserRole
import com.example.ui.theme.AmberRiskMedium
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CrimsonRiskHigh
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldRiskLow
import kotlin.math.abs
import kotlin.math.roundToInt

fun riskColor(bucket: RiskBucket): Color = when (bucket) {
    RiskBucket.LOW -> EmeraldRiskLow
    RiskBucket.MEDIUM -> AmberRiskMedium
    RiskBucket.HIGH -> CrimsonRiskHigh
}

fun formatInr(amount: Double): String {
    val rounded = amount.roundToInt()
    val s = rounded.toString()
    if (s.length <= 3) return "₹$s"
    val last3 = s.takeLast(3)
    val rest = s.dropLast(3)
    val grouped = rest.reversed().chunked(2).joinToString(",").reversed()
    return "₹$grouped,$last3"
}

@Composable
fun RiskBadge(bucket: RiskBucket, score: Double, modifier: Modifier = Modifier) {
    val color = riskColor(bucket)
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "${bucket.label} ${score.roundToInt()}",
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun VerdictChip(verdict: AuditorVerdict, modifier: Modifier = Modifier) {
    val (color, icon) = when (verdict) {
        AuditorVerdict.CONFIRMED_FRAUD -> CrimsonRiskHigh to Icons.Filled.Error
        AuditorVerdict.FALSE_POSITIVE -> EmeraldRiskLow to Icons.Filled.CheckCircle
        AuditorVerdict.NEEDS_INFO -> AmberRiskMedium to Icons.Filled.Warning
        AuditorVerdict.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant to Icons.Filled.Schedule
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = verdict.label,
            tint = color,
            modifier = Modifier.size(12.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = verdict.label,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

@Composable
fun RoleSelectorChip(
    activeRole: UserRole,
    onRoleSelected: (UserRole) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = true }
                .testTag("role_selector_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = "Active RBAC Role",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = activeRole.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = "Switch Role",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            UserRole.entries.forEach { role ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(role.displayName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                role.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onRoleSelected(role)
                    },
                    modifier = Modifier.testTag("role_option_${role.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
fun RiskGaugeArc(
    score: Double,
    bucket: RiskBucket,
    modifier: Modifier = Modifier
) {
    val activeColor = riskColor(bucket)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(104.dp)
    ) {
        Canvas(modifier = Modifier.size(96.dp)) {
            val strokeWidth = 10.dp.toPx()
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            val sweep = (score.coerceIn(0.0, 100.0) / 100.0 * 270.0).toFloat()
            drawArc(
                color = activeColor,
                startAngle = 135f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${score.roundToInt()}",
                style = MaterialTheme.typography.headlineMedium,
                color = activeColor
            )
            Text(
                text = bucket.label,
                style = MaterialTheme.typography.labelSmall,
                color = activeColor
            )
        }
    }
}

@Composable
fun LayerBreakdownBars(
    breakdown: LayerBreakdown,
    modifier: Modifier = Modifier
) {
    val layers = listOf(
        Triple("1. Policy Rules (15%)", breakdown.ruleScore, CobaltPrimary),
        Triple("2. Duplicate Det. (20%)", breakdown.dupScore, CyanSecondary),
        Triple("3. Vendor Risk (15%)", breakdown.vendorScore, AmberRiskMedium),
        Triple("4. Anomaly / IF (20%)", breakdown.anomalyScore, Color(0xFF8B5CF6)),
        Triple("5. Supervised XGB (30%)", breakdown.fraudProb, CrimsonRiskHigh)
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        layers.forEach { (label, score, color) ->
            Column {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(label, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "${(score * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = color
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                ) {
                    drawRoundRect(
                        color = trackColor,
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawRoundRect(
                        color = color,
                        size = Size(size.width * score.toFloat().coerceIn(0f, 1f), size.height),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
fun ShapContributionList(
    contributions: List<ShapContribution>,
    modifier: Modifier = Modifier
) {
    val maxMag = contributions.maxOfOrNull { abs(it.impact) }?.coerceAtLeast(1.0) ?: 25.0
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        contributions.take(6).forEach { item ->
            val positive = item.impact >= 0.0
            val barColor = if (positive) CrimsonRiskHigh else EmeraldRiskLow
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.displayLabel,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = (if (positive) "+" else "") + ((item.impact * 10).roundToInt() / 10.0),
                        style = MaterialTheme.typography.labelMedium,
                        color = barColor
                    )
                }
                Text(
                    text = item.featureValue,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(5.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                ) {
                    drawRoundRect(
                        color = trackColor,
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    val fraction = (abs(item.impact) / maxMag).toFloat().coerceIn(0.04f, 1f)
                    drawRoundRect(
                        color = barColor,
                        size = Size(size.width * fraction, size.height),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
fun ScoreHistogramCanvas(
    scores: List<Double>,
    modifier: Modifier = Modifier
) {
    val buckets = remember(scores) {
        val bins = IntArray(10)
        scores.forEach { s ->
            val idx = (s / 10.0).toInt().coerceIn(0, 9)
            bins[idx]++
        }
        bins.toList()
    }
    val maxCount = (buckets.maxOrNull() ?: 1).coerceAtLeast(1)
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .border(1.dp, gridColor, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            val barWidth = size.width / 10f
            val gap = barWidth * 0.22f
            buckets.forEachIndexed { idx, count ->
                val ratio = count.toFloat() / maxCount.toFloat()
                val h = (size.height * ratio).coerceAtLeast(if (count > 0) 6.dp.toPx() else 2.dp.toPx())
                val color = when {
                    idx >= 7 -> CrimsonRiskHigh
                    idx >= 4 -> AmberRiskMedium
                    else -> EmeraldRiskLow
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(idx * barWidth + gap / 2f, size.height - h),
                    size = Size(barWidth - gap, h),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("0 (LOW <40)", style = MaterialTheme.typography.labelSmall, color = EmeraldRiskLow)
            Text("40–70 (MED)", style = MaterialTheme.typography.labelSmall, color = AmberRiskMedium)
            Text("70–100 (HIGH)", style = MaterialTheme.typography.labelSmall, color = CrimsonRiskHigh)
        }
    }
}
