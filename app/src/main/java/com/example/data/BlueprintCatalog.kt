package com.example.data

import com.example.domain.FairnessGroupMetric
import com.example.domain.StatisticalTestResult

enum class BlueprintPhase(val label: String) {
    FOUNDATION("1. Business & ETL (1–3)"),
    ANALYSIS("2. EDA & Stats (4–6)"),
    DATAOPS("3. DVC, Feast & Quality (7–12)"),
    MODELING("4. Hybrid ML, XAI & Bias (13–16)"),
    MLOPS("5. MLflow, API & CI/CD (17–21)"),
    OPERATIONS("6. Monitor, Security & Env (22–32)")
}

data class BlueprintStage(
    val number: Int,
    val title: String,
    val phase: BlueprintPhase,
    val summary: String,
    val bullets: List<String>,
    val deliverable: String,
    val codeArtifactTitle: String? = null,
    val codeArtifact: String? = null
)

object BlueprintCatalog {

    val statisticalTests: List<StatisticalTestResult> = listOf(
        StatisticalTestResult(
            testName = "Shapiro-Wilk",
            businessQuestion = "Is claim amount normally distributed?",
            statisticLabel = "W = 0.742",
            pValueFormatted = "p < 0.0001",
            interpretation = "Strongly right-skewed -> apply log1p(amount) before linear/distance layers.",
            significantAfterBonferroni = true
        ),
        StatisticalTestResult(
            testName = "Chi-Square (χ²)",
            businessQuestion = "Is category/department associated with fraud?",
            statisticLabel = "χ² = 84.6, df = 5",
            pValueFormatted = "p = 1.2e-16",
            interpretation = "Travel & Client Entertainment show elevated fraud density vs Office Supplies.",
            significantAfterBonferroni = true
        ),
        StatisticalTestResult(
            testName = "One-Way ANOVA",
            businessQuestion = "Do mean amounts differ across grades/depts?",
            statisticLabel = "F = 41.3",
            pValueFormatted = "p < 0.0001",
            interpretation = "Grade L1–L4 caps must be stratified in feature normalization.",
            significantAfterBonferroni = true
        ),
        StatisticalTestResult(
            testName = "Levene F-Test",
            businessQuestion = "Is variance different for fraud vs legit claims?",
            statisticLabel = "F = 29.8",
            pValueFormatted = "p = 4.9e-08",
            interpretation = "Fraud claims exhibit wider dispersion; use Welch/non-parametric bounds.",
            significantAfterBonferroni = true
        ),
        StatisticalTestResult(
            testName = "Two-Sample Z-Test",
            businessQuestion = "Is mean fraud amount different from legit?",
            statisticLabel = "z = 11.4",
            pValueFormatted = "p < 0.0001",
            interpretation = "Confirmed fraud mean ₹19,420 vs ₹6,180 legit (+214%).",
            significantAfterBonferroni = true
        ),
        StatisticalTestResult(
            testName = "KS Test (Train vs OOT)",
            businessQuestion = "Has claim amount shifted over time?",
            statisticLabel = "D = 0.048",
            pValueFormatted = "p = 0.142",
            interpretation = "No significant covariate drift between Train (70%) and OOT Test (15%).",
            significantAfterBonferroni = false
        ),
        StatisticalTestResult(
            testName = "A/B Proportion Z-Test",
            businessQuestion = "Manual audit catch-rate vs model-assisted catch-rate?",
            statisticLabel = "z = 8.92",
            pValueFormatted = "p < 0.0001",
            interpretation = "Model-assisted triage raised catch-rate from 18.4% to 84.2% (Bonferroni α=0.0071).",
            significantAfterBonferroni = true
        )
    )

    val fairnessAudit: List<FairnessGroupMetric> = listOf(
        FairnessGroupMetric("Sales", "Department", 14200, 11.2, 6.8, 0.018),
        FairnessGroupMetric("Engineering", "Department", 11800, 8.9, 5.9, -0.005),
        FairnessGroupMetric("Marketing", "Department", 8400, 10.1, 6.4, 0.007),
        FairnessGroupMetric("Operations", "Department", 9100, 9.4, 6.1, 0.000),
        FairnessGroupMetric("Grade L1–L2", "Job Grade", 29500, 9.6, 6.2, -0.004),
        FairnessGroupMetric("Grade L3–L4", "Job Grade", 20500, 10.3, 6.5, 0.003)
    )

