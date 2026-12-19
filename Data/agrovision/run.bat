@echo off
title AGROVISION - AI Crop Health Platform
cd /d "%~dp0"
echo ========================================================
echo   Launching AGROVISION Platform...
echo ========================================================
"..\venv\Scripts\python.exe" run_agrovision.py
pause
