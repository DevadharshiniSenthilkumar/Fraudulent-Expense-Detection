package com.example.data

import com.example.domain.AuditorVerdict
import com.example.domain.ClaimInput
import com.example.domain.FusionWeights
import com.example.domain.HybridRiskEngine
import com.example.domain.ScoredClaimResult
import com.example.domain.SyntheticDataGenerator
import com.example.domain.UserRole
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import kotlin.math.roundToInt

class AuditRepository(private val dao: AuditDao) {

    val claimsFlow: Flow<List<ClaimEntity>> = dao.observeAllClaims()
    val auditLogsFlow: Flow<List<AuditLogEntity>> = dao.observeAuditLogs()
    val deliverablesFlow: Flow<List<DeliverableEntity>> = dao.observeDeliverables()

    fun observeClaim(claimId: String): Flow<ClaimEntity?> = dao.observeClaimById(claimId)

    suspend fun ensureSeeded(modelVersion: String) {
        if (dao.getClaimCount() == 0) {
            val initialInputs = SyntheticDataGenerator.generateBatch(
                count = 40,
                startIndex = 1,
                fraudRate = 0.25,
                seed = 20261201L
            )
            val scoredEntities = initialInputs.mapIndexed { idx, input ->
                val scored = HybridRiskEngine.scoreClaim(input, FusionWeights())
                val verdict = when {
                    idx < 3 && scored.riskScore >= 70.0 -> AuditorVerdict.CONFIRMED_FRAUD
                    idx == 5 && scored.riskScore >= 40.0 -> AuditorVerdict.FALSE_POSITIVE
                    else -> AuditorVerdict.PENDING
                }
                toEntity(input, scored, verdict, if (verdict != AuditorVerdict.PENDING) "Initial POC calibration review" else "")
            }
            dao.insertClaims(scoredEntities)
            dao.insertAuditLog(
                AuditLogEntity(
                    correlationId = "COR-${UUID.randomUUID().toString().take(8).uppercase()}",
                    actorRole = UserRole.ML_ENGINEER.displayName,
                    action = "BATCH_SEED_ETL_GOLD",
                    claimId = "BATCH-40",
                    modelVersion = modelVersion,
                    riskScore = null,
                    payloadJson = """{"stage":"Stage 2->13","records":40,"fraud_rate":0.25,"pipeline":"bronze->silver->gold"}"""
                )
            )
        }

        if (dao.getDeliverableCount() == 0) {
            dao.insertDeliverables(defaultDeliverables())
        }
    }

    suspend fun generateSyntheticBatch(
        count: Int,
        fraudRate: Double,
        role: UserRole,
        weights: FusionWeights,
        modelVersion: String
    ): Int {
        val currentCount = dao.getClaimCount()
        val inputs = SyntheticDataGenerator.generateBatch(
            count = count,
            startIndex = currentCount + 1,
            fraudRate = fraudRate
        )
        val entities = inputs.map { input ->
            val scored = HybridRiskEngine.scoreClaim(input, weights)
            toEntity(input, scored)
        }
        dao.insertClaims(entities)
        dao.insertAuditLog(
            AuditLogEntity(
                correlationId = "COR-${UUID.randomUUID().toString().take(8).uppercase()}",
                actorRole = role.displayName,
                action = "POST /v1/batch_predict",
                claimId = "BATCH-${entities.size}",
                modelVersion = modelVersion,
                riskScore = entities.maxOfOrNull { it.riskScore },
                payloadJson = """{"count":${entities.size},"injected_fraud_rate":$fraudRate,"high_risk":${entities.count { it.riskScore >= 70.0 }}}"""
            )
        )
        return entities.size
    }

