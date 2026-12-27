@echo off
setlocal
cd /d "%~dp0"

powershell -NoProfile -ExecutionPolicy Bypass -File "scripts\start-db.ps1"
if errorlevel 1 (
  echo.
  echo [CampusOne] The local PostgreSQL server could not be started. See the message above.
  if not "%C1_NOPAUSE%"=="1" pause
  exit /b 1
)

if not exist "target\classes\edu\campusone\Main.class" (
  set C1_NOPAUSE=1
  call build.bat
  if errorlevel 1 (
    echo.
    echo [CampusOne] Build failed, cannot start the application.
    if not "%C1_NOPAUSE%"=="1" pause
    exit /b 1
  )
)

echo [CampusOne] Starting CampusOne...
java -cp "target\classes;lib\*" edu.campusone.Main
if errorlevel 1 (
  echo.
  echo [CampusOne] The application exited with an error.
  pause
)
endlocal
