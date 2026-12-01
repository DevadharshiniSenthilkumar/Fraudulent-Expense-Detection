"""Stages 23, 24, 26, 27: PSI & KS Drift Detection triggering Continuous Retraining."""
import numpy as np
from scipy.stats import ks_2samp


def compute_psi(expected: np.ndarray, actual: np.ndarray, bins: int = 10) -> float:
    quantiles = np.linspace(0, 100, bins + 1)
    edges = np.percentile(expected, quantiles)
    edges[0], edges[-1] = -np.inf, np.inf
    exp_pct = np.clip(np.histogram(expected, bins=edges)[0] / len(expected), 1e-4, 1.0)
    act_pct = np.clip(np.histogram(actual, bins=edges)[0] / len(actual), 1e-4, 1.0)
    return float(np.sum((act_pct - exp_pct) * np.log(act_pct / exp_pct)))


def check_drift(baseline_scores: np.ndarray, current_scores: np.ndarray, psi_threshold: float = 0.20) -> dict:
    psi = compute_psi(baseline_scores, current_scores)
    ks_stat, ks_p = ks_2samp(baseline_scores, current_scores)
    alert = psi > psi_threshold
    return {
        "psi": round(psi, 4),
        "ks_statistic": round(float(ks_stat), 4),
        "ks_p_value": round(float(ks_p), 6),
        "drift_alert": alert,
        "recommended_action": "TRIGGER_CT_RETRAIN" if alert else "OK",
    }
