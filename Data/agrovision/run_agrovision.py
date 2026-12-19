import os
import sys
import webbrowser
import threading
import time
from pathlib import Path
import uvicorn

BASE_DIR = Path(__file__).resolve().parent
sys.path.insert(0, str(BASE_DIR))

def open_browser():
    time.sleep(1.5)
    webbrowser.open("http://127.0.0.1:8000")

def main():
    print("=" * 60)
    print("   AGROVISION — AI-Powered Crop Health Intelligence Platform")
    print("=" * 60)
    print("Serving on http://0.0.0.0:8000 (Local and Wi-Fi LAN)")
    print("Press Ctrl+C to terminate.")

    # Launch browser thread
    threading.Thread(target=open_browser, daemon=True).start()

    # Run Uvicorn server
    uvicorn.run(
        "app.main:app",
        host="0.0.0.0",
        port=8000,
        reload=False,
        log_level="info",
    )

if __name__ == "__main__":
    main()
