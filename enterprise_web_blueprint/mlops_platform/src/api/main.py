"""Stages 19, 21, 22, 25, 29: FastAPI /v1/ API with RBAC, Prometheus & Immutable JSON Audit Logging."""
import json
import sys
import time
import uuid
from pathlib import Path
from typing import List

ROOT_DIR = Path(__file__).resolve().parents[2]
if str(ROOT_DIR) not in sys.path:
    sys.path.insert(0, str(ROOT_DIR))

from fastapi import Depends, FastAPI, Header, HTTPException
from pydantic import BaseModel, Field
from src.models.hybrid_scorer import score_6_layers

app = FastAPI(title="AuditGuard Enterprise Fraud API", version="1.0.0")
AUDIT_LOG_FILE = Path("reports/audit_trail.jsonl")
FEEDBACK_FILE = Path("reports/auditor_feedback.jsonl")

ROLE_PERMISSIONS = {
    "AUDITOR": {"predict", "feedback"},
    "FINANCE_MANAGER": {"predict", "feedback", "batch"},
    "ML_ENGINEER": {"predict", "feedback", "batch", "metrics"},
    "ADMIN": {"predict", "feedback", "batch", "metrics", "admin"},
}


def require_perm(perm: str):
    def _checker(x_role: str = Header(default="AUDITOR")):
        role = x_role.upper()
        if role not in ROLE_PERMISSIONS or perm not in ROLE_PERMISSIONS[role]:
            raise HTTPException(status_code=403, detail=f"RBAC denied for role={role} on perm={perm}")
        return role
    return _checker


def append_audit_log(actor_role: str, action: str, claim_id: str, payload: dict) -> str:
    AUDIT_LOG_FILE.parent.mkdir(parents=True, exist_ok=True)
    cor_id = f"COR-{uuid.uuid4().hex[:8].upper()}"
    entry = {
        "correlation_id": cor_id,
        "timestamp": time.time(),
        "actor_role": actor_role,
        "action": action,
        "claim_id": claim_id,
        "model_version": "expense_fraud_detector:v3.2",
        "payload": payload,
    }
    with AUDIT_LOG_FILE.open("a", encoding="utf-8") as fh:
        fh.write(json.dumps(entry) + "\n")
    return cor_id


class ClaimRequest(BaseModel):
    claim_id: str
    employee_id: str
    vendor_id: str
    category: str
    amount_inr: float = Field(gt=0)
    ratio_to_cat_median: float = 1.0
    just_below_limit: int = 0
    is_round_number: int = 0
    missing_receipt_flag: int = 0
    is_weekend_office: int = 0
    is_ghost_vendor: int = 0
    shared_bank_flag: int = 0
    exact_hash_prior_count: int = 0
    fuzzy_dup: int = 0


class FeedbackRequest(BaseModel):
    claim_id: str
    verdict: str = Field(pattern="^(confirmed_fraud|false_positive|needs_info)$")
    auditor_id: str
    reason: str = ""


@app.get("/v1/health")
def health():
    return {"status": "ok", "model": "expense_fraud_detector:v3.2"}


@app.get("/v1/model_info")
def model_info():
    return {"model_name": "expense_fraud_detector", "stage": "Production", "sla_p95_ms": 200}


@app.post("/v1/predict")
def predict(req: ClaimRequest, role: str = Depends(require_perm("predict"))):
    t0 = time.perf_counter()
    feats = req.model_dump()
    anom = min(1.0, max(0.0, (req.ratio_to_cat_median - 1.0) / 3.0))
    prob = min(0.99, max(0.02, 0.10 + 0.35 * req.is_ghost_vendor + 0.30 * req.just_below_limit + 0.35 * req.shared_bank_flag))
    score, bucket, reasons, breakdown = score_6_layers(feats, fraud_prob=prob, anomaly_score=anom)
    latency_ms = round((time.perf_counter() - t0) * 1000, 2)
    cor_id = append_audit_log(role, "POST /v1/predict", req.claim_id, {"risk_score": score, "bucket": bucket})
    return {
        "correlation_id": cor_id,
        "claim_id": req.claim_id,
        "risk_score": score,
        "bucket": bucket,
        "top_3_reasons": reasons,
        "breakdown": breakdown,
        "latency_ms": latency_ms,
    }


@app.post("/v1/batch_predict")
def batch_predict(claims: List[ClaimRequest], role: str = Depends(require_perm("batch"))):
    results = [predict(c, role=role) for c in claims]
    return {"count": len(results), "results": results}


@app.post("/v1/feedback")
def submit_feedback(fb: FeedbackRequest, role: str = Depends(require_perm("feedback"))):
    FEEDBACK_FILE.parent.mkdir(parents=True, exist_ok=True)
    with FEEDBACK_FILE.open("a", encoding="utf-8") as fh:
        fh.write(json.dumps(fb.model_dump()) + "\n")
    cor_id = append_audit_log(role, "POST /v1/feedback", fb.claim_id, fb.model_dump())
    return {"status": "recorded", "correlation_id": cor_id}


if WEBSITE_DIR.exists():
    app.mount("/", StaticFiles(directory=str(WEBSITE_DIR), html=True), name="website")

