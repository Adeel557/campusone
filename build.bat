@echo off
setlocal EnableDelayedExpansion
cd /d "%~dp0"

if not exist "lib\postgresql-42.7.4.jar" (
  echo [CampusOne] Dependencies were not found in the lib folder.
  if not "%C1_NOPAUSE%"=="1" pause
  exit /b 1
)

if not exist "target\classes" mkdir "target\classes"
if exist "target\sources.txt" del "target\sources.txt"
rem Quote each source path and use forward slashes so javac's argument file
rem works even when the project lives in a folder whose path contains spaces.
for /r "src\main\java" %%f in (*.java) do (
  set "C1_SRC=%%f"
  echo "!C1_SRC:\=/!">>"target\sources.txt"
)

xcopy /E /I /Y /Q "src\main\resources\*" "target\classes\" >nul

echo [CampusOne] Compiling sources...
javac -encoding UTF-8 -cp "lib\*" -d "target\classes" "@target\sources.txt"
if errorlevel 1 (
  echo.
  echo [CampusOne] Build FAILED. Review the compiler messages above.
  if not "%C1_NOPAUSE%"=="1" pause
  exit /b 1
)
echo [CampusOne] Build succeeded. Classes are in target\classes.
if not "%C1_NOPAUSE%"=="1" pause
endlocal
