package com.example.domain

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Deterministic 6-Layer Hybrid Expense Fraud Detection Engine (Stage 6, 13, 15).
 * Computes:
 *  Layer 1: Rules Engine (rule_score)
 *  Layer 2: Duplicate Detector (dup_score)
 *  Layer 3: Vendor Risk Graph & Concentration (vendor_score)
 *  Layer 4: Anomaly Detection / Isolation Z-Score (anomaly_score)
 *  Layer 5: Supervised Ensemble Probability (fraud_prob)
 *  Layer 6: Weighted Fusion -> risk_score = 100 * sum(w_i * s_i)
 */
object HybridRiskEngine {

    private const val RECEIPT_REQUIRED_THRESHOLD_INR = 2500.0

    fun scoreClaim(
        input: ClaimInput,
        weights: FusionWeights = FusionWeights()
    ): ScoredClaimResult {
        val startNs = System.nanoTime()

        val gradeMult = input.category.gradeMultiplier(input.grade)
        val expectedMedian = input.category.medianByGradeL1 * gradeMult
        val perDiemCap = input.category.perDiemCap * gradeMult
        val approvalLimit = input.category.approvalLimit * gradeMult

        val ratioToMedian = input.amountInr / expectedMedian.coerceAtLeast(1.0)
        val limitUtilization = input.amountInr / approvalLimit.coerceAtLeast(1.0)
        val logAmt = ln(1.0 + max(0.0, input.amountInr))
        val logMedian = ln(1.0 + expectedMedian)
        val amountZScore = (logAmt - logMedian) / 0.42

        val isRoundNumber = input.amountInr >= 1000.0 && (input.amountInr % 500.0 == 0.0)
        val isJustBelowLimit = limitUtilization in 0.90..0.999
        val missingRequiredReceipt = !input.hasReceipt && input.amountInr >= RECEIPT_REQUIRED_THRESHOLD_INR
        val weekendOfficeAnomaly = input.isWeekendOrHoliday && input.category.isOfficeOnly
        val overPerDiem = input.amountInr > perDiemCap

        // Layer 1: Policy Rules Engine (0..1)
        var ruleScore = 0.0
        if (overPerDiem) ruleScore += 0.35
        if (missingRequiredReceipt) ruleScore += 0.30
        if (weekendOfficeAnomaly) ruleScore += 0.35
        if (isJustBelowLimit) ruleScore += 0.30
        if (isRoundNumber) ruleScore += 0.15
        if (input.rolling30dClaimCount >= 12) ruleScore += 0.15
        ruleScore = ruleScore.coerceIn(0.0, 1.0)

        // Layer 2: Duplicate Detector (0..1)
        var dupScore = 0.0
        if (input.exactHashMatchCount > 0) dupScore += 0.75
        if (input.hasFuzzyDuplicateMatch) dupScore += 0.65
        if (input.rolling30dClaimCount >= 14 && ratioToMedian in 0.95..1.05) dupScore += 0.20
        dupScore = dupScore.coerceIn(0.0, 1.0)

        // Layer 3: Vendor Risk (0..1)
        var vendorScore = 0.0
        if (input.vendorDistinctEmployees <= 1) vendorScore += 0.48
        if (input.vendorAgeDays < 30) vendorScore += 0.25
        if (input.sharedBankAccountFlag) vendorScore += 0.55
        if (input.vendorEmployeeSpendShare > 0.65) vendorScore += 0.22
        vendorScore = vendorScore.coerceIn(0.0, 1.0)

        // Layer 4: Unsupervised Anomaly Detection (Isolation-style normalized score 0..1)
        val zNorm = (max(0.0, amountZScore) / 3.0).coerceIn(0.0, 1.0)
        val lagNorm = (max(0, input.submitLagDays - 7) / 35.0).coerceIn(0.0, 1.0)
        val collusionNorm = if (input.pairApprovalCount >= 15 && input.approverApprovalRate >= 0.97) 0.45 else 0.0
        val velocityNorm = (max(0, input.rolling30dClaimCount - 8) / 10.0).coerceIn(0.0, 1.0)
        val anomalyScore = (0.48 * zNorm + 0.18 * lagNorm + 0.22 * collusionNorm + 0.12 * velocityNorm)
            .coerceIn(0.0, 1.0)

        // Layer 5: Supervised XGBoost-Calibrated Log-Odds Ensemble (0..1)
        val logit = -2.85 +
            1.35 * max(0.0, amountZScore) +
            1.40 * (if (isJustBelowLimit) 1.0 else 0.0) +
            1.85 * (if (input.vendorDistinctEmployees <= 1) 1.0 else 0.0) +
            1.95 * (if (input.sharedBankAccountFlag) 1.0 else 0.0) +
            2.15 * (if (input.hasFuzzyDuplicateMatch || input.exactHashMatchCount > 0) 1.0 else 0.0) +
            1.30 * (if (weekendOfficeAnomaly) 1.0 else 0.0) +
            1.15 * (if (missingRequiredReceipt) 1.0 else 0.0) +
            1.25 * (if (input.pairApprovalCount >= 15 && input.approverApprovalRate >= 0.97) 1.0 else 0.0) +
            0.55 * (if (isRoundNumber) 1.0 else 0.0) +
            0.45 * velocityNorm
        val fraudProb = (1.0 / (1.0 + exp(-logit))).coerceIn(0.01, 0.99)

        // Layer 6: Weighted Risk Fusion (Stage 13)
        val w = weights.normalized()
        val rawFused = w.ruleWeight * ruleScore +
            w.dupWeight * dupScore +
            w.vendorWeight * vendorScore +
            w.anomalyWeight * anomalyScore +
            w.supervisedWeight * fraudProb

        val riskScore = (rawFused * 100.0).coerceIn(0.0, 100.0)
        val bucket = RiskBucket.fromScore(riskScore)

        // Stage 15: Local SHAP-style attribution & Top-3 human-readable reasons
        val contributions = buildShapContributions(
            input = input,
            ratioToMedian = ratioToMedian,
            limitUtilization = limitUtilization,
            amountZScore = amountZScore,
            isRoundNumber = isRoundNumber,
            isJustBelowLimit = isJustBelowLimit,
            missingRequiredReceipt = missingRequiredReceipt,
            weekendOfficeAnomaly = weekendOfficeAnomaly
        )

        val topReasons = contributions
            .filter { it.impact > 0.0 && it.reasonSentence != null }
            .sortedByDescending { it.impact }
            .take(3)
            .mapNotNull { it.reasonSentence }
            .ifEmpty {
                listOf("Within policy norms for ${input.grade} ${input.category.displayName} (ratio ${format1Dec(ratioToMedian)}x median).")
            }

        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000.0).coerceAtLeast(0.4)

