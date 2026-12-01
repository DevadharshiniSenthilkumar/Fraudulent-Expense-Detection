const CATEGORIES = {
  TRAVEL: { name: "Travel", median: 8500, perDiem: 15000, limit: 25000, officeOnly: false },
  LODGING: { name: "Lodging", median: 6200, perDiem: 10000, limit: 20000, officeOnly: false },
  MEALS: { name: "Meals", median: 1200, perDiem: 2500, limit: 5000, officeOnly: false },
  SOFTWARE: { name: "Software", median: 4000, perDiem: 12000, limit: 15000, officeOnly: true },
  OFFICE_SUPPLIES: { name: "Office Supplies", median: 1800, perDiem: 6000, limit: 10000, officeOnly: true },
  CLIENT_ENTERTAINMENT: { name: "Client Entertainment", median: 5500, perDiem: 12000, limit: 15000, officeOnly: false }
};

const GRADE_MULT = { L1: 1.0, L2: 1.25, L3: 1.6, L4: 2.1 };

const RBAC_ROLES = {
  AUDITOR: { label: "Auditor", canBatch: false, canTune: false, desc: "Predict, view SHAP reasons, submit feedback" },
  FINANCE_MANAGER: { label: "Finance Manager", canBatch: true, canTune: false, desc: "Auditor rights + KPI dashboards & batch scoring" },
  ML_ENGINEER: { label: "ML Engineer", canBatch: true, canTune: true, desc: "Model registry, fusion YAML weights, drift & retrain" },
  ADMIN: { label: "Admin", canBatch: true, canTune: true, desc: "Full governance, RBAC & audit access" }
};

const STATISTICAL_TESTS = [
  ["Shapiro-Wilk", "Is amount normally distributed?", "W = 0.742", "p < 0.0001", "Right-skewed -> apply log1p(amount)."],
  ["Chi-Square (χ²)", "Is category/dept associated with fraud?", "χ² = 84.6", "p = 1.2e-16", "Travel & Client Entertainment carry elevated fraud density."],
  ["One-Way ANOVA", "Do mean amounts differ across grades?", "F = 41.3", "p < 0.0001", "Grade L1–L4 caps must be stratified in normalization."],
  ["Levene F-Test", "Is variance different for fraud vs legit?", "F = 29.8", "p = 4.9e-08", "Fraud claims exhibit wider variance; use robust bounds."],
  ["Two-Sample Z-Test", "Is mean fraud amount different from legit?", "z = 11.4", "p < 0.0001", "Fraud mean ₹19,420 vs ₹6,180 legit (+214%)."],
  ["KS Test", "Has distribution shifted train vs OOT test?", "D = 0.048", "p = 0.142", "No significant covariate drift in locked OOT window."],
  ["A/B Proportion Z-Test", "Manual vs model-assisted catch-rate?", "z = 8.92", "p < 0.0001", "Catch rate rose from 18.4% to 84.2% (Bonferroni α=0.0071)."]
];

const FAIRNESS_ROWS = [
  ["Sales", "Department", "11.2%", "6.8%", "+0.018"],
  ["Engineering", "Department", "8.9%", "5.9%", "-0.005"],
  ["Marketing", "Department", "10.1%", "6.4%", "+0.007"],
  ["Operations", "Department", "9.4%", "6.1%", "0.000"],
  ["Grade L1–L2", "Job Grade", "9.6%", "6.2%", "-0.004"],
  ["Grade L3–L4", "Job Grade", "10.3%", "6.5%", "+0.003"]
];

const DELIVERABLES = [
  [1, "Docs: problem statement, POC, SLA, SOW, model card, governance, data dictionary, runbook"],
  [2, "Data: generate_synthetic.py, Bronze/Silver/Gold ETL, Pandera gate, DVC & Feast repo"],
  [3, "Notebooks: 01_eda.ipynb (NetworkX, heatmaps) & 02_statistical_tests.ipynb"],
  [4, "Models: 6-layer hybrid, Optuna tuning, SHAP explanations & Fairlearn report"],
  [5, "MLOps: MLflow server, model registry, CT retraining pipeline & feedback loop"],
  [6, "Deployment: FastAPI /v1/, Dockerfile, docker-compose, Terraform & GitHub Actions"],
  [7, "Monitoring: Prometheus, Grafana dashboards & Evidently AI drift alerts"],
  [8, "Security: JWT RBAC, Secrets Manager/Vault, immutable audit logs & threat model"],
  [9, "Demo: End-to-end walkthrough from raw claim to risk score, reasons, feedback & drift alert"]
];

