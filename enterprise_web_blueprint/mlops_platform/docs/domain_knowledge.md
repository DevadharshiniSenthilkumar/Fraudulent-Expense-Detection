# Stage 1: Domain Knowledge, Problem Statement, POC, SLA & SOW

## 1.1 Expense Lifecycle & Fraud Taxonomy
- **Lifecycle:** `Claim -> Submit -> Manager Approval -> Finance Audit -> Reimbursement`
- **Common Fraud Types:**
  1. **Duplicate Claims:** Same invoice submitted twice with shifted date (±3 days) or slightly modified amount (±2%).
  2. **Inflated Amounts:** Claims priced 1.5x–3.0x above the `(grade, category)` median norm.
  3. **Round-Number Amounts:** Suspicious exact multiples of ₹500/₹1,000 without itemized receipts.
  4. **Ghost Vendors:** Newly onboarded vendors billed by only a single employee.
  5. **Split Billing (Limit-Hugging):** Multiple claims kept at 95%–99% of the grade approval cap to bypass secondary sign-off.
  6. **Employee–Approver Collusion:** High-frequency employee–approver pairs with >97% instant approval rate.
  7. **Weekend / Holiday Office Claims:** Office-only categories (`Software`, `Office Supplies`) filed on non-working days.
  8. **Shared Bank Account:** Vendor payout account matching an employee payroll bank account.

## 1.2 Policy Rulebook (INR ₹)
| Category | L1 Median | Per-Diem Cap (L1) | Approval Limit (L1) | Receipt Required | Office-Only |
|---|---:|---:|---:|---:|---|
| Travel | ₹8,500 | ₹15,000 | ₹25,000 | ≥ ₹2,500 | No |
| Lodging | ₹6,200 | ₹10,000 | ₹20,000 | ≥ ₹2,500 | No |
| Meals | ₹1,200 | ₹2,500 | ₹5,000 | ≥ ₹2,500 | No |
| Software | ₹4,000 | ₹12,000 | ₹15,000 | ≥ ₹2,500 | Yes |
| Office Supplies | ₹1,800 | ₹6,000 | ₹10,000 | ≥ ₹2,500 | Yes |
| Client Entertainment | ₹5,500 | ₹12,000 | ₹15,000 | ≥ ₹2,500 | No |

*Grade multipliers:* `L1: 1.0x`, `L2: 1.25x`, `L3: 1.6x`, `L4: 2.1x`.

## 1.3 POC Scope & Exit Criteria
- **Scope:** One expense system, 6 categories, ~50k synthetic claims, batch + real-time `/v1/predict` API.
- **Out of Scope:** Live ERP write-back, production receipt OCR UI.
- **Exit Criteria:** Recall ≥ 80% on top 10% flagged claims; False-Positive Rate ≤ 15%.

## 1.4 SLA Matrix
| Metric | Target |
|---|---|
| API latency (p95) | < 200 ms |
| Batch of 100k claims | < 15 min |
| Availability | 99.5% |
| Model recall | ≥ 80% |
| Retraining cadence | Monthly, or on PSI > 0.20 drift alert |
| Incident response | P1 within 1 hour |

## 1.5 SOW Roles & Change Control
- **Roles:** Data Engineer, ML Engineer, Auditor SME, DevOps Engineer.
- **Change Control:** All rule threshold and fusion weight updates require PR review, fairness/latency gate validation, and MLflow registration.
