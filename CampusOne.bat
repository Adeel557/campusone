@echo off
rem CampusOne one-click launcher: starts the project-local PostgreSQL cluster,
rem builds the project if needed, then opens the desktop application.
setlocal
cd /d "%~dp0"

powershell -NoProfile -ExecutionPolicy Bypass -File "scripts\start-db.ps1"
if errorlevel 1 (
  echo.
  echo [CampusOne] Could not start the local database. Keep this window open for details.
  pause
  exit /b 1
)

if not exist "target\classes\edu\campusone\Main.class" (
  set C1_NOPAUSE=1
  call build.bat
  if errorlevel 1 (
    echo.
    echo [CampusOne] Build failed, cannot start the application.
    pause
    exit /b 1
  )
)

start "" javaw -cp "target\classes;lib\*" edu.campusone.Main
endlocal
