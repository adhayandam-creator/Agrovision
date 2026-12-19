@echo off
setlocal
title AGROVISION - Full Stack Launcher
cd /d "%~dp0"

echo ============================================================
echo   AGROVISION - Starting All 3 Services
echo   1. WhatsApp Bridge (port 8005)
echo   2. FastAPI Backend  (port 8000)
echo   3. Web Frontend     (port 3000)
echo ============================================================
echo.

if not exist "%~dp0Data\venv\Scripts\python.exe" (
    echo [ERROR] Python virtualenv not found at Data\venv\Scripts\python.exe
    pause
    exit /b 1
)

where node >nul 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo [WARNING] Node.js not found on PATH. WhatsApp Bridge on port 8005 will not start.
) else (
    netstat -ano | findstr /R ":8005 .*LISTENING" >nul
    if %ERRORLEVEL% NEQ 0 (
        echo [1/3] Starting WhatsApp Bridge on http://127.0.0.1:8005 ...
        start "AGROVISION WhatsApp Bridge (8005)" /D "%~dp0whatsapp_bridge" cmd /k "node server.js"
    ) else (
        echo [1/3] WhatsApp Bridge already running on port 8005.
    )
)

netstat -ano | findstr /R ":8000 .*LISTENING" >nul
if %ERRORLEVEL% NEQ 0 (
    echo [2/3] Starting FastAPI AI Backend on http://localhost:8000 ...
    start "AGROVISION FastAPI Backend (8000)" /D "%~dp0Data\agrovision" cmd /k "..\venv\Scripts\python.exe -m uvicorn app.main:app --host 0.0.0.0 --port 8000"
) else (
    echo [2/3] FastAPI Backend already running on port 8000.
)

netstat -ano | findstr /R ":3000 .*LISTENING" >nul
if %ERRORLEVEL% NEQ 0 (
    echo [3/3] Starting Web Frontend on http://localhost:3000 ...
    start "AGROVISION Web Frontend (3000)" /D "%~dp0prototype" cmd /k "..\Data\venv\Scripts\python.exe -m http.server 3000"
) else (
    echo [3/3] Web Frontend already running on port 3000.
)

echo.
echo Waiting for services to initialize...
timeout /t 4 /nobreak >nul
echo Opening http://localhost:3000 ...
start "" "http://localhost:3000"

echo.
echo All AGROVISION services launched. Close the individual service windows to stop them.
endlocal
