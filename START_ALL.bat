@echo off
setlocal enabledelayedexpansion
title AGROVISION - Full Stack Launcher

set "ROOT=%~dp0"
if "%ROOT:~-1%"=="\" set "ROOT=%ROOT:~0,-1%"
set "PY_EXE=%ROOT%\Data\venv\Scripts\python.exe"

echo ============================================================
echo   AGROVISION - Starting All 3 Services
echo   1. WhatsApp Bridge (port 8005)
echo   2. FastAPI Backend  (port 8000)
echo   3. Web Frontend     (port 3000)
echo ============================================================
echo.

if not exist "%PY_EXE%" (
    echo [ERROR] Python virtualenv not found at: "%PY_EXE%"
    pause
    exit /b 1
)

:: Locate Node.js even if PATH has not refreshed in Explorer
set "NODE_EXE=node"
where node >nul 2>nul
if errorlevel 1 (
    if exist "%ProgramFiles%\nodejs\node.exe" (
        set "NODE_EXE=%ProgramFiles%\nodejs\node.exe"
    ) else (
        set "NODE_EXE="
    )
)

:: [1/3] WhatsApp Bridge (8005)
if not defined NODE_EXE (
    echo [WARNING] Node.js not found. Skipping WhatsApp Bridge on port 8005.
) else (
    netstat -ano -p TCP | findstr "LISTENING" | findstr /C:":8005 " >nul 2>nul
    if errorlevel 1 (
        echo [1/3] Starting WhatsApp Bridge on http://127.0.0.1:8005 ...
        start "AGROVISION WhatsApp Bridge (8005)" /D "%ROOT%\whatsapp_bridge" cmd /k ""!NODE_EXE!" server.js"
    ) else (
        echo [1/3] WhatsApp Bridge already running on port 8005.
    )
)

:: [2/3] FastAPI AI Backend (8000)
netstat -ano -p TCP | findstr "LISTENING" | findstr /C:":8000 " >nul 2>nul
if errorlevel 1 (
    echo [2/3] Starting FastAPI AI Backend on http://localhost:8000 ...
    start "AGROVISION FastAPI Backend (8000)" /D "%ROOT%\Data\agrovision" cmd /k ""%PY_EXE%" -m uvicorn app.main:app --host 0.0.0.0 --port 8000"
) else (
    echo [2/3] FastAPI Backend already running on port 8000.
)

:: [3/3] Web Frontend (3000)
netstat -ano -p TCP | findstr "LISTENING" | findstr /C:":3000 " >nul 2>nul
if errorlevel 1 (
    echo [3/3] Starting Web Frontend on http://localhost:3000 ...
    start "AGROVISION Web Frontend (3000)" /D "%ROOT%\prototype" cmd /k ""%PY_EXE%" -m http.server 3000"
) else (
    echo [3/3] Web Frontend already running on port 3000.
)

echo.
echo Waiting for FastAPI Backend (port 8000) to finish loading...
set "BACKEND_READY=0"
for /L %%i in (1,1,20) do (
    if "!BACKEND_READY!"=="0" (
        netstat -ano -p TCP | findstr "LISTENING" | findstr /C:":8000 " >nul 2>nul
        if not errorlevel 1 (
            set "BACKEND_READY=1"
        ) else (
            ping -n 2 127.0.0.1 >nul
        )
    )
)

if "!BACKEND_READY!"=="1" (
    echo Backend is ready on port 8000.
) else (
    echo [NOTE] Backend is still initializing TensorFlow in its window; give it a few more seconds.
)

echo Opening http://localhost:3000 ...
start "" "http://localhost:3000"

echo.
echo All AGROVISION services launched. Close the individual service windows to stop them.
endlocal
