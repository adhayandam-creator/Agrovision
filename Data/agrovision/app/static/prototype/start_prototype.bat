@echo off
title Future Agritech - Prototype Launcher
echo ============================================================
echo   FUTURE AGRITECH PROTOTYPE (React 18 + Three.js)
echo   Theme: TeamHub Minimalist SaaS
echo   Palette: #C0C78C, #A6B37D, #FEFAE0, #B99470
echo ============================================================
echo.
echo Starting local prototype web server on http://localhost:3000 ...
start http://localhost:3000

where python >nul 2>nul
if %ERRORLEVEL% EQU 0 (
    echo Using Python HTTP Server...
    python -m http.server 3000
    goto end
)

where npx >nul 2>nul
if %ERRORLEVEL% EQU 0 (
    echo Using NPX Serve...
    npx serve . -p 3000
    goto end
)

echo Neither python nor npx was detected. Opening index.html directly in your default browser...
start index.html

:end
