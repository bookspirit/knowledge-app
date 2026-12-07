$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")

& .\gradlew.bat assembleDebug testDebugUnitTest assembleDebugAndroidTest "-Pknowledge.applicationIdSuffix=.uitest"
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}