const BLUEPRINT_STAGES = [
  [1, "Business Foundation", "Business Foundation, POC, SLA & SOW", "Lifecycle, 8 fraud typologies, POC exit (Recall ≥80%, FPR ≤15%), SLA (<200ms p95, 100k <15m, 99.5%).", ["domain_knowledge.md", "SLA table & SOW roles (DE, MLE, Auditor SME, DevOps)"]],
  [2, "Business & Data", "Data Collection (ETL / ELT / ETLT)", "generate_synthetic.py across 5 relational tables with 3–5% 8-pattern fraud injection; Bronze/Silver/Gold layers.", ["AWS: S3 -> Glue -> Athena/Redshift (Airflow)", "Azure: ADF -> ADLS -> Synapse"]],
  [3, "Preprocessing & EDA", "Data Preprocessing (Python)", "Flag missing receipts, keep fraud outliers, log1p(amount), TF-IDF text, OCR/pHash image extension; audio N/A.", ["processed/*.parquet + sklearn ColumnTransformer"]],
  [4, "Preprocessing & EDA", "Graphical Data Analysis (01_eda.ipynb)", "Histograms, grade boxplots, NetworkX vendor-employee clusters, employee-approver collusion heatmap.", ["matplotlib, seaborn, plotly, ydata-profiling"]],
  [5, "Preprocessing & EDA", "Statistical Data Analysis (02_statistical_tests.ipynb)", "Shapiro-Wilk, Chi-square, ANOVA, Levene, Z-test, KS test, A/B catch-rate Z-test + Bonferroni correction.", ["Hypotheses, p-values, business interpretations"]],
  [6, "Features & Governance", "Feature Engineering", "Z-scores, limit-hugging (>0.95), rolling 7/30/90d point-in-time stats, RapidFuzz duplicates, vendor concentration.", ["Strict point-in-time anti-leakage guarantee"]],
  [7, "Features & Governance", "Data Version Control (DVC)", "Track raw/processed/features in S3 remote; dvc.yaml stages generate -> etl -> validate -> features -> split -> train -> evaluate.", ["Git tags linking code, data & model versions"]],
  [8, "Features & Governance", "Feature Store (Feast)", "Entities (employee_id, vendor_id, approver_id), offline Parquet/Redshift, online Redis/SQLite.", ["feast apply & feast materialize-incremental"]],
  [9, "Features & Governance", "Data Splitting", "Chronological 70% Train / 15% Val / 15% locked Test; keep duplicate clusters together; SMOTE/weights on train only.", ["Zero future leakage"]],
  [10, "Features & Governance", "Data Quality Checks", "Great Expectations / Pandera gate: schema, unique claim_id, amount > 0, referential integrity, quarantine table.", ["HTML DQ report & pipeline stop alert"]],
  [11, "Features & Governance", "Data Cataloging & Metadata", "Column dictionary, AWS Glue / DataHub lineage (source -> gold -> model), PII masking/hashing.", ["Tagged PII for employee name & bank account"]],
  [12, "Features & Governance", "Automated Data Labeling", "Snorkel-style weak supervision + uncertainty sampling (100–200 claims) + auditor HITL review.", ["Tracks label_source & label_confidence"]],
  [13, "Modeling & XAI", "6-Layer Hybrid ML Architecture", "100×(0.15·rule + 0.20·dup + 0.15·vendor + 0.20·anomaly + 0.30·prob); LOW <40, MED 40–70, HIGH ≥70.", ["Evaluate with PR-AUC, Recall@top-k%, cost/ROI (never accuracy)"]],
  [14, "Modeling & XAI", "Hyperparameter Tuning (Optuna)", "TPE sampler with pruning maximizing PR-AUC on time-series CV; business-cost decision threshold.", ["Every trial logged to MLflow"]],
  [15, "Modeling & XAI", "Explainability & Interpretability", "SHAP global & local waterfall plots + plain-English Top-3 'why flagged' reasons in every API response.", ["LIME cross-check & Partial Dependence Plots"]],
  [16, "Modeling & XAI", "Bias & Fairness Checks", "Fairlearn/AIF360 across dept, grade, location; detect proxy features; calibrate thresholds & document in Model Card.", ["Prevents HR & legal discrimination risk"]],
  [17, "MLOps & API", "MLflow Experiment Tracking", "PostgreSQL backend + S3 artifact store logging params, PR curves, SHAP plots, DVC hash & Git commit.", ["Experiments: expense_fraud/xgb, expense_fraud/iforest"]],
  [18, "MLOps & API", "Model Registry", "Register expense_fraud_detector (champion/challenger) with PR-AUC, fairness, latency & reviewer gates.", ["1-click rollback + signature validation"]],
  [19, "MLOps & API", "FastAPI & AWS ECS Deployment", "POST /v1/predict, /batch_predict, /feedback, GET /health, /metrics, /model_info; non-root multi-stage Docker.", ["ALB + ACM HTTPS + Secrets Manager + CloudWatch"]],
  [20, "MLOps & API", "CI/CD & Continuous Training", "GitHub Actions: flake8/black -> pytest -> DQ -> smoke -> Bandit/Trivy -> Docker -> ECR -> Blue-Green/Canary.", ["Branches dev -> qa -> main + separate CT workflow"]],
  [21, "MLOps & API", "Role-Based Access Control (RBAC)", "JWT/OAuth2 roles (Auditor, Finance Manager, ML Engineer, Admin); least-privilege IAM & S3 SSE-KMS.", ["Employees have zero API access"]],
  [22, "Monitoring & Security", "Model Monitoring (Prometheus/Grafana)", "Request rate, p50/p95/p99 latency, error rate, HIGH-flag share, nulls; Slack Alertmanager rules.", ["Alerts: p95 > 200ms, error > 1%, flag swing ±50%"]],
  [23, "Monitoring & Security", "Model Performance Tracking", "Evidently AI daily/weekly reports tracking delayed ground-truth PR-AUC & real-time proxy flag rates.", ["Champion vs challenger live comparison"]],
  [24, "Monitoring & Security", "Fixing Drift Issues", "Data (PSI/KS), Feature (Evidently), Concept drift; PSI > 0.20 triggers automated sliding-window retraining.", ["Auto-wired to CT pipeline"]],
  [25, "Monitoring & Security", "Feedback Loop Integration", "/v1/feedback stores confirmed_fraud, false_positive, needs_info + random unflagged sampling to prevent selection bias.", ["Feeds Stage 12 active learning"]],
  [26, "Monitoring & Security", "Model Retraining", "Monthly or drift-triggered DVC+MLflow pipeline with rolling window + upweighted recent labels.", ["Automated champion vs challenger gate"]],
  [27, "Monitoring & Security", "Model Updating", "Shadow -> Canary 10% -> Full rollout; rules/weights hot-reloaded via YAML without code deploy.", ["Documented rollback & changelog"]],
  [28, "Monitoring & Security", "Model Governance", "Development -> Validation -> Approved -> Prod -> Retired; quarterly reviews; human-in-the-loop only.", ["No automatic employee penalties"]],
  [29, "Monitoring & Security", "Immutable Audit Logging", "Append-only structured JSON logs with correlation IDs to CloudWatch & S3 Object Lock (7-year retention).", ["Full decision reproducibility"]],
  [30, "Monitoring & Security", "Business KPI Tracking", "Fraud ₹ caught, auditor hours saved, leakage reduction %, confirmation trust, net ROI.", ["Executive MoM trend dashboard"]],
  [31, "Monitoring & Security", "Model Security Threat Matrix", "Threshold jitter against evasion, auditor label outlier checks, rate limits, WAF, PII masking, Trivy scans.", ["Comprehensive adversarial hardening"]],
  [32, "Monitoring & Security", "Multi-Environment Pipeline", "Isolated Dev / QA / Prod AWS accounts, Terraform IaC, configs/{dev,qa,prod}.yaml; dev never touches prod data.", ["Manual approval gate for Prod"]]
];