    suspend fun submitLiveClaim(
        input: ClaimInput,
        weights: FusionWeights,
        role: UserRole,
        modelVersion: String
    ): ScoredClaimResult {
        val scored = HybridRiskEngine.scoreClaim(input, weights)
        val entity = toEntity(input, scored)
        dao.insertClaim(entity)
        dao.insertAuditLog(
            AuditLogEntity(
                correlationId = "COR-${UUID.randomUUID().toString().take(8).uppercase()}",
                actorRole = role.displayName,
                action = "POST /v1/predict",
                claimId = input.claimId,
                modelVersion = modelVersion,
                riskScore = scored.riskScore,
                payloadJson = """{"bucket":"${scored.bucket.label}","latency_ms":${(scored.scoringLatencyMs * 10).roundToInt() / 10.0},"top_reason":"${scored.topReasons.firstOrNull().orEmpty()}"}"""
            )
        )
        return scored
    }

    suspend fun submitFeedback(
        claimId: String,
        verdict: AuditorVerdict,
        note: String,
        role: UserRole,
        modelVersion: String,
        riskScore: Double
    ) {
        dao.updateVerdict(claimId, verdict.name, note, role.displayName)
        dao.insertAuditLog(
            AuditLogEntity(
                correlationId = "COR-${UUID.randomUUID().toString().take(8).uppercase()}",
                actorRole = role.displayName,
                action = "POST /v1/feedback",
                claimId = claimId,
                modelVersion = modelVersion,
                riskScore = riskScore,
                payloadJson = """{"verdict":"${verdict.apiValue}","note":"${note.replace("\"", "'")}","active_learning":true}"""
            )
        )
    }

    suspend fun rescoreAllClaims(
        weights: FusionWeights,
        role: UserRole,
        modelVersion: String
    ) {
        val existing = dao.getAllClaimsOnce()
        val updated = existing.map { old ->
            val scored = HybridRiskEngine.scoreClaim(old.toClaimInput(), weights)
            toEntity(
                input = old.toClaimInput(),
                scored = scored,
                verdict = old.verdict,
                note = old.auditorNote,
                reviewedByRole = old.reviewedByRole,
                createdAtMs = old.createdAtMs
            )
        }
        dao.insertClaims(updated)
        val nw = weights.normalized()
        dao.insertAuditLog(
            AuditLogEntity(
                correlationId = "COR-${UUID.randomUUID().toString().take(8).uppercase()}",
                actorRole = role.displayName,
                action = "CONFIG_WEIGHTS_UPDATED",
                claimId = "ALL-${updated.size}",
                modelVersion = modelVersion,
                riskScore = null,
                payloadJson = """{"w_rule":${r2(nw.ruleWeight)},"w_dup":${r2(nw.dupWeight)},"w_vendor":${r2(nw.vendorWeight)},"w_anom":${r2(nw.anomalyWeight)},"w_xgb":${r2(nw.supervisedWeight)}}"""
            )
        )
    }

    suspend fun logGovernanceEvent(
        role: UserRole,
        action: String,
        targetId: String,
        modelVersion: String,
        payloadJson: String
    ) {
        dao.insertAuditLog(
            AuditLogEntity(
                correlationId = "COR-${UUID.randomUUID().toString().take(8).uppercase()}",
                actorRole = role.displayName,
                action = action,
                claimId = targetId,
                modelVersion = modelVersion,
                riskScore = null,
                payloadJson = payloadJson
            )
        )
    }

    suspend fun toggleDeliverable(id: Int, completed: Boolean) {
        dao.updateDeliverableStatus(id, completed)
    }