    val stages: List<BlueprintStage> = listOf(
        BlueprintStage(
            number = 1,
            title = "Business Foundation, POC, SLA & SOW",
            phase = BlueprintPhase.FOUNDATION,
            summary = "Expense lifecycle, 8 fraud typologies, policy rulebook, POC exit criteria (Recall ≥ 80%, FPR ≤ 15%), and SLA targets (<200ms p95).",
            bullets = listOf(
                "Lifecycle: Claim -> Submit -> Manager Approval -> Finance Audit -> Reimbursement.",
                "SLA: API p95 < 200ms, 100k batch < 15 min, 99.5% availability, Recall ≥ 80%, Monthly/Drift retrain, P1 < 1h.",
                "POC Scope: 6 categories, ~50k synthetic claims, batch + real-time API; out-of-scope ERP/OCR UI.",
                "SOW Roles: Data Engineer, ML Engineer, Auditor SME, DevOps + change-control."
            ),
            deliverable = "domain_knowledge.md, POC Charter, SLA Matrix & SOW"
        ),
        BlueprintStage(
            number = 2,
            title = "Data Collection & Synthetic ETL / ELT / ETLT",
            phase = BlueprintPhase.FOUNDATION,
            summary = "5 relational tables (claims, employees, vendors, approvers, policies) with 3–5% fraud injection across Bronze, Silver, and Gold layers.",
            bullets = listOf(
                "8 fraud signals: shifted duplicates, 1.5–3x inflation, round numbers, ghost vendors, <95% splits, collusion pairs, weekend office claims, shared bank accounts.",
                "Production Cloud: AWS S3 -> Glue Crawler -> Glue ETL -> Athena/Redshift (Airflow/Step Functions); Azure ADF -> ADLS -> Synapse.",
                "Idempotent monthly Parquet partitions with structured retries."
            ),
            deliverable = "generate_synthetic.py & Bronze/Silver/Gold ETL pipeline",
            codeArtifactTitle = "generate_synthetic.py",
            codeArtifact = """
import numpy as np, pandas as pd

def inject_fraud(df: pd.DataFrame, rate: float = 0.04, seed: int = 42) -> pd.DataFrame:
    rng = np.random.default_rng(seed)
    n = len(df)
    fraud_idx = rng.choice(df.index, size=int(n * rate), replace=False)
    patterns = ["dup_shifted", "inflated", "round_num", "ghost_vendor",
                "split_limit", "collusion", "weekend_office", "shared_bank"]
    df["is_fraud"] = 0
    df["fraud_pattern"] = "none"
    for i, idx in enumerate(fraud_idx):
        p = patterns[i % len(patterns)]
        df.loc[idx, ["is_fraud", "fraud_pattern"]] = [1, p]
        if p == "inflated":
            df.loc[idx, "amount"] *= rng.uniform(1.5, 3.0)
        elif p == "round_num":
            df.loc[idx, "amount"] = float(round(df.loc[idx, "amount"] / 1000) * 1000)
        elif p == "split_limit":
            df.loc[idx, "amount"] = df.loc[idx, "approval_limit"] * rng.uniform(0.955, 0.995)
    return df
            """.trimIndent()
        ),
        BlueprintStage(
            number = 3,
            title = "Data Preprocessing (Tabular, Text, Image OCR)",
            phase = BlueprintPhase.FOUNDATION,
            summary = "Preserve outliers as fraud signal, flag missing receipts explicitly, log1p(amount), target/one-hot encoding, and Text/pHash extension.",
            bullets = listOf(
                "Tabular: Flag missing receipts as binary feature; cap extreme values only for linear stability.",
                "Text: Clean description -> lowercase -> TF-IDF / sentence embeddings.",
                "Image Extension: OCR (Textract/Tesseract) + perceptual hash (pHash) for reused receipts.",
                "Audio: Explicitly not applicable."
            ),
            deliverable = "processed/*.parquet + reusable sklearn ColumnTransformer"
        ),
        BlueprintStage(
            number = 4,
            title = "Graphical Data Analysis (EDA)",
            phase = BlueprintPhase.ANALYSIS,
            summary = "Visual forensics across amount distributions, NetworkX vendor-employee clusters, and employee-approver collusion heatmaps.",
            bullets = listOf(
                "Histogram + log1p scale, category/grade boxplots, fraud vs legit lag & day-of-week plots.",
                "NetworkX bipartite graph isolating single-employee ghost vendor clusters.",
                "Employee-approver approval-rate heatmap + missingness & correlation matrices."
            ),
            deliverable = "01_eda.ipynb with written forensic insights"
        ),
        BlueprintStage(
            number = 5,
            title = "Statistical Data Analysis & Hypothesis Testing",
            phase = BlueprintPhase.ANALYSIS,
            summary = "Formal parametric/non-parametric validation with Bonferroni family-wise error correction.",
            bullets = listOf(
                "Shapiro-Wilk (skew check), Chi-square (dept/category association), ANOVA (grade caps).",
                "Levene F-test & Two-sample Z-test (fraud vs legit variance & mean), KS test (drift).",
                "A/B Two-Proportion Z-Test comparing manual vs model-assisted audit catch-rate."
            ),
            deliverable = "02_statistical_tests.ipynb with p-values & interpretations"
        ),
        BlueprintStage(
            number = 6,
            title = "Point-in-Time Feature Engineering",
            phase = BlueprintPhase.ANALYSIS,
            summary = "Amount z-scores, rolling 7/30/90d velocity, RapidFuzz duplicates, vendor graph concentration, and strict leakage prevention.",
            bullets = listOf(
                "Amount: z-score per (emp, cat) and (grade, cat), just_below_limit (>0.95), round-number flag.",
                "Duplicate: Exact hash count + RapidFuzz similarity (±3 days, ±2% amount).",
                "Vendor & Graph: distinct employees, vendor age, spend share, shared bank flag.",
                "Leakage Rule: Every rolling window uses strictly past claim timestamps."
            ),
            deliverable = "Point-in-time feature pipeline"
        ),
        BlueprintStage(
            number = 7,
            title = "Data Version Control (DVC)",
            phase = BlueprintPhase.DATAOPS,
            summary = "Reproducible DAG pipelines backed by S3 remote storage and Git-tagged data/model releases.",
            bullets = listOf(
                "Track data/raw, data/processed, data/features with S3 remote.",
                "DAG stages: generate -> etl -> validate -> features -> split -> train -> evaluate.",
                "Link code, data, and models via Git tags (e.g., v1.0-data-v3)."
            ),
            deliverable = "dvc.yaml + .dvc/config + metrics tracking",
            codeArtifactTitle = "dvc.yaml",
            codeArtifact = """
stages:
  generate:
    cmd: python src/data/generate_synthetic.py --rows 50000 --fraud-rate 0.04
    outs: [data/raw/]
  etl:
    cmd: python src/data/etl_pipeline.py
    deps: [data/raw/, src/data/etl_pipeline.py]
    outs: [data/processed/]
  validate:
    cmd: python src/quality/pandera_gate.py
    deps: [data/processed/]
  features:
    cmd: python src/features/build_features.py
    deps: [data/processed/]
    outs: [data/features/]
  train:
    cmd: python src/models/train_hybrid.py
    deps: [data/features/, configs/model.yaml]
    metrics: [reports/metrics.json]
            """.trimIndent()
        ),
        BlueprintStage(
            number = 8,
            title = "Feature Store (Feast)",
            phase = BlueprintPhase.DATAOPS,
            summary = "Eliminate training-serving skew with unified offline Parquet/Redshift and online Redis/SQLite feature views.",
            bullets = listOf(
                "Entities: employee_id, vendor_id, approver_id.",
                "Feature Views: employee_behaviour_fv, vendor_risk_fv, approver_stats_fv.",
                "CLI: feast apply && feast materialize-incremental."
            ),
            deliverable = "feature_repo/ with online & offline parity",
            codeArtifactTitle = "feature_repo/features.py",
            codeArtifact = """
from datetime import timedelta
from feast import Entity, FeatureView, Field, FileSource
from feast.types import Float32, Int64

employee = Entity(name="employee_id", join_keys=["employee_id"])
vendor = Entity(name="vendor_id", join_keys=["vendor_id"])

emp_stats_source = FileSource(path="data/features/emp_stats.parquet", timestamp_field="event_ts")

employee_behaviour_fv = FeatureView(
    name="employee_behaviour",
    entities=[employee],
    ttl=timedelta(days=90),
    schema=[
        Field(name="rolling_30d_count", dtype=Int64),
        Field(name="rolling_30d_sum", dtype=Float32),
        Field(name="emp_cat_median", dtype=Float32),
    ],
    online=True,
    source=emp_stats_source,
)
            """.trimIndent()
        ),
        BlueprintStage(
            number = 9,
            title = "Leakage-Free Time-Based Data Splitting",
            phase = BlueprintPhase.DATAOPS,
            summary = "70% oldest Train / 15% Validation / 15% newest locked Test; keep duplicate clusters atomic; balance train only.",
            bullets = listOf(
                "Chronological split mimics production forecasting of future claims.",
                "Group split ensures duplicate claim pairs never span train and test.",
                "Imbalance handled via scale_pos_weight / SMOTE strictly inside Train."
            ),
            deliverable = "train/val/test Parquet splits + locked holdout"
        ),
        BlueprintStage(
            number = 10,
            title = "Automated Data Quality Gate",
            phase = BlueprintPhase.DATAOPS,
            summary = "Pandera / Great Expectations schema, domain constraints, referential integrity, and bad-record quarantine.",
            bullets = listOf(
                "Checks: claim_id unique, amount > 0, valid category, submit_date >= claim_date.",
                "Referential check: every employee_id & vendor_id exists in master tables.",
                "Pipeline gate halts run on failure, outputs HTML report & quarantine table."
            ),
            deliverable = "Pandera/GE suite + HTML report + quarantine table"
        ),
        BlueprintStage(
            number = 11,
            title = "Data Cataloging, Lineage & PII Masking",
            phase = BlueprintPhase.DATAOPS,
            summary = "Column-level dictionary, Glue/DataHub lineage (source -> bronze -> silver -> gold -> model), and SHA-256 PII masking.",
            bullets = listOf(
                "Every column tagged with type, owner, PII boolean, and sensitivity tier.",
                "Mask/hash employee name and bank account before ML feature export."
            ),
            deliverable = "Data Dictionary + PII Masking Transformer"
        ),
        BlueprintStage(
            number = 12,
            title = "Automated Labeling (Weak Supervision + Active Learning)",
            phase = BlueprintPhase.DATAOPS,
            summary = "Snorkel-style labeling functions for pseudo-labels + uncertainty sampling (100–200 claims) for auditor review.",
            bullets = listOf(
                "Labeling functions encode policy thresholds & vendor graph heuristics.",
                "Tracks label_source (rule / auditor / model) and label_confidence."
            ),
            deliverable = "Labeling function suite + active learning queue"
        ),
        BlueprintStage(
            number = 13,
            title = "6-Layer Hybrid ML Architecture",
            phase = BlueprintPhase.MODELING,
            summary = "Rules + Duplicates + Vendor Graph + Isolation Forest + XGBoost fused via configurable YAML weights.",
            bullets = listOf(
                "Formula: 100 × (0.15·rule + 0.20·dup + 0.15·vendor + 0.20·anomaly + 0.30·prob).",
                "Buckets: LOW < 40, MEDIUM 40–70, HIGH ≥ 70.",
                "Metrics (never accuracy): PR-AUC, Recall@top-k%, FPR, fraud ₹ caught vs auditor hours."
            ),
            deliverable = "6-layer hybrid scoring engine + YAML config",
            codeArtifactTitle = "hybrid_scorer.py",
            codeArtifact = """
def compute_risk_score(layers: dict, weights: dict) -> tuple[float, str]:
    score = 100.0 * (
        weights["rule"] * layers["rule_score"]
        + weights["dup"] * layers["dup_score"]
        + weights["vendor"] * layers["vendor_score"]
        + weights["anomaly"] * layers["anomaly_score"]
        + weights["prob"] * layers["fraud_prob"]
    )
    bucket = "HIGH" if score >= 70 else ("MEDIUM" if score >= 40 else "LOW")
    return round(score, 2), bucket
            """.trimIndent()
        ),
        BlueprintStage(
            number = 14,
            title = "Optuna Hyperparameter & Cost Tuning",
            phase = BlueprintPhase.MODELING,
            summary = "TPE sampler with pruning optimizing PR-AUC on time-series CV; decision threshold tuned to business cost.",
            bullets = listOf(
                "Tunes XGBoost (max_depth, lr, scale_pos_weight), Isolation Forest, and fusion weights.",
                "Logs every Optuna trial directly to MLflow."
            ),
            deliverable = "Optuna tuning study + cost-optimal threshold"
        ),
        BlueprintStage(
            number = 15,
            title = "Explainability (SHAP, LIME & Top-3 Reasons)",
            phase = BlueprintPhase.MODELING,
            summary = "Global/local SHAP waterfall explanations translated into plain-English Top-3 'why flagged' reasons on every API response.",
            bullets = listOf(
                "Auditors reject black-box scores—every prediction returns Top-3 actionable reasons.",
                "LIME cross-check + Partial Dependence Plots (PDP) for key numeric drivers."
            ),
            deliverable = "SHAP reason generator + waterfall visualizer"
        ),
        BlueprintStage(
            number = 16,
            title = "Bias & Fairness Audit (Fairlearn / AIF360)",
            phase = BlueprintPhase.MODELING,
            summary = "Evaluate flag rate, FPR parity, and equal opportunity across department, grade, location, and gender; mitigate proxy features.",
            bullets = listOf(
                "Detects proxy bias (e.g., regional office acting as sensitive proxy).",
                "Mitigates via group threshold calibration, reweighting, or proxy removal.",
                "Documented in Model Card to prevent HR & legal exposure."
            ),
            deliverable = "Fairness audit report + Model Card section"
        ),
        BlueprintStage(
            number = 17,
            title = "MLflow Experiment Tracking",
            phase = BlueprintPhase.MLOPS,
            summary = "PostgreSQL backend + S3 artifact store logging params, PR curves, SHAP plots, DVC hash, and Git SHA.",
            bullets = listOf(
                "Experiments: expense_fraud/xgb, expense_fraud/iforest.",
                "Autologging enabled for sklearn & XGBoost."
            ),
            deliverable = "MLflow tracking server + experiment logs"
        ),
        BlueprintStage(
            number = 18,
            title = "Model Registry & Promotion Gates",
            phase = BlueprintPhase.MLOPS,
            summary = "Register expense_fraud_detector with champion/challenger aliases, signature validation, and 1-click rollback.",
            bullets = listOf(
                "Promotion Gates: Beats PR-AUC, passes Fairlearn check, p95 < 200ms, human reviewer sign-off."
            ),
            deliverable = "Registered Model with signature & rollback plan"
        ),
        BlueprintStage(
            number = 19,
            title = "FastAPI Service & AWS ECS Deployment",
            phase = BlueprintPhase.MLOPS,
            summary = "Versioned /v1/ API dockerized with non-root multi-stage build on ECS Fargate behind ALB + ACM HTTPS.",
            bullets = listOf(
                "Endpoints: POST /v1/predict, /v1/batch_predict, /v1/feedback, GET /health, /metrics, /model_info.",
                "Local stack: docker-compose with API, MLflow, Prometheus, Grafana."
            ),
            deliverable = "FastAPI app + Dockerfile + docker-compose.yml",
            codeArtifactTitle = "app/main.py (FastAPI /v1/predict)",
            codeArtifact = """
from fastapi import FastAPI, Depends
from pydantic import BaseModel

app = FastAPI(title="AuditGuard Fraud API", version="1.0.0")

class ClaimPayload(BaseModel):
    claim_id: str
    employee_id: str
    vendor_id: str
    category: str
    amount_inr: float

@app.post("/v1/predict")
def predict_claim(payload: ClaimPayload, user=Depends(require_role("AUDITOR"))):
    # Fetch Feast online features -> run 6-layer scorer -> SHAP top-3 -> audit log
    return {"claim_id": payload.claim_id, "risk_score": 84.2, "bucket": "HIGH"}
            """.trimIndent()
        ),
        BlueprintStage(
            number = 20,
            title = "CI/CD & Continuous Training (GitHub Actions)",
            phase = BlueprintPhase.MLOPS,
            summary = "Lint -> pytest -> data validation -> model smoke -> Bandit/Trivy -> Docker -> ECR -> Blue-Green/Canary deploy.",
            bullets = listOf(
                "Branches: dev -> qa -> main (manual approval gate for prod).",
                "Separate CT workflow triggered monthly or on PSI drift alert."
            ),
            deliverable = ".github/workflows/ci_cd.yml & ct_retrain.yml",
            codeArtifactTitle = ".github/workflows/ci_cd.yml",
            codeArtifact = """
name: AuditGuard CI-CD
on: [push]
jobs:
  verify-and-deploy:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - run: flake8 src && black --check src && pytest tests/
      - run: bandit -r src/ && docker build -t auditguard:latest .
      - run: trivy image --exit-code 1 auditguard:latest
            """.trimIndent()
        ),
        BlueprintStage(
            number = 21,
            title = "Role-Based Access Control (RBAC)",
            phase = BlueprintPhase.MLOPS,
            summary = "OAuth2/JWT role enforcement (Auditor, Finance Manager, ML Engineer, Admin) + least-privilege AWS IAM + S3 SSE-KMS.",
            bullets = listOf(
                "Employees have zero API access; Auditors cannot alter weights or registry.",
                "Secrets stored in AWS Secrets Manager / Vault; optional OPA policy-as-code."
            ),
            deliverable = "RBAC dependency matrix + IAM policies"
        ),
        BlueprintStage(
            number = 22,
            title = "Real-Time Monitoring (Prometheus & Grafana)",
            phase = BlueprintPhase.OPERATIONS,
            summary = "Track request rate, p50/p95/p99 latency, error rate, HIGH-flag share, feature nulls, and Slack Alertmanager rules.",
            bullets = listOf(
                "Dashboards: System Health, Model Behaviour, Business KPIs.",
                "Alerts: p95 > 200ms, error > 1%, HIGH-flag swing > ±50%."
            ),
            deliverable = "Prometheus metrics + Grafana JSON dashboards"
        ),
        BlueprintStage(
            number = 23,
            title = "Model Performance Tracking (Evidently AI)",
            phase = BlueprintPhase.OPERATIONS,
            summary = "Scheduled daily/weekly Evidently reports tracking delayed ground-truth PR-AUC alongside real-time proxy flag rates.",
            bullets = listOf(
                "Champion-vs-challenger shadow evaluation on live claims."
            ),
            deliverable = "Evidently AI reporting pipeline"
        ),
        BlueprintStage(
            number = 24,
            title = "Automated Drift Detection & Remediation",
            phase = BlueprintPhase.OPERATIONS,
            summary = "Detect Data (PSI/KS), Feature, and Concept drift; trigger automated sliding-window retraining when PSI > 0.20.",
            bullets = listOf(
                "Data Drift -> verify ETL source & retrain; Feature Drift -> recalibrate; Concept Drift -> add new fraud rules/labels."
            ),
            deliverable = "Drift monitor + CT webhook trigger"
        ),
        BlueprintStage(
            number = 25,
            title = "Auditor Feedback Loop & Sampling Bias Guard",
            phase = BlueprintPhase.OPERATIONS,
            summary = "Capture confirmed_fraud / false_positive / needs_info via /feedback + random unflagged sampling to prevent selection bias.",
            bullets = listOf(
                "Stores claim_id, auditor_id, timestamp, reason into labels table -> feeds Stage 12 active learning."
            ),
            deliverable = "/v1/feedback store + unbiased random audit sampler"
        ),
        BlueprintStage(
            number = 26,
            title = "Automated Model Retraining",
            phase = BlueprintPhase.OPERATIONS,
            summary = "Scheduled monthly or drift-triggered pipeline using a rolling window + upweighted recent labels via DVC & MLflow.",
            bullets = listOf(
                "Steps: pull new data -> Pandera gate -> Feast features -> train -> evaluate vs champion -> register challenger."
            ),
            deliverable = "Automated CT retraining DAG"
        ),
        BlueprintStage(
            number = 27,
            title = "Safe Model Updating (Shadow -> Canary -> Rollout)",
            phase = BlueprintPhase.OPERATIONS,
            summary = "Promote challenger only after passing PR-AUC, fairness, latency, and locked holdout checks; rules/weights hot-reloaded via YAML.",
            bullets = listOf(
                "Rollout: Shadow 0% impact -> Canary 10% -> Full 100% with documented rollback."
            ),
            deliverable = "Canary deployment config & rollback runbook"
        ),
        BlueprintStage(
            number = 28,
            title = "Model Governance & Human-in-the-Loop Policy",
            phase = BlueprintPhase.OPERATIONS,
            summary = "Development -> Validation -> Approved -> Production -> Monitoring -> Retired; quarterly reviews; model flags, humans decide.",
            bullets = listOf(
                "Zero automatic employee penalties; independent validator + compliance sign-off required."
            ),
            deliverable = "Model Card, Data Sheet & Governance Inventory"
        ),
        BlueprintStage(
            number = 29,
            title = "Immutable Structured Audit Logging",
            phase = BlueprintPhase.OPERATIONS,
            summary = "Append-only JSON logs with correlation IDs to CloudWatch & S3 Object Lock (7-year retention) for full decision replay.",
            bullets = listOf(
                "Captures every prediction, feedback verdict, login, promotion, and YAML config change."
            ),
            deliverable = "Structured JSON logger + 7-year S3 Object Lock policy"
        ),
        BlueprintStage(
            number = 30,
            title = "Business KPI & ROI Dashboard",
            phase = BlueprintPhase.OPERATIONS,
            summary = "Map ML metrics to executive ROI: Fraud ₹ caught, auditor hours saved, leakage reduction %, and confirmation trust.",
            bullets = listOf(
                "Month-over-month recovery trend & net ROI (fraud savings minus platform cost)."
            ),
            deliverable = "Executive KPI & ROI dashboard"
        ),
        BlueprintStage(
            number = 31,
            title = "Adversarial & Model Security Threat Matrix",
            phase = BlueprintPhase.OPERATIONS,
            summary = "Defend against limit-evasion, label poisoning, model inversion, PII leakage, supply-chain CVEs, and API abuse.",
            bullets = listOf(
                "Mitigations: randomized threshold jitter, auditor auth + outlier label checks, rate limits, WAF, Trivy."
            ),
            deliverable = "Threat Model & Security Hardening Checklist"
        ),
        BlueprintStage(
            number = 32,
            title = "Multi-Environment Pipeline (Dev / QA / Prod)",
            phase = BlueprintPhase.OPERATIONS,
            summary = "Isolated AWS accounts/VPCs, Terraform IaC, separate MLflow registries, and strict dev-never-touches-prod data isolation.",
            bullets = listOf(
                "Configs: configs/dev.yaml, qa.yaml, prod.yaml.",
                "Prod requires manual approval + HA multi-AZ ECS/EKS."
            ),
            deliverable = "Terraform IaC + configs/{dev,qa,prod}.yaml",
            codeArtifactTitle = "configs/prod.yaml",
            codeArtifact = """
environment: prod
model_name: expense_fraud_detector
champion_alias: champion
fusion_weights:
  rule: 0.15
  dup: 0.20
  vendor: 0.15
  anomaly: 0.20
  prob: 0.30
thresholds:
  medium: 40.0
  high: 70.0
drift:
  psi_alert_threshold: 0.20
  retrain_cron: "0 2 1 * *"
            """.trimIndent()
        )
    )
}