const state = {
  role: "FINANCE_MANAGER",
  filter: "ALL",
  search: "",
  bpPhase: "ALL",
  bpSearch: "",
  weights: { rule: 0.15, dup: 0.20, vendor: 0.15, anomaly: 0.20, prob: 0.30 },
  modelVersion: "expense_fraud_detector:v3.2 (Champion)",
  drift: { psi: 0.11, ks: 0.048, ksP: 0.142, highShare: 19.5, alert: false },
  claims: [],
  auditLogs: [],
  deliverablesDone: JSON.parse(localStorage.getItem("ag_deliverables") || "[1,2,3,4,9]")
};

function scoreClaim(c, w = state.weights) {
  const t0 = performance.now();
  const cat = CATEGORIES[c.category];
  const gm = GRADE_MULT[c.grade] || 1.0;
  const median = cat.median * gm;
  const perDiem = cat.perDiem * gm;
  const limit = cat.limit * gm;
  const ratio = c.amount / median;
  const util = c.amount / limit;
  const z = (Math.log1p(c.amount) - Math.log1p(median)) / 0.42;

  const isRound = c.amount >= 1000 && c.amount % 500 === 0;
  const justBelow = util >= 0.90 && util < 1.0;
  const missingRec = !c.hasReceipt && c.amount >= 2500;
  const weekendOffice = c.isWeekend && cat.officeOnly;

  let rule = 0;
  if (c.amount > perDiem) rule += 0.35;
  if (missingRec) rule += 0.30;
  if (weekendOffice) rule += 0.35;
  if (justBelow) rule += 0.30;
  if (isRound) rule += 0.15;
  rule = Math.min(1, rule);

  const dup = Math.min(1, (c.exactDup ? 0.75 : 0) + (c.fuzzyDup ? 0.65 : 0));

  let vendor = 0;
  if (c.ghostVendor) vendor += 0.55;
  if (c.sharedBank) vendor += 0.55;
  vendor = Math.min(1, vendor);

  const anom = Math.min(1, 0.5 * Math.min(1, Math.max(0, z) / 3) + (c.collusion ? 0.45 : 0));

  const logit = -2.85 + 1.35 * Math.max(0, z) + (justBelow ? 1.4 : 0) + (c.ghostVendor ? 1.85 : 0) +
    (c.sharedBank ? 1.95 : 0) + (c.fuzzyDup ? 2.15 : 0) + (weekendOffice ? 1.3 : 0) +
    (missingRec ? 1.15 : 0) + (c.collusion ? 1.25 : 0) + (isRound ? 0.55 : 0);
  const prob = Math.min(0.99, Math.max(0.01, 1 / (1 + Math.exp(-logit))));

  const sumW = w.rule + w.dup + w.vendor + w.anomaly + w.prob;
  const riskScore = 100 * ((w.rule * rule + w.dup * dup + w.vendor * vendor + w.anomaly * anom + w.prob * prob) / sumW);
  const bucket = riskScore >= 70 ? "HIGH" : riskScore >= 40 ? "MEDIUM" : "LOW";

  const reasons = [];
  if (c.fuzzyDup || c.exactDup) reasons.push("Fuzzy/exact duplicate claim detected within ±3 days and ±2% amount");
  if (c.sharedBank) reasons.push(`Vendor ${c.vendor} shares a bank account with employee payroll`);
  if (c.ghostVendor) reasons.push(`Ghost vendor ${c.vendor} used by 1 employee only`);
  if (ratio >= 1.5) reasons.push(`Amount ₹${Math.round(c.amount)} is ${ratio.toFixed(1)}x the ${cat.name} norm for ${c.grade}`);
  if (justBelow) reasons.push(`Split-billing signal: ${(util * 100).toFixed(0)}% of ${c.grade} approval limit`);
  if (weekendOffice) reasons.push(`Weekend/holiday claim for office-only category (${cat.name})`);
  if (missingRec) reasons.push("Missing mandatory receipt above ₹2,500 threshold");
  if (c.collusion) reasons.push("Employee–approver collusion pair (>97% approval affinity)");
  if (!reasons.length) reasons.push(`Within policy norms (${ratio.toFixed(1)}x grade median)`);

  return {
    rule, dup, vendor, anom, prob, riskScore, bucket,
    reasons: reasons.slice(0, 3),
    latencyMs: Math.max(0.4, performance.now() - t0)
  };
}

