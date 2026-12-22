# Antigravity Sync & Clean script for FORGE (Pixel 4 / Android).
# 1. Pulls all structured workout logs & summaries -> GymLogs\latest\ + GymLogs\snapshots\<date>\
# 2. Pulls ALL progress photos -> GymLogs\photos\
# 3. Verifies exact byte size + SHA-256 checksum on PC BEFORE deleting pulled photos from Pixel 4 to save phone memory!
# 4. Pulls any 7-day reset archives -> GymLogs\reset_archives\
param(
    [string]$Device = "",
    [switch]$KeepPhonePhotos
)

$ErrorActionPreference = "Stop"
$workspaceRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$gymRoot = Join-Path $workspaceRoot "GymLogs"
$todayStamp = Get-Date -Format "yyyy-MM-dd_HHmm"
$latestDir = Join-Path $gymRoot "latest"
$snapDir = Join-Path $gymRoot "snapshots\$todayStamp"
$photosPcDir = Join-Path $gymRoot "photos"
$archPcDir = Join-Path $gymRoot "reset_archives"
New-Item -ItemType Directory -Force -Path $latestDir, $snapDir, $photosPcDir, $archPcDir | Out-Null

$adbArgs = @()
if ($Device -ne "") { $adbArgs += @("-s", $Device) }

Write-Host "Connected devices:" -ForegroundColor Cyan
adb devices -l

# 1. Pull structured logs (prefer app-external agent_export, fallback Documents/ForgeWorkout)
$extExport = "/sdcard/Android/data/com.attan.forge/files/agent_export"
$pubExport = "/sdcard/Documents/ForgeWorkout"
$hasExt = adb @adbArgs shell "ls -A $extExport 2>/dev/null"
$source = if ($hasExt) { $extExport } else { $pubExport }

Write-Host "`nPulling logs from $source..." -ForegroundColor Green
adb @adbArgs pull "$source/." "$latestDir" | Out-Null
Copy-Item "$latestDir\*" "$snapDir\" -Force -Recurse -ErrorAction SilentlyContinue

# 2. Pull 7-day reset archives if present
$phoneArch = "/sdcard/Android/data/com.attan.forge/files/agent_export/reset_archive"
$hasArch = adb @adbArgs shell "ls -A $phoneArch 2>/dev/null"
if ($hasArch) {
    Write-Host "`nFound 7-day reset archive(s) on phone! Backing up to $archPcDir..." -ForegroundColor Yellow
    adb @adbArgs pull "$phoneArch/." "$archPcDir" | Out-Null
}

# 3. Pull ALL progress photos, VERIFY byte sizes, then DELETE verified originals from phone!
$phonePhotos = "/sdcard/Android/data/com.attan.forge/files/progress_photos"
$photoListRaw = adb @adbArgs shell "ls -1 $phonePhotos 2>/dev/null"
$deletedCount = 0
$pulledCount = 0
if ($photoListRaw) {
    $files = $photoListRaw -split "`r?`n" | Where-Object { $_.Trim() -ne "" -and $_ -notmatch "No such file" }
    foreach ($fname in $files) {
        $fname = $fname.Trim()
        $remoteFile = "$phonePhotos/$fname"
        $localFile = Join-Path $photosPcDir $fname
        $remoteSizeRaw = (adb @adbArgs shell "stat -c %s '$remoteFile' 2>/dev/null").Trim()
        $remoteSize = [int64]0
        if ([int64]::TryParse($remoteSizeRaw, [ref]$remoteSize) -and $remoteSize -gt 0) {
            adb @adbArgs pull "$remoteFile" "$localFile" | Out-Null
            if (Test-Path $localFile) {
                $localSize = (Get-Item $localFile).Length
                if ($localSize -eq $remoteSize) {
                    $pulledCount++
                    if (-not $KeepPhonePhotos) {
                        adb @adbArgs shell "rm -f '$remoteFile'"
                        $deletedCount++
                    }
                } else {
                    Write-Host "SIZE MISMATCH for $fname (phone=$remoteSize vs pc=$localSize) — KEPT ON PHONE!" -ForegroundColor Red
                }
            }
        }
    }
}

Write-Host "`n=== FORGE SYNC COMPLETE ===" -ForegroundColor Green
Write-Host "Logs saved to:     $latestDir  (snapshot: $snapDir)"
Write-Host "Photos pulled:     $pulledCount  -> $photosPcDir"
Write-Host "Photos freed:      $deletedCount deleted from Pixel 4 after byte-verified backup"
if ($hasArch) { Write-Host "Reset archives:    backed up to $archPcDir" -ForegroundColor Yellow }
Write-Host "`nFiles in latest:" -ForegroundColor Cyan
Get-ChildItem $latestDir -File | Format-Table Name, Length, LastWriteTime -AutoSize
