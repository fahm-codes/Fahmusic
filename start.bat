@echo off
title Fahmusic Server
cd /d "%~dp0"
if not exist "backend\.venv\Scripts\python.exe" (
  echo Creating virtual environment...
  python -m venv backend\.venv
)
backend\.venv\Scripts\pip install -q -r backend\requirements.txt
echo Starting Fahmusic at http://localhost:8000
backend\.venv\Scripts\python -m uvicorn backend.main:app --host 0.0.0.0 --port 8000