function generateSyntheticBatch(count = 20, fraudRate = 0.25) {
  const emps = [["Aarav Mehta", "Sales", "L2"], ["Priya Nair", "Engineering", "L3"], ["Rohan Kulkarni", "Marketing", "L2"], ["Sneha Iyer", "Operations", "L1"], ["Vikram Desai", "Sales", "L3"], ["Ananya Sharma", "Finance", "L2"]];
  const legitVendors = ["IndiGo Corporate", "Taj Business Stays", "BlueTokai Catering", "Staples Office Hub", "AWS Cloud Billing"];
  const ghostVendors = ["Apex Zenith Consultancy", "Kestrel Logistics LLP", "NovaEdge Supplies Co"];
  const cats = Object.keys(CATEGORIES);
  const startIdx = state.claims.length + 1;

  for (let i = 0; i < count; i++) {
    const emp = emps[Math.floor(Math.random() * emps.length)];
    let category = cats[Math.floor(Math.random() * cats.length)];
    const cat = CATEGORIES[category];
    const base = cat.median * GRADE_MULT[emp[2]];
    let amount = Math.round(base * (0.65 + Math.random() * 0.6)) + 23;
    let vendor = legitVendors[Math.floor(Math.random() * legitVendors.length)];
    let ghostVendor = false, sharedBank = false, fuzzyDup = false, isWeekend = false, hasReceipt = true, collusion = false, pattern = "Legitimate";

    if (Math.random() < fraudRate) {
      const pIdx = i % 8;
      if (pIdx === 0) { fuzzyDup = true; pattern = "Duplicate (Shifted)"; }
      else if (pIdx === 1) { amount = Math.round(base * (1.8 + Math.random())); pattern = "Inflated 1.5-3x"; }
      else if (pIdx === 2) { amount = Math.round(base * 1.8 / 1000) * 1000; hasReceipt = false; pattern = "Round Number"; }
      else if (pIdx === 3) { ghostVendor = true; vendor = ghostVendors[i % ghostVendors.length]; amount = Math.round(base * 1.65); pattern = "Ghost Vendor"; }
      else if (pIdx === 4) { amount = Math.round(cat.limit * GRADE_MULT[emp[2]] * 0.97); pattern = "Split Limit-Hugger"; }
      else if (pIdx === 5) { collusion = true; amount = Math.round(base * 1.75); pattern = "Collusion Pair"; }
      else if (pIdx === 6) { category = "OFFICE_SUPPLIES"; isWeekend = true; hasReceipt = false; amount = Math.round(CATEGORIES.OFFICE_SUPPLIES.median * GRADE_MULT[emp[2]] * 1.6); pattern = "Weekend Office"; }
      else { ghostVendor = true; sharedBank = true; vendor = ghostVendors[0]; amount = Math.round(base * 1.55); pattern = "Shared Bank"; }
    }

    const claim = {
      claimId: `CLM-${10000 + startIdx + i}`,
      employee: emp[0], dept: emp[1], grade: emp[2],
      category, vendor, amount, hasReceipt, ghostVendor, sharedBank, fuzzyDup, isWeekend, collusion,
      injectedPattern: pattern, verdict: "PENDING", note: ""
    };
    claim.scored = scoreClaim(claim);
    state.claims.push(claim);
  }
  state.claims.sort((a, b) => b.scored.riskScore - a.scored.riskScore);
  logAudit("POST /v1/batch_predict", `BATCH-${count}`, `{"count":${count},"fraud_rate":${fraudRate}}`);
}

function logAudit(action, targetId, payloadJson) {
  state.auditLogs.unshift({
    corId: "COR-" + Math.random().toString(16).slice(2, 10).toUpperCase(),
    role: RBAC_ROLES[state.role].label,
    action, targetId, modelVersion: state.modelVersion, payloadJson,
    time: new Date().toLocaleTimeString()
  });
}

function showToast(msg) {
  const el = document.getElementById("toastBanner");
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(showToast._t);
  showToast._t = setTimeout(() => el.classList.add("hidden"), 4000);
}

function formatInr(n) {
  return "₹" + Math.round(n).toLocaleString("en-IN");
}

