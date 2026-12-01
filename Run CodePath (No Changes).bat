@echo off
cd /d "%~dp0"

where javaw >nul 2>nul
if errorlevel 1 (
  echo Java was not found on PATH.
  pause
  exit /b 1
)

if not exist "target\classes\com\pylo\app\MainApp.class" (
  echo No compiled app found. Run "Run CodePath (After Updates).bat" first.
  pause
  exit /b 1
)

if not exist "target\runtime-classpath.txt" (
  echo Missing target\runtime-classpath.txt. Run "Run CodePath (After Updates).bat" first.
  pause
  exit /b 1
)

set "CP="
set /p CP=<target\runtime-classpath.txt
if not defined CP (
  echo Could not read target\runtime-classpath.txt
  pause
  exit /b 1
)

echo Starting CodePath...
start "" javaw --module-path "%CP%" --add-modules javafx.controls,javafx.fxml,javafx.graphics,javafx.base,org.kordamp.ikonli.javafx,org.kordamp.ikonli.feather,org.kordamp.ikonli.core -cp "%~dp0target\classes" com.pylo.app.MainApp
