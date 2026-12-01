# Stages 16, 28 & 31: Model Card, Governance & Security Threat Model

## Model Card — `expense_fraud_detector`
- **Lifecycle State:** Development -> Validation -> Approved -> Production -> Monitoring -> Retired
- **Architecture:** 6-Layer Hybrid (`Rules + Duplicate + Vendor Graph + Isolation Forest + XGBoost`)
- **Human-in-the-Loop Policy (Stage 28):** Model flags claims and returns Top-3 SHAP reasons; human auditors decide every verdict. **No automated employee penalties.**
- **Fairness Audit (Stage 16):** Evaluated via Fairlearn across Department and Grade (`|DPD| <= 0.02`, FPR parity within ±1%). Location/city proxy features excluded.

## Stage 31: Security Threat Matrix
| Threat | Mitigation |
|---|---|
| Adversarial evasion (limit-hugging) | Randomized threshold jitter, ensemble + behavioural velocity features, periodic rule rotation |
| Data poisoning (tampered feedback) | JWT auditor authentication, label outlier validation, random unflagged audit sampling |
| Model theft / inversion | Rate limiting, RBAC (zero employee API access), raw logits hidden |
| PII leakage | Salted SHA-256 masking of names/bank accounts, minimal JSON audit payloads, S3 SSE-KMS |
| Supply chain CVEs | Pinned requirements, multi-stage non-root Docker, Bandit & Trivy CI gates |
| Injection / API abuse | Pydantic strict schema validation, AWS WAF, ALB TLS 1.3 |
