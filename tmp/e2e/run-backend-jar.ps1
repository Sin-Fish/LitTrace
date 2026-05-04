$root = "D:\Aeolyn\MaraudersMap\Work\Computer\project\AIReader"
$logDir = Join-Path $root ".e2e\logs"

New-Item -ItemType Directory -Force -Path $logDir | Out-Null

$env:AI_SERVICE_BASE_URL = "http://127.0.0.1:8000"
$env:DB_URL = "jdbc:h2:file:./.e2e/data/aireader;MODE=PostgreSQL;AUTO_SERVER=TRUE"
$env:PAPER_UPLOAD_DIR = "./.e2e/storage/papers"

Set-Location $root

& "D:\Aeolyn\DiagonAlley\Application\jdk\bin\java.exe" `
    "-Dfile.encoding=UTF-8" `
    "-jar" `
    "$root\backend\build\libs\backend-0.1.0.jar" `
    *> (Join-Path $logDir "backend-ps.log")
