@echo off
cd /d "%~dp0"
py -3 l1_ai_desktop.py
if errorlevel 1 (
  echo.
  echo Nie udalo sie uruchomic L1-AI Desktop.
  echo Sprawdz, czy Python 3 jest zainstalowany.
  pause
)
