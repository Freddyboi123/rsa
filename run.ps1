# Compiles and starts the RSA Secret Messenger: .\run.ps1
# Then open http://localhost:8080 (the browser opens by itself). Stop with Ctrl+C.
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

# Find a JDK: PATH, JAVA_HOME or the newest one in ~/.jdks (IntelliJ downloads)
$bin = ""
if (-not (Get-Command javac -ErrorAction SilentlyContinue)) {
    if ($env:JAVA_HOME) { $bin = "$env:JAVA_HOME\bin\" }
    else {
        $jdk = Get-ChildItem "$HOME\.jdks" -Directory | Sort-Object Name -Descending | Select-Object -First 1
        $bin = "$($jdk.FullName)\bin\"
    }
}

$sources = (Get-ChildItem src\main\java -Recurse -Filter *.java).FullName
& "${bin}javac" -encoding UTF-8 -d out $sources
& "${bin}java" -cp out server.MessengerServer
