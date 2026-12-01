"""Stage 2: Generate 5 relational expense tables with 3-5% 8-pattern fraud injection."""
import argparse
import hashlib
from pathlib import Path
import numpy as np
import pandas as pd


CATEGORIES = {
    "Travel": (8500.0, 15000.0, 25000.0, False),
    "Lodging": (6200.0, 10000.0, 20000.0, False),
    "Meals": (1200.0, 2500.0, 5000.0, False),
    "Software": (4000.0, 12000.0, 15000.0, True),
    "Office Supplies": (1800.0, 6000.0, 10000.0, True),
    "Client Entertainment": (5500.0, 12000.0, 15000.0, False),
}
GRADE_MULT = {"L1": 1.0, "L2": 1.25, "L3": 1.6, "L4": 2.1}


def _hash_pii(value: str) -> str:
    return hashlib.sha256(value.encode("utf-8")).hexdigest()[:16]


def generate_tables(n_claims: int = 50000, fraud_rate: float = 0.04, seed: int = 42, out_dir: str = "data/bronze") -> None:
    rng = np.random.default_rng(seed)
    out = Path(out_dir)
    out.mkdir(parents=True, exist_ok=True)

    depts = ["Sales", "Engineering", "Marketing", "Operations", "Finance"]
    grades = ["L1", "L2", "L3", "L4"]

    employees = pd.DataFrame({
        "employee_id": [f"EMP-{1000 + i}" for i in range(400)],
        "employee_name": [f"Employee_{i}" for i in range(400)],
        "department": rng.choice(depts, size=400),
        "grade": rng.choice(grades, size=400, p=[0.35, 0.35, 0.20, 0.10]),
        "bank_account_hash": [_hash_pii(f"EMP_ACC_{i}") for i in range(400)],
    })

    approvers = pd.DataFrame({
        "approver_id": [f"APR-{100 + i}" for i in range(40)],
        "department": rng.choice(depts, size=40),
        "approval_speed_hrs": rng.uniform(2.0, 48.0, size=40).round(1),
    })

    vendors = pd.DataFrame({
        "vendor_id": [f"VND-{100 + i}" for i in range(180)],
        "vendor_name": [f"Vendor_{i}_Corp" for i in range(180)],
        "vendor_age_days": rng.integers(120, 1500, size=180),
        "bank_account_hash": [_hash_pii(f"VND_ACC_{i}") for i in range(180)],
    })

    policies = pd.DataFrame([
        {
            "category": cat,
            "grade": g,
            "median_inr": vals[0] * GRADE_MULT[g],
            "per_diem_cap_inr": vals[1] * GRADE_MULT[g],
            "approval_limit_inr": vals[2] * GRADE_MULT[g],
            "receipt_threshold_inr": 2500.0,
            "is_office_only": vals[3],
        }
        for cat, vals in CATEGORIES.items()
        for g in grades
    ])

    cat_list = list(CATEGORIES.keys())
    base_dates = pd.to_datetime("2026-01-01") + pd.to_timedelta(rng.integers(0, 330, size=n_claims), unit="D")
    emp_sample = employees.sample(n=n_claims, replace=True, random_state=seed).reset_index(drop=True)
    vnd_sample = vendors.sample(n=n_claims, replace=True, random_state=seed + 1).reset_index(drop=True)
    apr_sample = approvers.sample(n=n_claims, replace=True, random_state=seed + 2).reset_index(drop=True)
    cats = rng.choice(cat_list, size=n_claims)

    amounts = np.array([
        max(150.0, CATEGORIES[c][0] * GRADE_MULT[g] * rng.lognormal(mean=0.0, sigma=0.35))
        for c, g in zip(cats, emp_sample["grade"])
    ]).round(2)

    claims = pd.DataFrame({
        "claim_id": [f"CLM-{100000 + i}" for i in range(n_claims)],
        "employee_id": emp_sample["employee_id"],
        "vendor_id": vnd_sample["vendor_id"],
        "approver_id": apr_sample["approver_id"],
        "category": cats,
        "amount_inr": amounts,
        "currency": "INR",
        "claim_date": base_dates,
        "submit_date": base_dates + pd.to_timedelta(rng.integers(0, 10, size=n_claims), unit="D"),
        "has_receipt": rng.random(size=n_claims) > 0.05,
        "description": [f"{c} business expense claim" for c in cats],
        "is_fraud": 0,
        "fraud_pattern": "none",
    })

    # Inject 8 enterprise fraud patterns at configured rate (3-5%)
    n_fraud = int(n_claims * fraud_rate)
    fraud_indices = rng.choice(claims.index, size=n_fraud, replace=False)
    patterns = [
        "duplicate_shifted", "inflated_amount", "round_number", "ghost_vendor",
        "split_limit_hugging", "collusion_pair", "weekend_office", "shared_bank_account"
    ]
    for i, idx in enumerate(fraud_indices):
        pat = patterns[i % len(patterns)]
        claims.loc[idx, ["is_fraud", "fraud_pattern"]] = [1, pat]
        g = emp_sample.loc[idx, "grade"]
        cat = claims.loc[idx, "category"]
        limit = CATEGORIES[cat][2] * GRADE_MULT[g]

        if pat == "duplicate_shifted" and idx > 0:
            claims.loc[idx, "employee_id"] = claims.loc[idx - 1, "employee_id"]
            claims.loc[idx, "vendor_id"] = claims.loc[idx - 1, "vendor_id"]
            claims.loc[idx, "amount_inr"] = round(float(claims.loc[idx - 1, "amount_inr"]) * 1.01, 2)
            claims.loc[idx, "claim_date"] = claims.loc[idx - 1, "claim_date"] + pd.Timedelta(days=2)
        elif pat == "inflated_amount":
            claims.loc[idx, "amount_inr"] = round(float(claims.loc[idx, "amount_inr"]) * rng.uniform(1.7, 3.0), 2)
        elif pat == "round_number":
            claims.loc[idx, "amount_inr"] = float(max(3000, round(claims.loc[idx, "amount_inr"] / 1000) * 1000))
            claims.loc[idx, "has_receipt"] = False
        elif pat == "ghost_vendor":
            claims.loc[idx, "vendor_id"] = f"VND-GHOST-{i % 25}"
        elif pat == "split_limit_hugging":
            claims.loc[idx, "amount_inr"] = round(limit * rng.uniform(0.955, 0.992), 2)
        elif pat == "collusion_pair":
            claims.loc[idx, "approver_id"] = "APR-100"
            claims.loc[idx, "amount_inr"] = round(float(claims.loc[idx, "amount_inr"]) * 1.8, 2)
        elif pat == "weekend_office":
            claims.loc[idx, "category"] = "Office Supplies"
            d = claims.loc[idx, "claim_date"]
            claims.loc[idx, "claim_date"] = d + pd.Timedelta(days=(6 - d.dayofweek))
            claims.loc[idx, "has_receipt"] = False
        elif pat == "shared_bank_account":
            claims.loc[idx, "vendor_id"] = "VND-SHARED-1"

    employees.to_csv(out / "employees.csv", index=False)
    vendors.to_csv(out / "vendors.csv", index=False)
    approvers.to_csv(out / "approvers.csv", index=False)
    policies.to_csv(out / "policies.csv", index=False)
    claims.to_csv(out / "claims.csv", index=False)
    print(f"Generated {n_claims} claims ({n_fraud} fraud = {fraud_rate:.1%}) into {out}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--rows", type=int, default=50000)
    parser.add_argument("--fraud-rate", type=float, default=0.04)
    parser.add_argument("--out-dir", type=str, default="data/bronze")
    args = parser.parse_args()
    generate_tables(args.rows, args.fraud_rate, out_dir=args.out_dir)
