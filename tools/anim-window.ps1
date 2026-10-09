# How long did the app actually spend drawing one interaction?
#
#   .\tools\anim-window.ps1 -Label tab-glass -TapX 402 -TapY 2274
#   .\tools\anim-window.ps1 -Label idle          # no tap: the control
#
# `dumpsys gfxinfo`'s "Total frames rendered" is a poor proxy for this: the same tab switch
# reported 4, 13 and 53 frames depending on how the command was wrapped, which is a factor of
# four and therefore useless for deciding whether a transition is 240ms or 700ms. What is
# trustworthy is the per-frame data: `framestats` gives every frame an IntendedVsync and a
# FrameCompleted timestamp, so the span between the first and the last frame in the buffer is
# the window the app was actually drawing in.
#
# Run it with the app in the foreground and the screen settled. ASCII only.
param(
  [string]$Package = 'com.timetrace.app',
  [string]$Label = 'run',
  [int]$TapX = 0,
  [int]$TapY = 0,
  [int]$AfterMs = 1600
)

$ErrorActionPreference = 'Stop'
$script:Adb = 'C:\Users\Xietao\Documents\AndroidSDK\platform-tools\adb.exe'
$script:Logs = Join-Path $PSScriptRoot 'logs'
New-Item -ItemType Directory -Force -Path $script:Logs | Out-Null

function Adb { & $script:Adb @args }

Adb shell dumpsys gfxinfo $Package reset | Out-Null
Start-Sleep -Milliseconds 700

$tapped = $false
if ($TapX -gt 0 -and $TapY -gt 0) {
  Adb shell input tap $TapX $TapY | Out-Null
  $tapped = $true
}

Start-Sleep -Milliseconds $AfterMs

$raw = Adb shell dumpsys gfxinfo $Package framestats
$raw | Out-File -FilePath (Join-Path $script:Logs "anim-$Label.txt") -Encoding utf8

$lines = @($raw | ForEach-Object { $_.Trim() })
$start = -1; $end = -1
for ($k = 0; $k -lt $lines.Count; $k++) {
  if ($lines[$k] -eq '---PROFILEDATA---') {
    if ($start -lt 0) { $start = $k } else { $end = $k; break }
  }
}
if ($start -lt 0 -or $end -lt 0) { throw 'no ---PROFILEDATA--- section' }

$header = @($lines[$start + 1].Split(',') | ForEach-Object { $_.Trim() })
$col = @{}
for ($c = 0; $c -lt $header.Count; $c++) { if ($header[$c] -ne '') { $col[$header[$c]] = $c } }

$firstWant = [double]::MaxValue
$lastDone = [double]::MinValue
$totals = New-Object System.Collections.Generic.List[double]
for ($k = $start + 2; $k -lt $end; $k++) {
  $f = $lines[$k].Split(',')
  if ($f.Count -le $col['FrameCompleted']) { continue }
  $want = [double]$f[$col['IntendedVsync']]
  $done = [double]$f[$col['FrameCompleted']]
  # A frame still in flight reports FrameCompleted as 0.
  if ($want -le 0 -or $done -le 0) { continue }
  if ($want -lt $firstWant) { $firstWant = $want }
  if ($done -gt $lastDone) { $lastDone = $done }
  $totals.Add(($done - $want) / 1e6)
}

$n = $totals.Count
$window = if ($n -gt 0) { ($lastDone - $firstWant) / 1e6 } else { 0 }
$sorted = @($totals | Sort-Object)
$p50 = if ($n -gt 0) { $sorted[[int][math]::Ceiling(0.50 * $n) - 1] } else { 0 }
$p90 = if ($n -gt 0) { $sorted[[int][math]::Ceiling(0.90 * $n) - 1] } else { 0 }

"[anim] $Label  tapped=$tapped"
"  frames in buffer : $n"
"  drawing window   : $([math]::Round($window, 1)) ms   (first IntendedVsync -> last FrameCompleted)"
"  per-frame total  : p50 $([math]::Round($p50, 1)) ms   p90 $([math]::Round($p90, 1)) ms"
