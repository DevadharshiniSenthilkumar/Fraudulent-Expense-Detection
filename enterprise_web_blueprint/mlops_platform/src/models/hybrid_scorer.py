"""Stage 13 & 15: 6-Layer Hybrid Risk Scorer & Top-3 SHAP-style Reason Generator."""
from typing import Dict, List, Tuple


DEFAULT_WEIGHTS = {
    "rule": 0.15,
    "dup": 0.20,
    "vendor": 0.15,
    "anomaly": 0.20,
    "prob": 0.30,
}


def score_6_layers(
    features: Dict[str, float],
    fraud_prob: float,
    anomaly_score: float,
    weights: Dict[str, float] = DEFAULT_WEIGHTS,
) -> Tuple[float, str, List[str], Dict[str, float]]:
    rule_score = min(
        1.0,
        0.35 * float(features.get("over_per_diem", 0.0))
        + 0.30 * float(features.get("missing_receipt_flag", 0.0))
        + 0.35 * float(features.get("is_weekend_office", 0.0))
        + 0.30 * float(features.get("just_below_limit", 0.0))
        + 0.15 * float(features.get("is_round_number", 0.0)),
    )
    dup_score = min(1.0, 0.75 * float(features.get("exact_hash_prior_count", 0) > 0) + 0.65 * float(features.get("fuzzy_dup", 0.0)))
    vendor_score = min(1.0, 0.50 * float(features.get("is_ghost_vendor", 0.0)) + 0.55 * float(features.get("shared_bank_flag", 0.0)))

    total_w = sum(weights.values()) or 1.0
    risk_score = 100.0 * (
        (
            weights["rule"] * rule_score
            + weights["dup"] * dup_score
            + weights["vendor"] * vendor_score
            + weights["anomaly"] * anomaly_score
            + weights["prob"] * fraud_prob
        )
        / total_w
    )
    risk_score = round(max(0.0, min(100.0, risk_score)), 2)
    bucket = "HIGH" if risk_score >= 70.0 else ("MEDIUM" if risk_score >= 40.0 else "LOW")

    reasons: List[str] = []
    if dup_score > 0.5:
        reasons.append("Exact or fuzzy duplicate match (±3 days / ±2% amount)")
    if features.get("shared_bank_flag", 0):
        reasons.append("Vendor bank account matches employee payroll bank hash")
    if features.get("is_ghost_vendor", 0):
        reasons.append("Ghost vendor used by 1 employee only")
    if features.get("ratio_to_cat_median", 1.0) >= 1.5:
        reasons.append(f"Amount is {features['ratio_to_cat_median']:.1f}x the category norm for grade")
    if features.get("just_below_limit", 0):
        reasons.append("Split-billing signal: amount sits just under approval limit (>95%)")
    if features.get("is_weekend_office", 0):
        reasons.append("Weekend/holiday submission for office-only category")
    if features.get("missing_receipt_flag", 0):
        reasons.append("Missing mandatory receipt above ₹2,500 threshold")
    if not reasons:
        reasons.append("Within normal historical and policy distribution")

    breakdown = {
        "rule_score": round(rule_score, 4),
        "dup_score": round(dup_score, 4),
        "vendor_score": round(vendor_score, 4),
        "anomaly_score": round(anomaly_score, 4),
        "fraud_prob": round(fraud_prob, 4),
    }
    return risk_score, bucket, reasons[:3], breakdown
