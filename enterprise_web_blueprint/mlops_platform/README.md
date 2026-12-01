# Fraudulent Employee Expense Detection — Enterprise MLOps & Web Platform

Complete 32-stage enterprise implementation covering business foundation, synthetic 5-table ETL, preprocessing, EDA & statistical notebooks, Feast feature store, DVC reproducibility, 6-layer hybrid ML + Optuna + SHAP + Fairlearn, MLflow tracking & registry, FastAPI `/v1/` service with JWT RBAC, Prometheus/Grafana/Evidently drift monitoring, Terraform AWS infra, GitHub Actions CI/CD & CT, and a standalone interactive web portal.

## Folder Structure
```text
enterprise_web_blueprint/
├── website/                        # Standalone interactive Website (open index.html directly)
└── mlops_platform/                 # Complete 32-stage Python / MLOps / Cloud codebase
    ├── docs/                       # Stage 1, 11, 16, 28, 31 Docs (Domain, Data Dict, Model Card, Threat Model)
    ├── configs/                    # Stage 32 Multi-env configs (dev.yaml, qa.yaml, prod.yaml)
    ├── src/
    │   ├── data/                   # Stage 2-3 Synthetic 5-table generator & Bronze->Silver->Gold ETL
    │   ├── quality/                # Stage 10 Schema, referential integrity & quarantine gate
    │   ├── features/               # Stage 6 & 12 Point-in-time features & weak supervision
    │   ├── models/                 # Stage 9, 13-18 Split, 6-layer hybrid scorer, Optuna, SHAP, Fairlearn, MLflow
    │   ├── api/                    # Stage 19, 21, 22, 25, 29 FastAPI + RBAC + Prometheus + JSON audit log
    │   └── monitoring/             # Stage 23-27 PSI/KS drift monitor & CT trigger
    ├── feature_repo/               # Stage 8 Feast feature store definitions
    ├── notebooks/                  # Stage 4 & 5 EDA and Statistical Hypothesis Testing notebooks
    ├── infra/terraform/            # Stage 32 AWS S3, ECR, ECS Fargate, IAM, Secrets Manager IaC
    ├── .github/workflows/          # Stage 20 CI/CD and Continuous Training workflows
    ├── dvc.yaml                    # Stage 7 Reproducible DVC pipeline
    ├── Dockerfile                  # Stage 19 Multi-stage non-root container
    └── docker-compose.yml          # Local API + MLflow + Prometheus + Grafana stack
```

## Quick Start
1. **Launch the Website:** Open `../website/index.html` in any browser (or run `python3 -m http.server 8080` inside `website/`).
2. **Run the Python Pipeline:**
   ```bash
   pip install -r requirements.txt
   python src/data/generate_synthetic.py
   python src/data/etl_pipeline.py
   python src/quality/validate_data.py
   python src/features/build_features.py
   python src/models/train_pipeline.py
   uvicorn src.api.main:app --host 0.0.0.0 --port 8000
   ```
3. **Full Local MLOps Stack:** `docker-compose up --build`
