<#
.SYNOPSIS
    Repeatable ADB memory, thermal, frametime, and exit-reason sampler for tML Pocket Altara vs Upstream.
.EXAMPLE
    .\scripts\measure.ps1 -Package io.github.alenkaa.tmlpocketaltara -DurationSeconds 300 -IntervalSeconds 10 -Label altara-vanilla
#>
[CmdletBinding()]
param(
    [string]$Package = 'io.github.alenkaa.tmlpocketaltara',
    [int]$DurationSeconds = 180,
    [int]$IntervalSeconds = 10,
    [string]$Label = 'run',
    [string]$OutDir = ''
)

$ErrorActionPreference = 'Continue'
$adb = Get-Command adb -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source
if (-not $adb) {
    $adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
}
if (-not (Test-Path $adb)) { throw "adb not found: $adb" }

$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
if (-not $OutDir) { $OutDir = Join-Path $repoRoot 'build\benchmarks' }
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null

$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$csvPath = Join-Path $OutDir "${Label}_${stamp}.csv"
$logPath = Join-Path $OutDir "${Label}_${stamp}_runtime.log"

$gameProc = "${Package}:game"
$rows = @()

Write-Host "Sampling $Package & $gameProc for ${DurationSeconds}s (every ${IntervalSeconds}s)..."
Write-Host "Output CSV: $csvPath"

$endTime = (Get-Date).AddSeconds($DurationSeconds)
$sampleIdx = 0

while ((Get-Date) -lt $endTime) {
    $sampleIdx++
    $ts = Get-Date -Format 'yyyy-MM-dd HH:mm:ss'
    $memUi = & $adb shell "dumpsys meminfo $Package"
    $memGame = & $adb shell "dumpsys meminfo $gameProc"
    $avail = ((& $adb shell "grep MemAvailable /proc/meminfo") -replace '[^\d]','')
    $swapFree = ((& $adb shell "grep SwapFree /proc/meminfo") -replace '[^\d]','')
    $temp = ((& $adb shell "dumpsys battery | grep temperature") -replace '[^\d]','')
    $batt = ((& $adb shell "dumpsys battery | grep 'level:'") -replace '[^\d]','')

    $uiPss = ($memUi | Select-String 'TOTAL PSS:\s*(\d+)').Matches.Groups[1].Value
    $gamePss = ($memGame | Select-String 'TOTAL PSS:\s*(\d+)').Matches.Groups[1].Value
    $gameJava = ($memGame | Select-String 'Java Heap:\s*(\d+)').Matches.Groups[1].Value
    $gameNative = ($memGame | Select-String 'Native Heap:\s*(\d+)').Matches.Groups[1].Value
    $gameGfx = ($memGame | Select-String 'Graphics:\s*(\d+)').Matches.Groups[1].Value
    $gameCode = ($memGame | Select-String 'Code:\s*(\d+)').Matches.Groups[1].Value

    $row = [pscustomobject]@{
        Sample = $sampleIdx
        Timestamp = $ts
        UiPssKB = if ($uiPss) { [int]$uiPss } else { 0 }
        GamePssKB = if ($gamePss) { [int]$gamePss } else { 0 }
        GameJavaKB = if ($gameJava) { [int]$gameJava } else { 0 }
        GameNativeKB = if ($gameNative) { [int]$gameNative } else { 0 }
        GameGfxKB = if ($gameGfx) { [int]$gameGfx } else { 0 }
        GameCodeKB = if ($gameCode) { [int]$gameCode } else { 0 }
        SysMemAvailKB = if ($avail) { [int]$avail } else { 0 }
        SysSwapFreeKB = if ($swapFree) { [int]$swapFree } else { 0 }
        BatteryPct = if ($batt) { [int]$batt } else { 0 }
        TempDeciC = if ($temp) { [int]$temp } else { 0 }
    }
    $rows += $row
    Write-Host ("[{0}] UI={1}MB | Game={2}MB (Native={3}MB Gfx={4}MB Java={5}MB) | Avail={6}MB | Temp={7}C" -f `
        $sampleIdx,
        [Math]::Round($row.UiPssKB / 1024, 1),
        [Math]::Round($row.GamePssKB / 1024, 1),
        [Math]::Round($row.GameNativeKB / 1024, 1),
        [Math]::Round($row.GameGfxKB / 1024, 1),
        [Math]::Round($row.GameJavaKB / 1024, 1),
        [Math]::Round($row.SysMemAvailKB / 1024, 1),
        [Math]::Round($row.TempDeciC / 10, 1))

    Start-Sleep -Seconds $IntervalSeconds
}

$rows | Export-Csv -NoTypeInformation -Path $csvPath

$runtimeLogs = & $adb logcat -d -v time tMLAltaraProfile:I tMLAltaraSafeMode:I tMLPocketCoreClr:I tMLPocketLauncher:I tMLPocketRenderers:I AndroidRuntime:E libc:F DEBUG:F "*:S"
$exitInfo = & $adb shell "dumpsys activity exit-info $Package" | Select-String -Pattern 'timestamp=|reason=|subreason=|description=|pss=|rss='
$gfxGame = & $adb shell "dumpsys gfxinfo $gameProc" | Select-String -Pattern 'Total frames rendered|Janky frames|50th percentile|90th percentile|95th percentile|99th percentile'

@(
    "=== RUNTIME LOGS ===",
    $runtimeLogs,
    "=== GAME GFXINFO ===",
    $gfxGame,
    "=== APPLICATION EXIT INFO ===",
    $exitInfo
) | Set-Content -Path $logPath -Encoding UTF8

$gameSamples = $rows | Where-Object { $_.GamePssKB -gt 0 }
if ($gameSamples) {
    $peakGame = ($gameSamples | Measure-Object GamePssKB -Maximum).Maximum
    $avgGame = [Math]::Round(($gameSamples | Measure-Object GamePssKB -Average).Average, 0)
    Write-Host ("Summary ($Label): Peak Game PSS = {0} MB | Avg Game PSS = {1} MB | Samples = {2}" -f [Math]::Round($peakGame/1024, 1), [Math]::Round($avgGame/1024, 1), $gameSamples.Count)
}
Write-Host "Saved CSV: $csvPath"
Write-Host "Saved Log: $logPath"
