#requires -Version 5.1
param([switch]$SansGemini)

$ErrorActionPreference = 'Stop'
Push-Location -LiteralPath $PSScriptRoot
try {
    $java = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/java.exe' } else {
        (Get-Command java -ErrorAction SilentlyContinue).Source
    }
    if (!$java -or !(Test-Path -LiteralPath $java)) {
        throw 'Installez un JDK 21 et configurez JAVA_HOME ou le PATH.'
    }

    & .\gradlew.bat --quiet setupLocal | Tee-Object -Variable setupOutput | Out-Host
    if ($LASTEXITCODE -ne 0) { throw 'La preparation de MeetMe a echoue.' }
    if ($SansGemini -or $setupOutput -notcontains 'MEETME_GEMINI_ABSENT') { return }

    $choice = Read-Host 'Activer Gemini maintenant ? [o/N]'
    if ($choice -notmatch '^(o|oui)$') { return }

    $secret = Read-Host 'Cle Gemini' -AsSecureString
    if (!$secret.Length) { return }
    $buffer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secret)
    $previous = $env:GEMINI_API_KEY
    try {
        $env:GEMINI_API_KEY = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($buffer)
        & .\gradlew.bat --quiet setupLocal | Out-Host
        if ($LASTEXITCODE -ne 0) { throw 'Impossible de sauvegarder la cle Gemini.' }
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($buffer)
        $secret.Dispose()
        $env:GEMINI_API_KEY = $previous
    }
} finally {
    Pop-Location
}