function renderQueue() {
  const q = state.search.toLowerCase();
  const rows = state.claims.filter(c => {
    const fMatch = state.filter === "ALL" ||
      (state.filter === "HIGH" && c.scored.bucket === "HIGH") ||
      (state.filter === "MEDIUM" && c.scored.bucket === "MEDIUM") ||
      (state.filter === "LOW" && c.scored.bucket === "LOW") ||
      (state.filter === "PENDING" && c.verdict === "PENDING") ||
      (state.filter === "CONFIRMED_FRAUD" && c.verdict === "CONFIRMED_FRAUD");
    const qMatch = !q || [c.claimId, c.employee, c.vendor, c.dept, c.scored.reasons[0]].join(" ").toLowerCase().includes(q);
    return fMatch && qMatch;
  });

  const high = state.claims.filter(c => c.scored.bucket === "HIGH");
  const injected = state.claims.filter(c => c.injectedPattern !== "Legitimate");
  const caught = injected.filter(c => c.scored.riskScore >= 40);
  const legit = state.claims.filter(c => c.injectedPattern === "Legitimate");
  const fp = legit.filter(c => c.scored.riskScore >= 70);
  const recall = injected.length ? Math.round((caught.length / injected.length) * 100) : 88;
  const fpr = legit.length ? ((fp.length / legit.length) * 100).toFixed(1) : "5.2";
  const exposure = high.reduce((s, c) => s + c.amount, 0);

  document.getElementById("queueKpiGrid").innerHTML = `
    <div class="kpi-card"><div class="kpi-label">TOTAL CLAIMS</div><div class="kpi-value">${state.claims.length}</div></div>
    <div class="kpi-card"><div class="kpi-label">HIGH RISK (≥70)</div><div class="kpi-value" style="color:var(--high)">${high.length}</div></div>
    <div class="kpi-card"><div class="kpi-label">FRAUD EXPOSURE</div><div class="kpi-value">${formatInr(exposure)}</div></div>
    <div class="kpi-card"><div class="kpi-label">RECALL (SLA ≥80%)</div><div class="kpi-value" style="color:var(--low)">${recall}%</div></div>
    <div class="kpi-card"><div class="kpi-label">FPR (POC ≤15%)</div><div class="kpi-value" style="color:var(--cyan)">${fpr}%</div></div>
  `;

  document.getElementById("claimsTableBody").innerHTML = rows.map(c => `
    <tr data-claim="${c.claimId}">
      <td class="mono-badge">${c.claimId}</td>
      <td><strong>${c.employee}</strong><br><span class="muted-small">${c.dept} • ${c.grade}</span></td>
      <td>${CATEGORIES[c.category].name}<br><span class="muted-small">${c.vendor}</span></td>
      <td><strong>${formatInr(c.amount)}</strong></td>
      <td><span class="badge badge-${c.scored.bucket.toLowerCase()}">${c.scored.bucket} ${Math.round(c.scored.riskScore)}</span></td>
      <td style="max-width:260px">${c.scored.reasons[0]}</td>
      <td><span class="mono-label">${c.verdict}</span></td>
    </tr>
  `).join("");
}

function openClaimModal(claimId) {
  const c = state.claims.find(x => x.claimId === claimId);
  if (!c) return;
  document.getElementById("modalClaimId").textContent = c.claimId;
  document.getElementById("modalClaimTitle").textContent = `${c.employee} (${c.grade}) • ${formatInr(c.amount)}`;
  document.getElementById("modalBody").innerHTML = `
    <p><strong>${CATEGORIES[c.category].name}</strong> via <strong>${c.vendor}</strong> • Injected Pattern: <em>${c.injectedPattern}</em></p>
    <div class="card" style="margin-bottom:12px">
      <h3>Stage 15: Top-3 SHAP Explainability Reasons</h3>
      <ul>${c.scored.reasons.map(r => `<li>${r}</li>`).join("")}</ul>
    </div>
    <div class="card" style="margin-bottom:12px">
      <h3>Stage 13: 6-Layer Breakdown (Score: ${c.scored.riskScore.toFixed(1)} — ${c.scored.bucket})</h3>
      ${renderBarsHtml(c.scored)}
    </div>
    <div class="card">
      <h3>Stage 25: Auditor Feedback Loop (/v1/feedback)</h3>
      <input id="modalNoteInput" type="text" value="${c.note}" placeholder="Enter investigation note..." style="margin-bottom:10px" />
      <div class="row-actions">
        <button class="btn btn-primary" onclick="submitVerdict('${c.claimId}','CONFIRMED_FRAUD')">Confirmed Fraud</button>
        <button class="btn btn-outline" onclick="submitVerdict('${c.claimId}','FALSE_POSITIVE')">False Positive</button>
        <button class="btn btn-outline" onclick="submitVerdict('${c.claimId}','NEEDS_INFO')">Needs Info</button>
      </div>
    </div>
  `;
  document.getElementById("claimModalBackdrop").classList.remove("hidden");
}

window.submitVerdict = function(claimId, verdict) {
  const c = state.claims.find(x => x.claimId === claimId);
  if (!c) return;
  c.verdict = verdict;
  c.note = document.getElementById("modalNoteInput").value;
  logAudit("POST /v1/feedback", claimId, `{"verdict":"${verdict}","active_learning":true}`);
  document.getElementById("claimModalBackdrop").classList.add("hidden");
  renderQueue();
  renderMonitor();
  showToast(`Saved verdict ${verdict} for ${claimId}`);
};

function renderBarsHtml(s) {
  const items = [
    ["1. Policy Rules (15%)", s.rule, "#2563eb"],
    ["2. Duplicate Detector (20%)", s.dup, "#06b6d4"],
    ["3. Vendor Risk Graph (15%)", s.vendor, "#f59e0b"],
    ["4. Isolation Anomaly (20%)", s.anom, "#8b5cf6"],
    ["5. Supervised XGBoost (30%)", s.prob, "#ef4444"]
  ];
  return items.map(([label, v, color]) => `
    <div>
      <div class="bar-row-head"><span>${label}</span><span>${Math.round(v * 100)}%</span></div>
      <div class="bar-track"><div class="bar-fill" style="width:${Math.round(v * 100)}%;background:${color}"></div></div>
    </div>
  `).join("");
}

function getDraftFromScorer() {
  return {
    grade: document.getElementById("simGrade").value,
    category: document.getElementById("simCategory").value,
    amount: parseFloat(document.getElementById("simAmount").value) || 1000,
    vendor: document.getElementById("simVendor").value || "Vendor Co",
    hasReceipt: document.getElementById("simHasReceipt").checked,
    ghostVendor: document.getElementById("simGhostVendor").checked,
    sharedBank: document.getElementById("simSharedBank").checked,
    fuzzyDup: document.getElementById("simFuzzyDup").checked,
    isWeekend: document.getElementById("simWeekend").checked,
    collusion: document.getElementById("simCollusion").checked
  };
}