        return ScoredClaimResult(
            breakdown = LayerBreakdown(
                ruleScore = ruleScore,
                dupScore = dupScore,
                vendorScore = vendorScore,
                anomalyScore = anomalyScore,
                fraudProb = fraudProb
            ),
            riskScore = riskScore,
            bucket = bucket,
            topReasons = topReasons,
            shapContributions = contributions.sortedByDescending { abs(it.impact) },
            amountZScore = amountZScore,
            ratioToCategoryMedian = ratioToMedian,
            limitUtilization = limitUtilization,
            scoringLatencyMs = elapsedMs
        )
    }

    private fun buildShapContributions(
        input: ClaimInput,
        ratioToMedian: Double,
        limitUtilization: Double,
        amountZScore: Double,
        isRoundNumber: Boolean,
        isJustBelowLimit: Boolean,
        missingRequiredReceipt: Boolean,
        weekendOfficeAnomaly: Boolean
    ): List<ShapContribution> {
        val list = mutableListOf<ShapContribution>()

        val ratioImpact = ((ratioToMedian - 1.2) * 14.0).coerceIn(-8.0, 26.0)
        list += ShapContribution(
            featureName = "ratio_to_cat_median",
            displayLabel = "Amount vs Grade Median",
            featureValue = "${format1Dec(ratioToMedian)}x (z=${format1Dec(amountZScore)})",
            impact = ratioImpact,
            reasonSentence = if (ratioToMedian >= 1.5) {
                "Amount ₹${input.amountInr.roundToInt()} is ${format1Dec(ratioToMedian)}x the ${input.category.displayName} norm for ${input.grade}"
            } else null
        )

        val dupImpact = when {
            input.exactHashMatchCount > 0 -> 28.0
            input.hasFuzzyDuplicateMatch -> 24.0
            else -> -4.5
        }
        list += ShapContribution(
            featureName = "fuzzy_dup_score",
            displayLabel = "Duplicate Match (±3d / ±2%)",
            featureValue = if (input.exactHashMatchCount > 0) "Exact hash match" else if (input.hasFuzzyDuplicateMatch) "Fuzzy >85% match" else "Unique",
            impact = dupImpact,
            reasonSentence = when {
                input.exactHashMatchCount > 0 -> "Exact duplicate hash detected against prior submitted claim"
                input.hasFuzzyDuplicateMatch -> "Fuzzy duplicate match (±3 days, ±2% amount) on ${input.vendorName}"
                else -> null
            }
        )

        val vendorImpact = when {
            input.sharedBankAccountFlag -> 25.0
            input.vendorDistinctEmployees <= 1 && input.vendorAgeDays < 30 -> 22.0
            input.vendorDistinctEmployees <= 1 -> 16.0
            else -> -5.0
        }
        list += ShapContribution(
            featureName = "vendor_distinct_employees",
            displayLabel = "Vendor Graph & Bank",
            featureValue = "${input.vendorDistinctEmployees} emp • age ${input.vendorAgeDays}d" + if (input.sharedBankAccountFlag) " • shared bank" else "",
            impact = vendorImpact,
            reasonSentence = when {
                input.sharedBankAccountFlag -> "Vendor ${input.vendorName} shares a bank account with employee payroll"
                input.vendorDistinctEmployees <= 1 -> "Vendor ${input.vendorName} has only 1 employee user (ghost-vendor pattern)"
                else -> null
            }
        )

        val limitImpact = if (isJustBelowLimit) 18.5 else -2.0
        list += ShapContribution(
            featureName = "just_below_limit",
            displayLabel = "Approval Limit Utilization",
            featureValue = "${(limitUtilization * 100).roundToInt()}% of limit",
            impact = limitImpact,
            reasonSentence = if (isJustBelowLimit) {
                "Split-billing signal: amount sits at ${(limitUtilization * 100).roundToInt()}% of ${input.grade} approval limit"
            } else null
        )

        val weekendImpact = if (weekendOfficeAnomaly) 15.0 else -1.5
        list += ShapContribution(
            featureName = "is_weekend_office",
            displayLabel = "Weekend/Holiday Policy",
            featureValue = if (weekendOfficeAnomaly) "Weekend/Holiday Office Claim" else if (input.isWeekendOrHoliday) "Weekend (Allowed)" else "Weekday",
            impact = weekendImpact,
            reasonSentence = if (weekendOfficeAnomaly) {
                "Claim filed on weekend/holiday for office-only category (${input.category.displayName})"
            } else null
        )

        val collusion = input.pairApprovalCount >= 15 && input.approverApprovalRate >= 0.97
        val collusionImpact = if (collusion) 14.5 else -2.5
        list += ShapContribution(
            featureName = "emp_approver_collusion",
            displayLabel = "Approver Pair Affinity",
            featureValue = "${input.pairApprovalCount} claims • ${(input.approverApprovalRate * 100).roundToInt()}% rate",
            impact = collusionImpact,
            reasonSentence = if (collusion) {
                "Collusion signal: ${input.approverName} approved ${input.pairApprovalCount} consecutive claims (${(input.approverApprovalRate * 100).roundToInt()}%)"
            } else null
        )

        val receiptImpact = if (missingRequiredReceipt) 12.0 else -3.0
        list += ShapContribution(
            featureName = "missing_receipt_flag",
            displayLabel = "Receipt Threshold (>₹2,500)",
            featureValue = if (input.hasReceipt) "Receipt Verified" else "Missing Receipt",
            impact = receiptImpact,
            reasonSentence = if (missingRequiredReceipt) {
                "Missing mandatory receipt for claim above ₹2,500 threshold"
            } else null
        )

        val roundImpact = if (isRoundNumber) 8.5 else -1.0
        list += ShapContribution(
            featureName = "is_round_number",
            displayLabel = "Round-Number Heuristic",
            featureValue = if (isRoundNumber) "Exact ₹500/₹1000 multiple" else "Non-round",
            impact = roundImpact,
            reasonSentence = if (isRoundNumber) {
                "Suspicious exact round-number invoice amount (₹${input.amountInr.roundToInt()})"
            } else null
        )

        return list
    }

    private fun format1Dec(value: Double): String {
        val rounded = (value * 10.0).roundToInt() / 10.0
        return rounded.toString()
    }
}
