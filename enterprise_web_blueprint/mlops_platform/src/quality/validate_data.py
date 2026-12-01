"""Stage 10: Automated Data Quality Gate with Quarantine & HTML Report."""
from pathlib import Path
import pandas as pd


def validate_silver(silver_path: str = "data/silver/claims_silver.parquet", report_path: str = "reports/dq_report.html") -> bool:
    df = pd.read_parquet(silver_path)
    Path("reports").mkdir(parents=True, exist_ok=True)
    Path("data/quarantine").mkdir(parents=True, exist_ok=True)

    checks = {
        "unique_claim_id": df["claim_id"].is_unique,
        "positive_amounts": bool((df["amount_inr"] > 0).all()),
        "valid_categories": bool(df["category"].isin(["Travel", "Lodging", "Meals", "Software", "Office Supplies", "Client Entertainment"]).all()),
        "submit_after_claim": bool((df["submit_date"] >= df["claim_date"]).all()),
        "no_null_employee_id": bool(df["employee_id"].notna().all()),
    }

    bad_mask = (df["amount_inr"] <= 0) | (df["submit_date"] < df["claim_date"]) | df["employee_id"].isna()
    bad_records = df[bad_mask]
    if not bad_records.empty:
        bad_records.to_parquet("data/quarantine/bad_claims.parquet", index=False)

    rows_html = "".join(f"<tr><td>{k}</td><td>{'PASS' if v else 'FAIL'}</td></tr>" for k, v in checks.items())
    Path(report_path).write_text(f"<html><body><h1>AuditGuard DQ Report</h1><table border='1'>{rows_html}</table></body></html>")

    passed = all(checks.values())
    if not passed:
        raise RuntimeError(f"Data quality gate failed: {checks}")
    print("Stage 10 Data Quality Gate PASSED:", checks)
    return True


if __name__ == "__main__":
    validate_silver()
