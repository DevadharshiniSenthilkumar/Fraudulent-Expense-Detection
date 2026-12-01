@echo off
cd /d "%~dp0"
echo Starting AuditGuard FastAPI + Website on http://127.0.0.1:8000 ...
start "" http://127.0.0.1:8000
python run_server.py
pause