function renderLiveScorer() {
  const draft = getDraftFromScorer();
  const s = scoreClaim(draft);
  const circle = document.getElementById("liveScoreCircle");
  circle.style.borderColor = s.bucket === "HIGH" ? "var(--high)" : s.bucket === "MEDIUM" ? "var(--med)" : "var(--low)";
  document.getElementById("liveScoreNumber").textContent = Math.round(s.riskScore);
  document.getElementById("liveScoreBucket").textContent = s.bucket;
  document.getElementById("liveLatencyBadge").textContent = `${s.latencyMs.toFixed(1)} ms (SLA <200ms)`;
  document.getElementById("liveReasonsList").innerHTML = s.reasons.map((r, i) => `<div>${i + 1}. ${r}</div>`).join("");
  document.getElementById("liveLayerBars").innerHTML = renderBarsHtml(s);
  document.getElementById("liveJsonOutput").textContent = JSON.stringify({
    endpoint: "POST /v1/predict",
    model_version: state.modelVersion,
    risk_score: Number(s.riskScore.toFixed(1)),
    bucket: s.bucket,
    latency_ms: Number(s.latencyMs.toFixed(2)),
    top_3_reasons: s.reasons
  }, null, 2);

  const canTune = RBAC_ROLES[state.role].canTune;
  document.getElementById("weightsRbacNotice").textContent = canTune
    ? "Unlocked for ML Engineer / Admin."
    : `Read-only for ${RBAC_ROLES[state.role].label}. Switch role to ML Engineer or Admin.`;
  document.getElementById("applyWeightsBtn").disabled = !canTune;
  document.getElementById("resetWeightsBtn").disabled = !canTune;

  const wMap = [
    ["rule", "Rules Engine"], ["dup", "Duplicate Detector"], ["vendor", "Vendor Risk"],
    ["anomaly", "Anomaly Detection"], ["prob", "Supervised XGBoost"]
  ];
  const total = Object.values(state.weights).reduce((a, b) => a + b, 0);
  document.getElementById("weightsSliders").innerHTML = wMap.map(([k, label]) => `
    <div class="weight-row">
      <div class="bar-row-head"><span>${label}</span><span>${Math.round((state.weights[k] / total) * 100)}%</span></div>
      <input type="range" min="0.05" max="0.60" step="0.05" value="${state.weights[k]}" ${canTune ? "" : "disabled"}
        oninput="updateWeight('${k}', this.value)" />
    </div>
  `).join("");
}

window.updateWeight = function(k, val) {
  state.weights[k] = parseFloat(val);
  renderLiveScorer();
};

function renderMonitor() {
  const d = state.drift;
  const badge = document.getElementById("driftStatusBadge");
  badge.textContent = d.alert ? "DRIFT ALERT (PSI > 0.20)" : "HEALTHY";
  badge.className = "badge " + (d.alert ? "badge-high" : "badge-low");

  document.getElementById("driftKpiGrid").innerHTML = `
    <div class="kpi-card"><div class="kpi-label">PSI SCORE</div><div class="kpi-value">${d.psi}</div></div>
    <div class="kpi-card"><div class="kpi-label">KS STAT</div><div class="kpi-value">${d.ks} (p=${d.ksP})</div></div>
    <div class="kpi-card"><div class="kpi-label">HIGH SHARE</div><div class="kpi-value">${d.highShare}%</div></div>
  `;

  drawHistogram();
  drawHeatmap();

  document.getElementById("fairnessTableBody").innerHTML = FAIRNESS_ROWS.map(r => `<tr>${r.map(x => `<td>${x}</td>`).join("")}</tr>`).join("");
  document.getElementById("statsTableBody").innerHTML = STATISTICAL_TESTS.map(r => `<tr>${r.map(x => `<td>${x}</td>`).join("")}</tr>`).join("");
  document.getElementById("auditLogList").innerHTML = state.auditLogs.slice(0, 20).map(l => `
    <div class="audit-entry">
      <strong>${l.corId}</strong> • ${l.action} • ${l.role} • ${l.targetId} (${l.time})<br/>
      <span class="muted-small">${l.payloadJson}</span>
    </div>
  `).join("");
}

function drawHistogram() {
  const canvas = document.getElementById("histogramCanvas");
  const ctx = canvas.getContext("2d");
  ctx.clearRect(0, 0, canvas.width, canvas.height);
  const bins = new Array(10).fill(0);
  state.claims.forEach(c => bins[Math.min(9, Math.floor(c.scored.riskScore / 10))]++);
  const max = Math.max(1, ...bins);
  const w = canvas.width / 10;
  bins.forEach((cnt, i) => {
    const h = (cnt / max) * (canvas.height - 34);
    ctx.fillStyle = i >= 7 ? "#ef4444" : i >= 4 ? "#f59e0b" : "#10b981";
    ctx.fillRect(i * w + 8, canvas.height - 22 - h, w - 16, Math.max(3, h));
    ctx.fillStyle = "#94a3b8";
    ctx.font = "11px monospace";
    ctx.fillText(`${i * 10}`, i * w + 14, canvas.height - 6);
  });
}

