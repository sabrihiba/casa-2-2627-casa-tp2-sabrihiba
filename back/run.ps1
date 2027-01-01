#requires -Version 5.1
$ErrorActionPreference = 'Stop'
Push-Location -LiteralPath $PSScriptRoot
try {
    Write-Host 'Demarrage du backend MeetMe. La configuration locale est chargee automatiquement.'
    & .\gradlew.bat run
    if ($LASTEXITCODE -ne 0) { throw 'Le backend MeetMe a termine en erreur.' }
} finally {
    Pop-Location
}
