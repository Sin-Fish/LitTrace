@echo off
set ROOT=D:\Aeolyn\MaraudersMap\Work\Computer\project\AIReader
set LOG_DIR=%ROOT%\.e2e\logs
if not exist "%LOG_DIR%" mkdir "%LOG_DIR%"
cd /d "%ROOT%\frontend"
D:\Aeolyn\DiagonAlley\Application\Nodejs\npm.cmd run dev -- --host 0.0.0.0 --port 3000 1>"%LOG_DIR%\frontend.out.log" 2>"%LOG_DIR%\frontend.err.log"