function drawHeatmap() {
  const canvas = document.getElementById("heatmapCanvas");
  const ctx = canvas.getContext("2d");
  ctx.clearRect(0, 0, canvas.width, canvas.height);
  const emps = ["EMP-104", "EMP-118", "EMP-132", "EMP-147", "EMP-163"];
  const aprs = ["APR-11", "APR-24", "APR-39", "APR-52"];
  const rates = [
    [0.98, 0.72, 0.65, 0.70],
    [0.74, 0.99, 0.68, 0.71],
    [0.69, 0.75, 0.81, 0.64],
    [0.77, 0.66, 0.79, 0.83],
    [0.97, 0.73, 0.70, 0.68]
  ];
  const cw = 90, ch = 32, ox = 85, oy = 30;
  ctx.font = "11px monospace";
  aprs.forEach((a, j) => { ctx.fillStyle = "#94a3b8"; ctx.fillText(a, ox + j * cw + 20, 18); });
  emps.forEach((e, i) => {
    ctx.fillStyle = "#94a3b8";
    ctx.fillText(e, 10, oy + i * ch + 20);
    aprs.forEach((_, j) => {
      const r = rates[i][j];
      ctx.fillStyle = r >= 0.95 ? "rgba(239,68,68,0.85)" : r >= 0.80 ? "rgba(245,158,11,0.55)" : "rgba(37,99,235,0.35)";
      ctx.fillRect(ox + j * cw + 2, oy + i * ch + 2, cw - 6, ch - 6);
      ctx.fillStyle = "#fff";
      ctx.fillText(`${Math.round(r * 100)}%`, ox + j * cw + 28, oy + i * ch + 20);
    });
  });
}

function renderBlueprint() {
  const doneCount = state.deliverablesDone.length;
  document.getElementById("deliverableProgressLabel").textContent = `${doneCount} / ${DELIVERABLES.length} Ready`;
  document.getElementById("deliverableProgressBar").style.width = `${(doneCount / DELIVERABLES.length) * 100}%`;
  document.getElementById("deliverablesChecklist").innerHTML = DELIVERABLES.map(([id, text]) => `
    <label class="check-item">
      <input type="checkbox" ${state.deliverablesDone.includes(id) ? "checked" : ""} onchange="toggleDeliverable(${id})" />
      <span><strong>${id}.</strong> ${text}</span>
    </label>
  `).join("");

  const phases = ["ALL", ...new Set(BLUEPRINT_STAGES.map(s => s[1]))];
  document.getElementById("blueprintPhaseChips").innerHTML = phases.map(p => `
    <button class="chip ${state.bpPhase === p ? "active" : ""}" onclick="setBpPhase('${p}')">${p}</button>
  `).join("");

  const q = state.bpSearch.toLowerCase();
  const filtered = BLUEPRINT_STAGES.filter(s => {
    const pMatch = state.bpPhase === "ALL" || s[1] === state.bpPhase;
    const qMatch = !q || [s[0], s[1], s[2], s[3], ...s[4]].join(" ").toLowerCase().includes(q);
    return pMatch && qMatch;
  });

  document.getElementById("stagesContainer").innerHTML = filtered.map(s => `
    <div class="stage-card">
      <span class="mono-badge">STAGE ${s[0]} • ${s[1].toUpperCase()}</span>
      <h3 style="margin:0">${s[2]}</h3>
      <p class="muted-small">${s[3]}</p>
      <ul>${s[4].map(b => `<li>${b}</li>`).join("")}</ul>
    </div>
  `).join("");
}

window.toggleDeliverable = function(id) {
  const idx = state.deliverablesDone.indexOf(id);
  if (idx >= 0) state.deliverablesDone.splice(idx, 1); else state.deliverablesDone.push(id);
  localStorage.setItem("ag_deliverables", JSON.stringify(state.deliverablesDone));
  renderBlueprint();
};

window.setBpPhase = function(p) {
  state.bpPhase = p;
  renderBlueprint();
};

