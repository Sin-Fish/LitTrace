@echo off
set ROOT=D:\Aeolyn\MaraudersMap\Work\Computer\project\AIReader
set LOG_DIR=%ROOT%\.e2e\logs
if not exist "%LOG_DIR%" mkdir "%LOG_DIR%"
set GRADLE_USER_HOME=%ROOT%\.gradle-home
set AI_SERVICE_BASE_URL=http://127.0.0.1:8000
set JAVA_HOME=D:\Aeolyn\DiagonAlley\Application\jdk
set PATH=%JAVA_HOME%\bin;%PATH%
cd /d "%ROOT%"
gradlew.bat :backend:bootRun --console=plain 1>"%LOG_DIR%\backend.out.log" 2>"%LOG_DIR%\backend.err.log"
