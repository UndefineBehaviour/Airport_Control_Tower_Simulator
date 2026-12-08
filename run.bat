@echo off
rem One-click launcher: starts the web server and opens the browser.
cd /d "%~dp0"
start "" cmd /c "timeout /t 10 /nobreak >nul & start http://localhost:8080"
mvn spring-boot:run
