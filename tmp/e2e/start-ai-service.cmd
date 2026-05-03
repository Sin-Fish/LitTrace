@echo off
set ROOT=D:\Aeolyn\MaraudersMap\Work\Computer\project\AIReader
set LOG_DIR=%ROOT%\.e2e\logs
if not exist "%LOG_DIR%" mkdir "%LOG_DIR%"
cd /d "%ROOT%\ai-service"
C:\Python313\python.exe -m uvicorn app.main:app --host 0.0.0.0 --port 8000 1>"%LOG_DIR%\ai-service.out.log" 2>"%LOG_DIR%\ai-service.err.log"
