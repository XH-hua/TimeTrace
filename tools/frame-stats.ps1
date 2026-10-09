# Measure what the app's frames actually do while an automated scroll runs.
#
#   .\tools\frame-stats.ps1 -Tab '待办' -Label glass-todo
#   .\tools\frame-stats.ps1 -Label glass-notes -Pairs 3
#
# The numbers come from the framework's own per-frame timings
# (`dumpsys gfxinfo <pkg> framestats`), not from anything inside the app, so the same
# command works on a debug build, on the R8 release build, and on a real phone - which is
# the point: the frosted chrome's cost has only ever been guessed at, and the emulator's
# absolute numbers are worthless, but the *ratio* between two configurations measured on
# one device is not.
#
# ASCII only (PowerShell 5.1 reads BOM-less .ps1 files as ANSI); pass a tab label such as
# '待办' on the command line rather than putting it in this file.
#
# Columns come from the framestats header, so a renamed or reordered column is not fatal.
# The three derived numbers:
#   ui     Vsync -> SwapBuffers      what the app itself spent building the frame
#   gpu    SwapBuffers -> FrameCompleted   what the GPU spent on it afterwards
#   total  IntendedVsync -> FrameCompleted how late the frame actually landed
#
# `total` is vsync-quantised (a healthy frame is one period plus change), so the useful
# reading is the share of frames that blew past one period (16.7 ms) or two (33.3 ms).

param(
  [string]$Package = 'com.timetrace.app',
  [string]$Activity = 'com.timetrace.app/.MainActivity',
  [string]$Tab = '',
  [string]$Label = 'run',
  [int]$Pairs = 2,
  [int]$SwipeMs = 800,
  [int]$Distance = 1200,
  [int]$TopY = 1700,
  [int]$X = 540,
  [switch]$NoLaunch
)

$ErrorActionPreference = 'Stop'

$script:Sdk  = 'C:\Users\Xietao\Documents\AndroidSDK'
$script:Adb  = Join-Path $script:Sdk 'platform-tools\adb.exe'
$script:Logs = Join-Path $PSScriptRoot 'logs'
New-Item -ItemType Directory -Force -Path $script:Logs | Out-Null

function Adb { & $script:Adb @args }

function Get-UiXml {
  $local = Join-Path $script:Logs 'ui-perf.xml'
  if (Test-Path $local) { Remove-Item $local -Force }
  $dump = Adb shell uiautomator dump /sdcard/ui_perf.xml 2>&1 | Out-String
  if ($dump -notmatch 'dumped to') { throw "uiautomator dump failed: $($dump.Trim())" }
  Adb pull /sdcard/ui_perf.xml $local 2>&1 | Out-Null
  return [xml](Get-Content $local -Encoding UTF8 -Raw)
}

# Tap the first node whose text matches exactly. Exact because dialogs sit behind buttons
# with similar labels (a lesson from the notification-permission dialog).
function Tap-TextExact([string]$text) {
  $ui = Get-UiXml
  foreach ($n in $ui.SelectNodes('//node')) {
    if ($n.GetAttribute('text') -eq $text) {
      $b = $n.GetAttribute('bounds')
      if ($b -match '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') {
        $cx = [int](([int]$matches[1] + [int]$matches[3]) / 2)
        $cy = [int](([int]$matches[2] + [int]$matches[4]) / 2)
        Adb shell input tap $cx $cy | Out-Null
        "[tap] '$text' at $cx,$cy"
        return $true
      }
    }
  }
  throw "no node with exact text '$text'"
}

function Get-Percentile([double[]]$sorted, [double]$p) {
  if ($sorted.Count -eq 0) { return [double]::NaN }
  $i = [int][math]::Ceiling($p / 100.0 * $sorted.Count) - 1
  if ($i -lt 0) { $i = 0 }
  if ($i -ge $sorted.Count) { $i = $sorted.Count - 1 }
  return $sorted[$i]
}

