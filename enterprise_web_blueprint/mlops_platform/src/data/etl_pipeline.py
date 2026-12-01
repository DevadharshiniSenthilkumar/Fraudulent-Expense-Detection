"""Stage 2 & 3: Idempotent Bronze -> Silver ETL & sklearn preprocessing pipeline."""
import logging
from pathlib import Path
import numpy as np
import pandas as pd
from sklearn.compose import ColumnTransformer
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.preprocessing import OneHotEncoder, StandardScaler

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
FX_TO_INR = {"INR": 1.0, "USD": 84.0, "EUR": 91.0}


def run_etl(bronze_dir: str = "data/bronze", silver_dir: str = "data/silver") -> pd.DataFrame:
    bronze, silver = Path(bronze_dir), Path(silver_dir)
    silver.mkdir(parents=True, exist_ok=True)

    claims = pd.read_csv(bronze / "claims.csv", parse_dates=["claim_date", "submit_date"])
    employees = pd.read_csv(bronze / "employees.csv")
    policies = pd.read_csv(bronze / "policies.csv")

    # Standardize currency, flag missing receipts (never drop outliers!), compute log1p
    claims["amount_inr"] = claims["amount_inr"] * claims["currency"].map(FX_TO_INR).fillna(1.0)
    claims["missing_receipt_flag"] = (~claims["has_receipt"].astype(bool)).astype(int)
    claims["log_amount"] = np.log1p(claims["amount_inr"].clip(lower=0.0))
    claims["description_clean"] = claims["description"].fillna("").str.lower().str.strip()

    # Join employee & policy reference metadata
    df = claims.merge(employees[["employee_id", "department", "grade"]], on="employee_id", how="left")
    df = df.merge(policies, on=["category", "grade"], how="left")
    df["year_month"] = df["claim_date"].dt.to_period("M").astype(str)

    df.to_parquet(silver / "claims_silver.parquet", index=False)
    logging.info("Silver ETL wrote %d rows to %s", len(df), silver / "claims_silver.parquet")
    return df


def build_preprocessor() -> ColumnTransformer:
    return ColumnTransformer(
        transformers=[
            ("num", StandardScaler(), ["log_amount", "missing_receipt_flag"]),
            ("cat", OneHotEncoder(handle_unknown="ignore"), ["category", "department", "grade"]),
            ("txt", TfidfVectorizer(max_features=64), "description_clean"),
        ]
    )


if __name__ == "__main__":
    run_etl()
