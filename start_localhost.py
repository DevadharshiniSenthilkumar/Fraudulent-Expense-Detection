"""One-command localhost launcher from the project root.
Runs FastAPI + Website on http://127.0.0.1:8000 (or falls back to static Website server).
"""
import functools
import http.server
import socketserver
import sys
import webbrowser
from pathlib import Path

ROOT = Path(__file__).resolve().parent
MLOPS_DIR = ROOT / "enterprise_web_blueprint" / "mlops_platform"
WEBSITE_DIR = ROOT / "enterprise_web_blueprint" / "website"

if str(MLOPS_DIR) not in sys.path:
    sys.path.insert(0, str(MLOPS_DIR))


def main() -> None:
    url = "http://127.0.0.1:8000"
    try:
        import uvicorn
        from src.api.main import app

        print(f"Starting AuditGuard FastAPI + Website at {url} (Docs: {url}/docs)")
        webbrowser.open(url)
        uvicorn.run(app, host="127.0.0.1", port=8000)
    except ImportError as exc:
        print(f"FastAPI/Uvicorn unavailable ({exc}); starting standalone Website at {url}")
        handler = functools.partial(http.server.SimpleHTTPRequestHandler, directory=str(WEBSITE_DIR))
        with socketserver.TCPServer(("127.0.0.1", 8000), handler) as httpd:
            webbrowser.open(url)
            print(f"Serving {WEBSITE_DIR} at {url} (Ctrl+C to stop)")
            httpd.serve_forever()


if __name__ == "__main__":
    main()
