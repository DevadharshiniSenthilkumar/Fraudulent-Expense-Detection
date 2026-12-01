package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.AuditorVerdict
import com.example.domain.ClaimInput
import com.example.domain.ExpenseCategory
import com.example.domain.FraudPattern
import com.example.domain.RiskBucket

@Entity(tableName = "claims")
data class ClaimEntity(
    @PrimaryKey val claimId: String,
    val employeeId: String,
    val employeeName: String,
    val department: String,
    val grade: String,
    val approverId: String,
    val approverName: String,
    val vendorId: String,
    val vendorName: String,
    val categoryName: String,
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
    val injectedPatternName: String,
    // Scored outputs
    val ruleScore: Double,
    val dupScore: Double,
    val vendorScore: Double,
    val anomalyScore: Double,
    val fraudProb: Double,
    val riskScore: Double,
    val riskBucketName: String,
    val reason1: String,
    val reason2: String,
    val reason3: String,
    val ratioToMedian: Double,
    val limitUtilization: Double,
    val amountZScore: Double,
    val scoringLatencyMs: Double,
    // Auditor feedback loop (Stage 25)
    val verdictName: String = AuditorVerdict.PENDING.name,
    val auditorNote: String = "",
    val reviewedByRole: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
) {
    fun toClaimInput(): ClaimInput = ClaimInput(
        claimId = claimId,
        employeeId = employeeId,
        employeeName = employeeName,
        department = department,
        grade = grade,
        approverId = approverId,
        approverName = approverName,
        vendorId = vendorId,
        vendorName = vendorName,
        category = ExpenseCategory.valueOf(categoryName),
        amountInr = amountInr,
        description = description,
        claimDateLabel = claimDateLabel,
        isWeekendOrHoliday = isWeekendOrHoliday,
        submitLagDays = submitLagDays,
        hasReceipt = hasReceipt,
        vendorDistinctEmployees = vendorDistinctEmployees,
        vendorAgeDays = vendorAgeDays,
        vendorEmployeeSpendShare = vendorEmployeeSpendShare,
        sharedBankAccountFlag = sharedBankAccountFlag,
        pairApprovalCount = pairApprovalCount,
        approverApprovalRate = approverApprovalRate,
        hasFuzzyDuplicateMatch = hasFuzzyDuplicateMatch,
        exactHashMatchCount = exactHashMatchCount,
        rolling30dClaimCount = rolling30dClaimCount,
        rolling30dSumInr = rolling30dSumInr,
        injectedPattern = FraudPattern.valueOf(injectedPatternName)
    )

    val bucket: RiskBucket get() = RiskBucket.valueOf(riskBucketName)
    val verdict: AuditorVerdict get() = AuditorVerdict.valueOf(verdictName)
    val category: ExpenseCategory get() = ExpenseCategory.valueOf(categoryName)
    val injectedPattern: FraudPattern get() = FraudPattern.valueOf(injectedPatternName)
    val topReasons: List<String> get() = listOf(reason1, reason2, reason3).filter { it.isNotBlank() }
}

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val correlationId: String,
    val actorRole: String,
    val action: String,
    val claimId: String,
    val modelVersion: String,
    val riskScore: Double?,
    val payloadJson: String,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "deliverables")
data class DeliverableEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val stageRange: String,
    val summary: String,
    val isCompleted: Boolean = false
)
