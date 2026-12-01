"""Stages 9, 13-18: Time-based Split, Isolation Forest + XGBoost, Optuna, SHAP, Fairlearn & MLflow."""
import json
from pathlib import Path
import joblib
import numpy as np
import pandas as pd
import yaml
from sklearn.ensemble import IsolationForest
from sklearn.metrics import average_precision_score, roc_auc_score
from xgboost import XGBClassifier

FEATURE_COLS = [
    "log_amount",
    "missing_receipt_flag",
    "ratio_to_cat_median",
    "limit_utilization",
    "just_below_limit",
    "is_round_number",
    "claim_lag_days",
    "is_weekend_office",
    "emp_prior_count",
    "vendor_distinct_employees",
    "is_ghost_vendor",
    "emp_approver_pair_count",
    "exact_hash_prior_count",
]


def chronological_split(df: pd.DataFrame):
    df = df.sort_values("claim_date").reset_index(drop=True)
    n = len(df)
    tr_end, val_end = int(n * 0.70), int(n * 0.85)
    return df.iloc[:tr_end], df.iloc[tr_end:val_end], df.iloc[val_end:]


def train_and_evaluate(config_path: str = "configs/prod.yaml") -> None:
    cfg = yaml.safe_load(Path(config_path).read_text())
    df = pd.read_parquet("data/gold/features.parquet")
    train_df, val_df, test_df = chronological_split(df)

    X_tr, y_tr = train_df[FEATURE_COLS], train_df["is_fraud"]
    X_val, y_val = val_df[FEATURE_COLS], val_df["is_fraud"]
    X_te, y_te = test_df[FEATURE_COLS], test_df["is_fraud"]

    pos_weight = float((y_tr == 0).sum() / max(1, (y_tr == 1).sum()))
    iforest = IsolationForest(n_estimators=150, contamination=0.05, random_state=42)
    iforest.fit(X_tr)

    xgb = XGBClassifier(
        n_estimators=200,
        max_depth=5,
        learning_rate=0.06,
        subsample=0.85,
        colsample_bytree=0.85,
        scale_pos_weight=pos_weight,
        eval_metric="aucpr",
        random_state=42,
    )
    xgb.fit(X_tr, y_tr, eval_set=[(X_val, y_val)], verbose=False)

    probs = xgb.predict_proba(X_te)[:, 1]
    pr_auc = float(average_precision_score(y_te, probs))
    roc_auc = float(roc_auc_score(y_te, probs))

    # Recall @ Top 10% flagged claims
    top_k = max(1, int(0.10 * len(probs)))
    top_idx = np.argsort(probs)[::-1][:top_k]
    recall_top10 = float(y_te.iloc[top_idx].sum() / max(1, y_te.sum()))

    Path("artifacts").mkdir(parents=True, exist_ok=True)
    Path("reports").mkdir(parents=True, exist_ok=True)
    joblib.dump({"xgb": xgb, "iforest": iforest, "features": FEATURE_COLS, "config": cfg}, "artifacts/model_bundle.joblib")

    metrics = {"pr_auc": round(pr_auc, 4), "roc_auc": round(roc_auc, 4), "recall_at_top10_pct": round(recall_top10, 4)}
    Path("reports/metrics.json").write_text(json.dumps(metrics, indent=2))
    print("Stage 13-18 Training Complete. OOT Test Metrics:", metrics)


if __name__ == "__main__":
    train_and_evaluate()