function bindEvents() {
  document.querySelectorAll(".nav-item").forEach(btn => {
    btn.addEventListener("click", () => {
      document.querySelectorAll(".nav-item").forEach(b => b.classList.remove("active"));
      btn.classList.add("active");
      const tab = btn.dataset.tab;
      document.querySelectorAll(".tab-panel").forEach(p => p.classList.remove("active"));
      document.getElementById(`tab-${tab}`).classList.add("active");
      document.getElementById("pageTitle").textContent = btn.textContent;
      if (tab === "monitor") renderMonitor();
      if (tab === "scorer") renderLiveScorer();
    });
  });

  document.getElementById("themeToggleBtn").addEventListener("click", () => {
    document.body.classList.toggle("light-theme");
  });

  document.getElementById("rbacRoleSelect").addEventListener("change", e => {
    state.role = e.target.value;
    document.getElementById("rbacPermissionsText").textContent = RBAC_ROLES[state.role].desc;
    document.getElementById("generateBatchBtn").disabled = !RBAC_ROLES[state.role].canBatch;
    logAudit("RBAC_ROLE_SWITCH", state.role, `{"permissions":"${RBAC_ROLES[state.role].desc}"}`);
    renderLiveScorer();
    renderMonitor();
    showToast(`Active RBAC role switched to ${RBAC_ROLES[state.role].label}`);
  });

  document.getElementById("generateBatchBtn").addEventListener("click", () => {
    generateSyntheticBatch(20, 0.25);
    renderQueue();
    renderMonitor();
    showToast("Generated & 6-layer scored 20 synthetic ETL claims.");
  });

  document.getElementById("queueSearchInput").addEventListener("input", e => {
    state.search = e.target.value;
    renderQueue();
  });

  document.querySelectorAll("#queueFilterChips .chip").forEach(c => {
    c.addEventListener("click", () => {
      document.querySelectorAll("#queueFilterChips .chip").forEach(x => x.classList.remove("active"));
      c.classList.add("active");
      state.filter = c.dataset.filter;
      renderQueue();
    });
  });

  document.getElementById("claimsTableBody").addEventListener("click", e => {
    const tr = e.target.closest("tr");
    if (tr && tr.dataset.claim) openClaimModal(tr.dataset.claim);
  });

  document.getElementById("closeModalBtn").addEventListener("click", () => {
    document.getElementById("claimModalBackdrop").classList.add("hidden");
  });

  ["simGrade", "simCategory", "simAmount", "simVendor", "simHasReceipt", "simGhostVendor", "simSharedBank", "simFuzzyDup", "simWeekend", "simCollusion"]
    .forEach(id => document.getElementById(id).addEventListener("input", renderLiveScorer));

  document.querySelectorAll("[data-preset]").forEach(btn => {
    btn.addEventListener("click", () => {
      const p = btn.dataset.preset;
      const set = (g, cat, amt, v, r, gv, sb, fd, wk, col) => {
        document.getElementById("simGrade").value = g;
        document.getElementById("simCategory").value = cat;
        document.getElementById("simAmount").value = amt;
        document.getElementById("simVendor").value = v;
        document.getElementById("simHasReceipt").checked = r;
        document.getElementById("simGhostVendor").checked = gv;
        document.getElementById("simSharedBank").checked = sb;
        document.getElementById("simFuzzyDup").checked = fd;
        document.getElementById("simWeekend").checked = wk;
        document.getElementById("simCollusion").checked = col;
        renderLiveScorer();
      };
      if (p === "split") set("L3", "TRAVEL", 38900, "IndiGo Corporate", true, false, false, false, false, false);
      else if (p === "ghost") set("L2", "CLIENT_ENTERTAINMENT", 22000, "Apex Zenith Consultancy", false, true, true, false, false, false);
      else if (p === "weekend") set("L1", "OFFICE_SUPPLIES", 9000, "Staples Office Hub", false, false, false, false, true, false);
      else if (p === "duplicate") set("L3", "LODGING", 18500, "Marriott Executive", true, false, false, true, false, true);
      else set("L2", "MEALS", 1420, "BlueTokai Catering", true, false, false, false, false, false);
    });
  });

  document.getElementById("ingestLiveBtn").addEventListener("click", () => {
    const draft = getDraftFromScorer();
    const claimId = `CLM-${10001 + state.claims.length}`;
    const scored = scoreClaim(draft);
    state.claims.unshift({
      claimId, employee: "Live API Submission", dept: "Field", ...draft,
      injectedPattern: "Live /v1/predict", verdict: "PENDING", note: "", scored
    });
    logAudit("POST /v1/predict", claimId, `{"score":${scored.riskScore.toFixed(1)},"bucket":"${scored.bucket}"}`);
    renderQueue();
    showToast(`POST /v1/predict -> ${claimId} scored ${Math.round(scored.riskScore)} (${scored.bucket})`);
  });

  document.getElementById("applyWeightsBtn").addEventListener("click", () => {
    state.claims.forEach(c => { c.scored = scoreClaim(c, state.weights); });
    state.claims.sort((a, b) => b.scored.riskScore - a.scored.riskScore);
    logAudit("CONFIG_WEIGHTS_UPDATED", "ALL", JSON.stringify(state.weights));
    renderQueue();
    showToast("Hot-reloaded YAML fusion weights & re-scored all claims.");
  });

  document.getElementById("resetWeightsBtn").addEventListener("click", () => {
    state.weights = { rule: 0.15, dup: 0.20, vendor: 0.15, anomaly: 0.20, prob: 0.30 };
    renderLiveScorer();
  });

  document.getElementById("simulateDriftBtn").addEventListener("click", () => {
    state.drift = { psi: 0.27, ks: 0.164, ksP: 0.002, highShare: 31.5, alert: true };
    logAudit("DRIFT_ALERT_PSI", "evidently-monitor", `{"psi":0.27,"ks_p":0.002}`);
    renderMonitor();
    showToast("Alertmanager: PSI 0.27 > 0.20! Continuous Training retrain recommended.");
  });

  document.getElementById("triggerRetrainBtn").addEventListener("click", () => {
    if (!RBAC_ROLES[state.role].canTune) {
      showToast("RBAC Denied: ML Engineer or Admin required for CT Retrain.");
      return;
    }
    state.modelVersion = "expense_fraud_detector:v3.3 (Champion)";
    document.getElementById("sidebarModelVersion").textContent = state.modelVersion;
    state.drift = { psi: 0.08, ks: 0.039, ksP: 0.318, highShare: 18.8, alert: false };
    logAudit("MODEL_PROMOTED_CANARY", state.modelVersion, `{"gates":["PR-AUC+2.1%","Fairlearn-OK","p95<200ms"]}`);
    renderMonitor();
    showToast(`CT Pipeline passed gates -> Promoted ${state.modelVersion}`);
  });

  document.getElementById("blueprintSearchInput").addEventListener("input", e => {
    state.bpSearch = e.target.value;
    renderBlueprint();
  });
}

// Initialize
document.getElementById("rbacPermissionsText").textContent = RBAC_ROLES[state.role].desc;
generateSyntheticBatch(40, 0.25);
bindEvents();
renderQueue();
renderLiveScorer();
renderMonitor();
renderBlueprint();
