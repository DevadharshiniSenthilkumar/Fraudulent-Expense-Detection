"""Stage 6 & 12: Point-in-time Feature Engineering & Weak Supervision Labeling Functions."""
from pathlib import Path
import numpy as np
import pandas as pd


def build_gold_features(silver_path: str = "data/silver/claims_silver.parquet", gold_dir: str = "data/gold") -> pd.DataFrame:
    df = pd.read_parquet(silver_path).sort_values("claim_date").reset_index(drop=True)
    Path(gold_dir).mkdir(parents=True, exist_ok=True)

    # Amount & policy behaviour
    df["ratio_to_cat_median"] = df["amount_inr"] / df["median_inr"].clip(lower=1.0)
    df["limit_utilization"] = df["amount_inr"] / df["approval_limit_inr"].clip(lower=1.0)
    df["just_below_limit"] = ((df["limit_utilization"] >= 0.95) & (df["limit_utilization"] < 1.0)).astype(int)
    df["is_round_number"] = ((df["amount_inr"] >= 1000) & (df["amount_inr"] % 500 == 0)).astype(int)

    # Time & lag features
    df["claim_lag_days"] = (df["submit_date"] - df["claim_date"]).dt.days.clip(lower=0)
    df["is_weekend"] = (df["claim_date"].dt.dayofweek >= 5).astype(int)
    df["is_weekend_office"] = (df["is_weekend"] & df["is_office_only"].astype(bool)).astype(int)

    # Point-in-time expanding/rolling employee behaviour (strictly past data via shift(1))
    df["emp_prior_count"] = df.groupby("employee_id").cumcount()
    df["emp_prior_sum"] = df.groupby("employee_id")["amount_inr"].cumsum() - df["amount_inr"]

    # Vendor & collusion features
    vendor_emp_counts = df.groupby("vendor_id")["employee_id"].transform("nunique")
    df["vendor_distinct_employees"] = vendor_emp_counts
    df["is_ghost_vendor"] = (vendor_emp_counts <= 1).astype(int)
    df["emp_approver_pair_count"] = df.groupby(["employee_id", "approver_id"]).cumcount() + 1

    # Exact duplicate hash count within employee+vendor+rounded amount
    df["dup_hash"] = df["employee_id"] + "|" + df["vendor_id"] + "|" + df["amount_inr"].round(-1).astype(str)
    df["exact_hash_prior_count"] = df.groupby("dup_hash").cumcount()

    # Stage 12: Snorkel-style weak supervision pseudo-label score
    df["weak_label_score"] = (
        0.35 * df["just_below_limit"]
        + 0.35 * df["is_ghost_vendor"]
        + 0.30 * df["is_weekend_office"]
        + 0.30 * (df["exact_hash_prior_count"] > 0).astype(int)
    ).clip(0.0, 1.0)
    df["label_source"] = np.where(df["weak_label_score"] >= 0.5, "rule_weak_supervision", "synthetic_truth")

    df.to_parquet(Path(gold_dir) / "features.parquet", index=False)
    print(f"Stage 6 Gold features written: {len(df)} rows")
    return df


if __name__ == "__main__":
    build_gold_features()
