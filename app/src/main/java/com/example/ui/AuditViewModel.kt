package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuditDatabase
import com.example.data.AuditLogEntity
import com.example.data.AuditRepository
import com.example.data.BlueprintCatalog
import com.example.data.BlueprintPhase
import com.example.data.ClaimEntity
import com.example.data.DeliverableEntity
import com.example.domain.AuditorVerdict
import com.example.domain.ClaimInput
import com.example.domain.DriftSnapshot
import com.example.domain.ExpenseCategory
import com.example.domain.FraudPattern
import com.example.domain.FusionWeights
import com.example.domain.HybridRiskEngine
import com.example.domain.RiskBucket
import com.example.domain.ScoredClaimResult
import com.example.domain.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class QueueFilter(val label: String) {
    ALL("All"),
    HIGH("HIGH ≥70"),
    MEDIUM("MED 40–70"),
    LOW("LOW <40"),
    PENDING("Pending"),
    CONFIRMED("Confirmed Fraud")
}

data class QueueMetrics(
    val totalClaims: Int = 0,
    val highRiskCount: Int = 0,
    val mediumRiskCount: Int = 0,
    val lowRiskCount: Int = 0,
    val pendingReviewCount: Int = 0,
    val fraudExposureInr: Double = 0.0,
    val confirmedFraudCount: Int = 0,
    val reviewedCount: Int = 0,
    val confirmationRatePct: Double = 0.0,
    val recallPct: Double = 0.0,
    val falsePositiveRatePct: Double = 0.0,
    val p95LatencyMs: Double = 0.0
)

data class LiveScorerDraft(
    val employeeId: String = "EMP-104",
    val employeeName: String = "Aarav Mehta",
    val department: String = "Sales",
    val grade: String = "L2",
    val approverName: String = "S. Krishnan",
    val vendorName: String = "Kestrel Logistics LLP",
    val category: ExpenseCategory = ExpenseCategory.TRAVEL,
    val amountText: String = "38500",
    val description: String = "Urgent flight & executive transfer",
    val isWeekendOrHoliday: Boolean = false,
    val submitLagDays: Int = 4,
    val hasReceipt: Boolean = false,
    val isGhostVendor: Boolean = true,
    val isSharedBankAccount: Boolean = false,
    val isFuzzyDuplicate: Boolean = false,
    val isCollusionPair: Boolean = false,
    val rolling30dCount: Int = 6
)

data class AuditUiState(
    val activeRole: UserRole = UserRole.FINANCE_MANAGER,
    val weights: FusionWeights = FusionWeights(),
    val queueFilter: QueueFilter = QueueFilter.ALL,
    val searchQuery: String = "",
    val selectedBlueprintPhase: BlueprintPhase? = null,
    val blueprintQuery: String = "",
    val driftSnapshot: DriftSnapshot = DriftSnapshot(
        psiScore = 0.11,
        ksStatistic = 0.048,
        ksPValue = 0.142,
        highFlagSharePct = 19.5,
        baselineHighFlagPct = 18.0,
        isDriftAlert = false,
        modelVersion = "expense_fraud_detector:v3.2 (Champion)",
        lastRetrainedLabel = "2026-11-28 • DVC v1.3"
    ),
    val scorerDraft: LiveScorerDraft = LiveScorerDraft(),
    val lastLiveScore: ScoredClaimResult? = null,
    val bannerMessage: String? = null
)

class AuditViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: AuditRepository

    init {
        val db = AuditDatabase.getInstance(application)
        repository = AuditRepository(db.auditDao())
        viewModelScope.launch {
            repository.ensureSeeded("expense_fraud_detector:v3.2")
        }
    }

    private val _uiState = MutableStateFlow(AuditUiState())
    val uiState: StateFlow<AuditUiState> = _uiState.asStateFlow()

    val allClaims: StateFlow<List<ClaimEntity>> = repository.claimsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = repository.auditLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deliverables: StateFlow<List<DeliverableEntity>> = repository.deliverablesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredClaims: StateFlow<List<ClaimEntity>> = combine(allClaims, _uiState) { claims, state ->
        val query = state.searchQuery.trim().lowercase()
        claims.filter { claim ->
            val matchesFilter = when (state.queueFilter) {
                QueueFilter.ALL -> true
                QueueFilter.HIGH -> claim.bucket == RiskBucket.HIGH
                QueueFilter.MEDIUM -> claim.bucket == RiskBucket.MEDIUM
                QueueFilter.LOW -> claim.bucket == RiskBucket.LOW
                QueueFilter.PENDING -> claim.verdict == AuditorVerdict.PENDING
                QueueFilter.CONFIRMED -> claim.verdict == AuditorVerdict.CONFIRMED_FRAUD
            }
            val matchesQuery = query.isEmpty() ||
                claim.claimId.lowercase().contains(query) ||
                claim.employeeName.lowercase().contains(query) ||
                claim.vendorName.lowercase().contains(query) ||
                claim.department.lowercase().contains(query) ||
                claim.category.displayName.lowercase().contains(query) ||
                claim.reason1.lowercase().contains(query)
            matchesFilter && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val queueMetrics: StateFlow<QueueMetrics> = allClaims.combine(_uiState) { claims, _ ->
        if (claims.isEmpty()) return@combine QueueMetrics()

        val high = claims.count { it.bucket == RiskBucket.HIGH }
        val med = claims.count { it.bucket == RiskBucket.MEDIUM }
        val low = claims.count { it.bucket == RiskBucket.LOW }
        val pending = claims.count { it.verdict == AuditorVerdict.PENDING }
        val confirmed = claims.count { it.verdict == AuditorVerdict.CONFIRMED_FRAUD }
        val fpManual = claims.count { it.verdict == AuditorVerdict.FALSE_POSITIVE }
        val reviewed = confirmed + fpManual

        val exposure = claims.filter { it.bucket == RiskBucket.HIGH || it.verdict == AuditorVerdict.CONFIRMED_FRAUD }
            .sumOf { it.amountInr }

        // Evaluate model Recall & FPR against injected ground truth
        val injectedFrauds = claims.filter { it.injectedPattern != FraudPattern.NONE }
        val caughtFrauds = injectedFrauds.count { it.riskScore >= 40.0 }
        val legitClaims = claims.filter { it.injectedPattern == FraudPattern.NONE }
        val falseAlarms = legitClaims.count { it.riskScore >= 70.0 }

        val recallPct = if (injectedFrauds.isNotEmpty()) {
            (caughtFrauds.toDouble() / injectedFrauds.size) * 100.0
        } else 88.0
        val fprPct = if (legitClaims.isNotEmpty()) {
            (falseAlarms.toDouble() / legitClaims.size) * 100.0
        } else 6.4

        val sortedLatencies = claims.map { it.scoringLatencyMs }.sorted()
        val p95Idx = ((sortedLatencies.size - 1) * 0.95).roundToInt().coerceIn(0, sortedLatencies.lastIndex)

        QueueMetrics(
            totalClaims = claims.size,
            highRiskCount = high,
            mediumRiskCount = med,
            lowRiskCount = low,
            pendingReviewCount = pending,
            fraudExposureInr = exposure,
            confirmedFraudCount = confirmed,
            reviewedCount = reviewed,
            confirmationRatePct = if (reviewed > 0) (confirmed.toDouble() / reviewed) * 100.0 else 75.0,
            recallPct = recallPct,
            falsePositiveRatePct = fprPct,
            p95LatencyMs = sortedLatencies[p95Idx]
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QueueMetrics())

    fun observeClaim(claimId: String): Flow<ClaimEntity?> = repository.observeClaim(claimId)

    fun setRole(role: UserRole) {
        _uiState.update {
            it.copy(
                activeRole = role,
                bannerMessage = "RBAC Role switched to ${role.displayName}"
            )
        }
        viewModelScope.launch {
            repository.logGovernanceEvent(
                role = role,
                action = "RBAC_ROLE_SWITCH",
                targetId = role.name,
                modelVersion = _uiState.value.driftSnapshot.modelVersion,
                payloadJson = """{"permissions":"${role.summary}"}"""
            )
        }
    }

    fun setQueueFilter(filter: QueueFilter) {
        _uiState.update { it.copy(queueFilter = filter) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun generateSyntheticBatch(count: Int = 20, fraudRate: Double = 0.25) {
        val state = _uiState.value
        if (!state.activeRole.canBatchScore) {
            _uiState.update {
                it.copy(bannerMessage = "RBAC Denied: ${state.activeRole.displayName} cannot run /v1/batch_predict.")
            }
            return
        }
        viewModelScope.launch {
            val inserted = repository.generateSyntheticBatch(
                count = count,
                fraudRate = fraudRate,
                role = state.activeRole,
                weights = state.weights,
                modelVersion = state.driftSnapshot.modelVersion
            )
            _uiState.update {
                it.copy(bannerMessage = "ETL + 6-Layer Batch scored $inserted synthetic claims.")
            }
        }
    }

    fun submitVerdict(claim: ClaimEntity, verdict: AuditorVerdict, note: String) {
        val state = _uiState.value
        viewModelScope.launch {
            repository.submitFeedback(
                claimId = claim.claimId,
                verdict = verdict,
                note = note.ifBlank { "Reviewed by ${state.activeRole.displayName}" },
                role = state.activeRole,
                modelVersion = state.driftSnapshot.modelVersion,
                riskScore = claim.riskScore
            )
            _uiState.update {
                it.copy(bannerMessage = "Logged ${verdict.label} for ${claim.claimId} to active learning store.")
            }
        }
    }

    fun updateLiveDraft(transform: (LiveScorerDraft) -> LiveScorerDraft) {
        _uiState.update {
            val updated = transform(it.scorerDraft)
            val preview = HybridRiskEngine.scoreClaim(draftToClaimInput(updated, "PREVIEW"), it.weights)
            it.copy(scorerDraft = updated, lastLiveScore = preview)
        }
    }

    fun loadPresetScenario(presetName: String) {
        val draft = when (presetName) {
            "Split Billing" -> LiveScorerDraft(
                employeeName = "Vikram Desai",
                department = "Sales",
                grade = "L3",
                vendorName = "IndiGo Corporate",
                category = ExpenseCategory.TRAVEL,
                amountText = "38900",
                description = "Split tranche #2 - Delhi-Mumbai charter",
                isWeekendOrHoliday = false,
                hasReceipt = true,
                isGhostVendor = false,
                isSharedBankAccount = false,
                isFuzzyDuplicate = false,
                isCollusionPair = false,
                rolling30dCount = 13
            )
            "Ghost + Bank" -> LiveScorerDraft(
                employeeName = "Rohan Kulkarni",
                department = "Marketing",
                grade = "L2",
                vendorName = "Apex Zenith Consultancy",
                category = ExpenseCategory.CLIENT_ENTERTAINMENT,
                amountText = "22000",
                description = "Advisory vendor payout",
                isWeekendOrHoliday = false,
                hasReceipt = false,
                isGhostVendor = true,
                isSharedBankAccount = true,
                isFuzzyDuplicate = false,
                isCollusionPair = false,
                rolling30dCount = 5
            )
            "Weekend Office" -> LiveScorerDraft(
                employeeName = "Sneha Iyer",
                department = "Operations",
                grade = "L1",
                vendorName = "Staples Office Hub",
                category = ExpenseCategory.OFFICE_SUPPLIES,
                amountText = "9000",
                description = "Sunday office stationery bulk order",
                isWeekendOrHoliday = true,
                hasReceipt = false,
                isGhostVendor = false,
                isSharedBankAccount = false,
                isFuzzyDuplicate = false,
                isCollusionPair = false,
                rolling30dCount = 4
            )
            "Duplicate + Collusion" -> LiveScorerDraft(
                employeeName = "Priya Nair",
                department = "Engineering",
                grade = "L3",
                vendorName = "Marriott Executive",
                category = ExpenseCategory.LODGING,
                amountText = "18500",
                description = "Re-submitted lodging folio +2 days",
                isWeekendOrHoliday = false,
                hasReceipt = true,
                isGhostVendor = false,
                isSharedBankAccount = false,
                isFuzzyDuplicate = true,
                isCollusionPair = true,
                rolling30dCount = 7
            )
            else -> LiveScorerDraft(
                employeeName = "Ananya Sharma",
                department = "Finance",
                grade = "L2",
                vendorName = "BlueTokai Catering",
                category = ExpenseCategory.MEALS,
                amountText = "1420",
                description = "Team working lunch invoice",
                isWeekendOrHoliday = false,
                hasReceipt = true,
                isGhostVendor = false,
                isSharedBankAccount = false,
                isFuzzyDuplicate = false,
                isCollusionPair = false,
                rolling30dCount = 3
            )
        }
        updateLiveDraft { draft }
    }

    fun scoreAndIngestLiveClaim() {
        val state = _uiState.value
        val nextId = "CLM-${10001 + allClaims.value.size}"
        val input = draftToClaimInput(state.scorerDraft, nextId)
        viewModelScope.launch {
            val result = repository.submitLiveClaim(
                input = input,
                weights = state.weights,
                role = state.activeRole,
                modelVersion = state.driftSnapshot.modelVersion
            )
            _uiState.update {
                it.copy(
                    lastLiveScore = result,
                    bannerMessage = "POST /v1/predict -> $nextId scored ${result.riskScore.roundToInt()} (${result.bucket.label}) in ${((result.scoringLatencyMs * 10).roundToInt() / 10.0)}ms"
                )
            }
        }
    }

    fun updateFusionWeights(newWeights: FusionWeights) {
        val state = _uiState.value
        if (!state.activeRole.canTuneWeightsAndRetrain) {
            _uiState.update {
                it.copy(bannerMessage = "RBAC Denied: Switch to ML Engineer or Admin to tune fusion YAML weights.")
            }
            return
        }
        _uiState.update { it.copy(weights = newWeights) }
        viewModelScope.launch {
            repository.rescoreAllClaims(
                weights = newWeights,
                role = state.activeRole,
                modelVersion = state.driftSnapshot.modelVersion
            )
            _uiState.update {
                it.copy(bannerMessage = "Fusion weights updated & all ${allClaims.value.size} claims re-scored.")
            }
        }
    }

    fun simulateDriftSpike() {
        _uiState.update { state ->
            state.copy(
                driftSnapshot = state.driftSnapshot.copy(
                    psiScore = 0.27,
                    ksStatistic = 0.164,
                    ksPValue = 0.002,
                    highFlagSharePct = 31.5,
                    isDriftAlert = true
                ),
                bannerMessage = "Alertmanager: PSI 0.27 > 0.20 threshold! CT Retraining recommended."
            )
        }
        viewModelScope.launch {
            repository.logGovernanceEvent(
                role = _uiState.value.activeRole,
                action = "DRIFT_ALERT_PSI",
                targetId = "evidently-monitor",
                modelVersion = _uiState.value.driftSnapshot.modelVersion,
                payloadJson = """{"psi":0.27,"ks_p":0.002,"high_flag_swing":"+75%"}"""
            )
        }
    }

    fun triggerContinuousRetrain() {
        val state = _uiState.value
        if (!state.activeRole.canTuneWeightsAndRetrain) {
            _uiState.update {
                it.copy(bannerMessage = "RBAC Denied: ML Engineer or Admin required to promote Challenger model.")
            }
            return
        }
        val nextVersion = "expense_fraud_detector:v3.3 (Champion)"
        _uiState.update {
            it.copy(
                driftSnapshot = it.driftSnapshot.copy(
                    psiScore = 0.08,
                    ksStatistic = 0.039,
                    ksPValue = 0.318,
                    highFlagSharePct = 18.8,
                    isDriftAlert = false,
                    modelVersion = nextVersion,
                    lastRetrainedLabel = "Just now • DVC CT-Run"
                ),
                bannerMessage = "CT Pipeline passed PR-AUC/Fairlearn gates -> Promoted $nextVersion via Canary."
            )
        }
        viewModelScope.launch {
            repository.logGovernanceEvent(
                role = state.activeRole,
                action = "MODEL_PROMOTED_CANARY",
                targetId = nextVersion,
                modelVersion = nextVersion,
                payloadJson = """{"gates":["PR-AUC+2.1%","Fairlearn-OK","p95<200ms"],"strategy":"shadow->canary10%->prod"}"""
            )
        }
    }

    fun setBlueprintPhase(phase: BlueprintPhase?) {
        _uiState.update { it.copy(selectedBlueprintPhase = phase) }
    }

    fun setBlueprintQuery(query: String) {
        _uiState.update { it.copy(blueprintQuery = query) }
    }

    fun toggleDeliverable(item: DeliverableEntity) {
        viewModelScope.launch {
            repository.toggleDeliverable(item.id, !item.isCompleted)
        }
    }

    private fun draftToClaimInput(draft: LiveScorerDraft, claimId: String): ClaimInput {
        val amount = draft.amountText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 1000.0
        return ClaimInput(
            claimId = claimId,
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
            rolling30dSumInr = amount * 2.1,
            injectedPattern = FraudPattern.NONE
        )
    }
}