    private fun toEntity(
        input: ClaimInput,
        scored: ScoredClaimResult,
        verdict: AuditorVerdict = AuditorVerdict.PENDING,
        note: String = "",
        reviewedByRole: String = "",
        createdAtMs: Long = System.currentTimeMillis()
    ): ClaimEntity = ClaimEntity(
        claimId = input.claimId,
        employeeId = input.employeeId,
        employeeName = input.employeeName,
        department = input.department,
        grade = input.grade,
        approverId = input.approverId,
        approverName = input.approverName,
        vendorId = input.vendorId,
        vendorName = input.vendorName,
        categoryName = input.category.name,
        amountInr = input.amountInr,
        description = input.description,
        claimDateLabel = input.claimDateLabel,
        isWeekendOrHoliday = input.isWeekendOrHoliday,
        submitLagDays = input.submitLagDays,
        hasReceipt = input.hasReceipt,
        vendorDistinctEmployees = input.vendorDistinctEmployees,
        vendorAgeDays = input.vendorAgeDays,
        vendorEmployeeSpendShare = input.vendorEmployeeSpendShare,
        sharedBankAccountFlag = input.sharedBankAccountFlag,
        pairApprovalCount = input.pairApprovalCount,
        approverApprovalRate = input.approverApprovalRate,
        hasFuzzyDuplicateMatch = input.hasFuzzyDuplicateMatch,
        exactHashMatchCount = input.exactHashMatchCount,
        rolling30dClaimCount = input.rolling30dClaimCount,
        rolling30dSumInr = input.rolling30dSumInr,
        injectedPatternName = input.injectedPattern.name,
        ruleScore = scored.breakdown.ruleScore,
        dupScore = scored.breakdown.dupScore,
        vendorScore = scored.breakdown.vendorScore,
        anomalyScore = scored.breakdown.anomalyScore,
        fraudProb = scored.breakdown.fraudProb,
        riskScore = scored.riskScore,
        riskBucketName = scored.bucket.name,
        reason1 = scored.topReasons.getOrElse(0) { "" },
        reason2 = scored.topReasons.getOrElse(1) { "" },
        reason3 = scored.topReasons.getOrElse(2) { "" },
        ratioToMedian = scored.ratioToCategoryMedian,
        limitUtilization = scored.limitUtilization,
        amountZScore = scored.amountZScore,
        scoringLatencyMs = scored.scoringLatencyMs,
        verdictName = verdict.name,
        auditorNote = note,
        reviewedByRole = reviewedByRole,
        createdAtMs = createdAtMs
    )

    private fun r2(v: Double): Double = (v * 100.0).roundToInt() / 100.0

    private fun defaultDeliverables(): List<DeliverableEntity> = listOf(
        DeliverableEntity(1, "Docs & Governance Suite", "Stages 1, 16, 28", "Problem statement, POC, SLA, SOW, Model Card, Data Dictionary, Runbook", true),
        DeliverableEntity(2, "Data & Feature Pipelines", "Stages 2–3, 7–11", "generate_synthetic.py, Bronze/Silver/Gold ETL, Pandera quality gate, DVC + Feast", true),
        DeliverableEntity(3, "EDA & Statistical Notebooks", "Stages 4–5", "01_eda.ipynb (NetworkX, heatmaps) & 02_statistical_tests.ipynb (Bonferroni)", true),
        DeliverableEntity(4, "6-Layer Hybrid Models", "Stages 12–16", "Rules, Dup, Vendor Graph, Isolation Forest, XGBoost + Optuna + SHAP + Fairlearn", true),
        DeliverableEntity(5, "MLOps & Feedback Loop", "Stages 17–18, 25–27", "MLflow PostgreSQL/S3 registry, active learning, shadow -> canary rollout", false),
        DeliverableEntity(6, "Deployment & CI/CD", "Stages 19–20, 32", "FastAPI /v1/predict, multi-stage Dockerfile, GitHub Actions, Terraform multi-env", false),
        DeliverableEntity(7, "Monitoring & Drift Alerts", "Stages 22–24, 30", "Prometheus/Grafana dashboards, Evidently AI PSI > 0.2 drift trigger, ROI KPIs", false),
        DeliverableEntity(8, "Security & Audit Compliance", "Stages 21, 29, 31", "OAuth2/JWT RBAC, Vault/Secrets Manager, immutable JSON logs, threat model", false),
        DeliverableEntity(9, "End-to-End Walkthrough Demo", "All Stages", "Raw claim -> 6-layer score -> Top-3 reasons -> auditor verdict -> drift retrain", true)
    )
}