function Format-Row([string]$name, [double[]]$sorted, [string]$note) {
  $p50 = Get-Percentile $sorted 50
  $p90 = Get-Percentile $sorted 90
  $p99 = Get-Percentile $sorted 99
  return ("  {0,-6} p50={1,7:N2}  p90={2,7:N2}  p99={3,7:N2}   {4}" -f `
    $name, $p50, $p90, $p99, $note)
}

# ---------------------------------------------------------------- drive it

# The notification-permission dialog is what a fresh install shows on its first launch, and
# it is *not* the app: swiping at that point drives the dialog and the app slides into the
# background, where the system is then free to kill it ("No process found for: ..."). Clear
# it before anything else.
function Clear-PermissionDialog {
  $top = (Adb shell dumpsys activity activities | Select-String 'topResumedActivity' | Select-Object -First 1).Line
  if ($top -notmatch 'permissioncontroller') { return $false }
  $ui = Get-UiXml
  # Bottom-most button: the dismissal, whatever the platform decided to call it this release.
  $best = $null; $bestY = -1
  foreach ($n in $ui.SelectNodes('//node')) {
    $t = $n.GetAttribute('text')
    $b = $n.GetAttribute('bounds')
    if (-not $t) { continue }
    if ($b -notmatch '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') { continue }
    $x1 = [int]$matches[1]; $y1 = [int]$matches[2]
    $x2 = [int]$matches[3]; $y2 = [int]$matches[4]
    $cy = [int](($y1 + $y2) / 2)
    if ($cy -gt $bestY) { $bestY = $cy; $best = @([int](($x1 + $x2) / 2), $cy) }
  }
  if (-not $best) { throw 'permission dialog is up but no button was found in it' }
  Adb shell input tap $best[0] $best[1] | Out-Null
  "[perf] dismissed permission dialog at $($best[0]),$($best[1])"
  Start-Sleep -Seconds 2
  return $true
}

if (-not $NoLaunch) {
  Adb shell svc power stayon true | Out-Null
  Adb shell am start -n $Activity | Out-Null
  Start-Sleep -Seconds 4
  if (Clear-PermissionDialog) {
    Adb shell am force-stop $Package | Out-Null
    Start-Sleep -Seconds 1
    Adb shell am start -n $Activity | Out-Null
    Start-Sleep -Seconds 5
  }
  # $PID is an automatic variable in PowerShell; do not reuse the name.
  $appProc = (Adb shell pidof $Package | Out-String).Trim()
  if ($appProc -eq '') { throw "$Package has no running process - nothing to measure" }
  "[perf] $Package running as pid $appProc"
}

if ($Tab -ne '') {
  Tap-TextExact $Tab | Out-Null
  Start-Sleep -Seconds 3
}

# Reset first: the framestats ring buffer keeps roughly the last 120 frames, so anything
# drawn before the scroll would crowd out the frames we are here for.
Adb shell dumpsys gfxinfo $Package reset | Out-Null
Start-Sleep -Milliseconds 700

$bottomY = $TopY - $Distance
for ($i = 0; $i -lt $Pairs; $i++) {
  # Both directions, so the list never runs out of room and stops drawing frames.
  Adb shell input swipe $X $TopY $X $bottomY $SwipeMs | Out-Null
  Start-Sleep -Milliseconds 600
  Adb shell input swipe $X $bottomY $X $TopY $SwipeMs | Out-Null
  Start-Sleep -Milliseconds 600
}
Start-Sleep -Milliseconds 300

$raw = Adb shell dumpsys gfxinfo $Package framestats
$raw | Out-File -FilePath (Join-Path $script:Logs "framestats-$Label.txt") -Encoding utf8
$summary = Adb shell dumpsys gfxinfo $Package
$summary | Out-File -FilePath (Join-Path $script:Logs "gfxinfo-$Label.txt") -Encoding utf8

# ---------------------------------------------------------------- parse it

$lines = @($raw | ForEach-Object { $_.Trim() })
$start = -1; $end = -1
for ($k = 0; $k -lt $lines.Count; $k++) {
  if ($lines[$k] -eq '---PROFILEDATA---') {
    if ($start -lt 0) { $start = $k } else { $end = $k; break }
  }
}
if ($start -lt 0 -or $end -lt 0) { throw 'no ---PROFILEDATA--- section in dumpsys gfxinfo framestats' }

$header = @($lines[$start + 1].Split(',') | ForEach-Object { $_.Trim() })
$col = @{}
for ($c = 0; $c -lt $header.Count; $c++) { if ($header[$c] -ne '') { $col[$header[$c]] = $c } }
foreach ($need in @('Vsync', 'SwapBuffers', 'FrameCompleted', 'IntendedVsync')) {
  if (-not $col.ContainsKey($need)) { throw "framestats header has no '$need' column: $($header -join '|')" }
}

$ui = New-Object System.Collections.Generic.List[double]
$gpu = New-Object System.Collections.Generic.List[double]
$total = New-Object System.Collections.Generic.List[double]
$flagged = 0

for ($k = $start + 2; $k -lt $end; $k++) {
  $f = $lines[$k].Split(',')
  if ($f.Count -le $col['FrameCompleted']) { continue }
  $vsync = [double]$f[$col['Vsync']]
  $swap = [double]$f[$col['SwapBuffers']]
  $done = [double]$f[$col['FrameCompleted']]
  $want = [double]$f[$col['IntendedVsync']]
  # A frame still in flight reports FrameCompleted as 0; counting it would drag every
  # percentile down with a fictional number.
  if ($vsync -le 0 -or $swap -le 0 -or $done -le 0) { continue }
  if ($col.ContainsKey('Flags')) {
    $fl = 0
    if ([int]::TryParse($f[$col['Flags']], [ref]$fl) -and $fl -ne 0) { $flagged++ }
  }
  $ui.Add(($swap - $vsync) / 1e6)
  $gpu.Add(($done - $swap) / 1e6)
  $total.Add(($done - $want) / 1e6)
}

$n = $ui.Count
if ($n -eq 0) { throw 'no usable frames in the framestats buffer' }
$uiS = @($ui | Sort-Object)
$gpuS = @($gpu | Sort-Object)
$totS = @($total | Sort-Object)

$miss166 = @($total | Where-Object { $_ -gt 16.67 }).Count * 100.0 / $n
$miss333 = @($total | Where-Object { $_ -gt 33.33 }).Count * 100.0 / $n

# The framework's own jank verdict, for a second opinion.
$jank = ($summary | Select-String -Pattern 'Janky frames' | Select-Object -First 1).Line
$rendered = ($summary | Select-String -Pattern 'Total frames rendered' | Select-Object -First 1).Line

""
"[frame-stats] $Label"
"  tab        : $(if ($Tab -eq '') { '(unchanged)' } else { $Tab })"
"  frames     : $n   (flagged: $flagged)"
Format-Row 'ui' $uiS '(ms, Vsync -> SwapBuffers, app-side)'
Format-Row 'gpu' $gpuS '(ms, SwapBuffers -> FrameCompleted)'
Format-Row 'total' $totS '(ms, IntendedVsync -> FrameCompleted)'
"  over 16.7ms: {0:N1}%    over 33.3ms: {1:N1}%" -f $miss166, $miss333
if ($rendered) { "  framework  : $($rendered.Trim())" }
if ($jank) { "  framework  : $($jank.Trim())" }

$row = [pscustomobject]@{
  Label    = $Label
  Tab      = $(if ($Tab -eq '') { '-' } else { $Tab })
  Frames   = $n
  UiP50    = [math]::Round((Get-Percentile $uiS 50), 2)
  UiP90    = [math]::Round((Get-Percentile $uiS 90), 2)
  GpuP50   = [math]::Round((Get-Percentile $gpuS 50), 2)
  GpuP90   = [math]::Round((Get-Percentile $gpuS 90), 2)
  TotalP50 = [math]::Round((Get-Percentile $totS 50), 2)
  TotalP90 = [math]::Round((Get-Percentile $totS 90), 2)
  Over166  = [math]::Round($miss166, 1)
  Over333  = [math]::Round($miss333, 1)
}
$csv = Join-Path $script:Logs 'frame-stats.csv'
if (Test-Path $csv) {
  $row | Export-Csv -Path $csv -NoTypeInformation -Append -Encoding utf8
} else {
  $row | Export-Csv -Path $csv -NoTypeInformation -Encoding utf8
}
"[frame-stats] appended to $csv"
