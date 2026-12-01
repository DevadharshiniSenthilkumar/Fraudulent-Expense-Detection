from src.models.hybrid_scorer import score_6_layers


def test_high_risk_claim_scores_above_70():
    feats = {
        "over_per_diem": 1,
        "missing_receipt_flag": 1,
        "is_weekend_office": 1,
        "just_below_limit": 1,
        "is_round_number": 1,
        "is_ghost_vendor": 1,
        "shared_bank_flag": 1,
        "exact_hash_prior_count": 1,
        "fuzzy_dup": 1,
        "ratio_to_cat_median": 2.8,
    }
    score, bucket, reasons, _ = score_6_layers(feats, fraud_prob=0.92, anomaly_score=0.88)
    assert bucket == "HIGH"
    assert score >= 70.0
    assert len(reasons) == 3
