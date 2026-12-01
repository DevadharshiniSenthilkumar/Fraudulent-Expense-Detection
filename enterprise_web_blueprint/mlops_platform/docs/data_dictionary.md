# Stage 11: Data Dictionary, Lineage & PII Masking

## Lineage
`Synthetic/ERP Source -> Bronze (raw CSV) -> Silver (cleaned Parquet + Pandera gate) -> Gold (point-in-time features) -> Feast Offline/Online -> 6-Layer Hybrid Model`

## Column Catalog
| Table | Column | Type | Owner | PII | Sensitivity | Handling |
|---|---|---|---|---|---|---|
| employees | employee_id | string | HR Data Eng | No | Internal | Join key |
| employees | employee_name | string | HR Data Eng | Yes | Confidential | SHA-256 masked before ML |
| employees | bank_account_hash | string | Payroll Ops | Yes | Restricted | HMAC-SHA256 salted |
| employees | department | string | HR Data Eng | No | Internal | One-hot / group fairness |
| employees | grade | string | HR Data Eng | No | Internal | Policy multiplier |
| vendors | vendor_id | string | AP Ops | No | Internal | Target encoded |
| vendors | bank_account_hash | string | AP Ops | Yes | Restricted | Cross-checked vs employee hash |
| claims | claim_id | string | Expense Platform | No | Internal | Primary key (unique) |
| claims | amount_inr | float64 | Expense Platform | No | Confidential | log1p transform; outliers retained |
| claims | description | string | Expense Platform | No | Internal | Lowercased TF-IDF |
| claims | has_receipt | bool | Expense Platform | No | Internal | Missingness flagged explicitly |
| claims | is_fraud | int8 | Audit Ops | No | Restricted | Ground truth / HITL label |
