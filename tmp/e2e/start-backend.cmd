@echo off
set ROOT=D:\Aeolyn\MaraudersMap\Work\Computer\project\AIReader
set LOG_DIR=%ROOT%\.e2e\logs
if not exist "%LOG_DIR%" mkdir "%LOG_DIR%"

set JAVA_HOME=D:\Aeolyn\DiagonAlley\Application\jdk
set PATH=%JAVA_HOME%\bin;%PATH%
set AI_SERVICE_BASE_URL=http://127.0.0.1:8000
set DB_URL=jdbc:h2:file:./.e2e/data/aireader;MODE=PostgreSQL;AUTO_SERVER=TRUE
set PAPER_UPLOAD_DIR=./.e2e/storage/papers

cd /d "%ROOT%"
"%JAVA_HOME%\bin\java.exe" -Dfile.encoding=UTF-8 -jar "%ROOT%\backend\build\libs\backend-0.1.0.jar" 1>"%LOG_DIR%\backend.out.log" 2>"%LOG_DIR%\backend.err.log"
