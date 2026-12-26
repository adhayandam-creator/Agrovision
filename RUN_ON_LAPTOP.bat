@echo off
setlocal
title AGROVISION Web Platform - Laptop
set "ROOT=%~dp0"
if "%ROOT:~-1%"=="\" set "ROOT=%ROOT:~0,-1%"
echo =================================================================
echo             LAUNCHING AGROVISION ON YOUR LAPTOP
echo =================================================================
echo.
echo Starting FastAPI Backend and opening http://127.0.0.1:8000 in your browser...
echo.
cd /d "%ROOT%\Data\agrovision"
"%ROOT%\Data\venv\Scripts\python.exe" run_agrovision.py
if errorlevel 1 (
    echo.
    echo [ERROR] Encountered an error starting AGROVISION.
    echo Press any key to exit...
    pause >nul
)
endlocal
