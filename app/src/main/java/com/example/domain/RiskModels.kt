package com.example.domain

enum class ExpenseCategory(
    val displayName: String,
    val medianByGradeL1: Double,
    val perDiemCap: Double,
    val approvalLimit: Double,
    val isOfficeOnly: Boolean
) {
    TRAVEL("Travel", 8500.0, 15000.0, 25000.0, false),
    LODGING("Lodging", 6200.0, 10000.0, 20000.0, false),
    MEALS("Meals", 1200.0, 2500.0, 5000.0, false),
    SOFTWARE("Software", 4000.0, 12000.0, 15000.0, true),
    OFFICE_SUPPLIES("Office Supplies", 1800.0, 6000.0, 10000.0, true),
    CLIENT_ENTERTAINMENT("Client Entertainment", 5500.0, 12000.0, 15000.0, false);

    fun gradeMultiplier(grade: String): Double = when (grade) {
        "L1" -> 1.0
        "L2" -> 1.25
        "L3" -> 1.6
        "L4" -> 2.1
        else -> 1.0
    }
}

enum class RiskBucket(val label: String) {
    LOW("LOW"),
    MEDIUM("MEDIUM"),
    HIGH("HIGH");

    companion object {
        fun fromScore(score: Double): RiskBucket = when {
            score >= 70.0 -> HIGH
            score >= 40.0 -> MEDIUM
            else -> LOW
        }
    }
}

enum class FraudPattern(val label: String) {
    NONE("Legitimate"),
    DUPLICATE_SHIFTED("Duplicate Claim (Shifted)"),
    INFLATED_AMOUNT("Inflated 1.5-3x Norm"),
    ROUND_NUMBER("Round-Number Anomaly"),
    GHOST_VENDOR("Ghost Vendor (Single User)"),
    SPLIT_LIMIT_HUGGING("Split Billing (<95% Limit)"),
    COLLUSION_PAIR("Employee-Approver Collusion"),
    WEEKEND_OFFICE("Weekend/Holiday Office Claim"),
    SHARED_BANK_ACCOUNT("Shared Vendor Bank Account")
}

enum class AuditorVerdict(val label: String, val apiValue: String) {
    PENDING("Pending Review", "pending"),
    CONFIRMED_FRAUD("Confirmed Fraud", "confirmed_fraud"),
    FALSE_POSITIVE("False Positive", "false_positive"),
    NEEDS_INFO("Needs Info", "needs_info")
}

enum class UserRole(
    val displayName: String,
    val canReviewClaims: Boolean,
    val canBatchScore: Boolean,
    val canTuneWeightsAndRetrain: Boolean,
    val canManageRbac: Boolean,
    val summary: String
) {
    AUDITOR(
        displayName = "Auditor",
        canReviewClaims = true,
        canBatchScore = false,
        canTuneWeightsAndRetrain = false,
        canManageRbac = false,
        summary = "Predict, view SHAP explanations, submit feedback"
    ),
    FINANCE_MANAGER(
        displayName = "Finance Manager",
        canReviewClaims = true,
        canBatchScore = true,
        canTuneWeightsAndRetrain = false,
        canManageRbac = false,
        summary = "Auditor rights + KPI dashboards & batch scoring"
    ),
    ML_ENGINEER(
        displayName = "ML Engineer",
        canReviewClaims = true,
        canBatchScore = true,
        canTuneWeightsAndRetrain = true,
        canManageRbac = false,
        summary = "Model registry, fusion YAML weights, drift & retrain"
    ),
    ADMIN(
        displayName = "Admin",
        canReviewClaims = true,
        canBatchScore = true,
        canTuneWeightsAndRetrain = true,
        canManageRbac = true,
        summary = "Full platform governance, RBAC & audit access"
    )
}

data class FusionWeights(
    val ruleWeight: Double = 0.15,
    val dupWeight: Double = 0.20,
    val vendorWeight: Double = 0.15,
    val anomalyWeight: Double = 0.20,
    val supervisedWeight: Double = 0.30
) {
    fun normalized(): FusionWeights {
        val sum = (ruleWeight + dupWeight + vendorWeight + anomalyWeight + supervisedWeight).coerceAtLeast(0.001)
        return FusionWeights(
            ruleWeight = ruleWeight / sum,
            dupWeight = dupWeight / sum,
            vendorWeight = vendorWeight / sum,
            anomalyWeight = anomalyWeight / sum,
            supervisedWeight = supervisedWeight / sum
        )
    }
}

data class ShapContribution(
    val featureName: String,
    val displayLabel: String,
    val featureValue: String,
    val impact: Double, // positive pushes risk up, negative pushes risk down
    val reasonSentence: String?
)

data class LayerBreakdown(
    val ruleScore: Double,      // 0..1
    val dupScore: Double,       // 0..1
    val vendorScore: Double,    // 0..1
    val anomalyScore: Double,   // 0..1
    val fraudProb: Double       // 0..1
)

data class ClaimInput(
    val claimId: String,
    val employeeId: String,
    val employeeName: String,
    val department: String,
    val grade: String,
    val approverId: String,
    val approverName: String,
    val vendorId: String,
    val vendorName: String,
    val category: ExpenseCategory,
    val amountInr: Double,
    val description: String,
    val claimDateLabel: String,
    val isWeekendOrHoliday: Boolean,
    val submitLagDays: Int,
    val hasReceipt: Boolean,
    val vendorDistinctEmployees: Int,
    val vendorAgeDays: Int,
    val vendorEmployeeSpendShare: Double,
    val sharedBankAccountFlag: Boolean,
    val pairApprovalCount: Int,
    val approverApprovalRate: Double,
    val hasFuzzyDuplicateMatch: Boolean,
    val exactHashMatchCount: Int,
    val rolling30dClaimCount: Int,
    val rolling30dSumInr: Double,
    val injectedPattern: FraudPattern = FraudPattern.NONE
)

data class ScoredClaimResult(
    val breakdown: LayerBreakdown,
    val riskScore: Double, // 0..100
    val bucket: RiskBucket,
    val topReasons: List<String>,
    val shapContributions: List<ShapContribution>,
    val amountZScore: Double,
    val ratioToCategoryMedian: Double,
    val limitUtilization: Double,
    val scoringLatencyMs: Double
)

data class DriftSnapshot(
    val psiScore: Double,
    val ksStatistic: Double,
    val ksPValue: Double,
    val highFlagSharePct: Double,
    val baselineHighFlagPct: Double,
    val isDriftAlert: Boolean,
    val modelVersion: String,
    val lastRetrainedLabel: String
)

data class FairnessGroupMetric(
    val groupName: String,
    val dimension: String,
    val sampleCount: Int,
    val flagRatePct: Double,
    val falsePositiveRatePct: Double,
    val demographicParityDiff: Double
)

data class StatisticalTestResult(
    val testName: String,
    val businessQuestion: String,
    val statisticLabel: String,
    val pValueFormatted: String,
    val interpretation: String,
    val significantAfterBonferroni: Boolean
)
