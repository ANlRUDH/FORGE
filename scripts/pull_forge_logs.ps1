# Pulls all agent-readable FORGE workout logs from your connected Android phone (Pixel 4 / emulator).
# Usage: .\scripts\pull_forge_logs.ps1 [-OutputDir .\logs] [-Device <serial>]
param(
    [string]$OutputDir = (Join-Path $PSScriptRoot "..\logs"),
    [string]$Device = ""
)

$ErrorActionPreference = "Stop"
New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null

$adbArgs = @()
if ($Device -ne "") { $adbArgs += @("-s", $Device) }

Write-Host "Checking connected devices..." -ForegroundColor Cyan
adb devices -l

$publicPath = "/sdcard/Documents/ForgeWorkout"
$fallbackPath = "/sdcard/Android/data/com.attan.forge/files/agent_export"

$target = $publicPath
$check = adb @adbArgs shell "ls -A $publicPath 2>/dev/null"
if (-not $check) {
    Write-Host "Public folder empty, trying app-external folder..." -ForegroundColor Yellow
    $target = $fallbackPath
}

Write-Host "Pulling FORGE logs from $target -> $OutputDir" -ForegroundColor Green
adb @adbArgs pull "$target/." "$OutputDir"

Write-Host "`nFiles pulled:" -ForegroundColor Cyan
Get-ChildItem $OutputDir | Format-Table Name, Length, LastWriteTime -AutoSize

$summary = Join-Path $OutputDir "FORGE_SUMMARY.md"
if (Test-Path $summary) {
    Write-Host "`n--- FORGE_SUMMARY.md (head) ---" -ForegroundColor Yellow
    Get-Content $summary -TotalCount 40
}
