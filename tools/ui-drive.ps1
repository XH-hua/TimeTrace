# Dot-source this file to get UI-driving helpers for the emulator.
#   . 'C:\Project\DSHarness-Works\TimeTrace\tools\ui-drive.ps1'
#   Tap-Text 'Allow'; Shot 'notes-empty'
# ASCII only (PowerShell 5.1 reads BOM-less .ps1 files as ANSI).
$ErrorActionPreference = 'Continue'

$script:Sdk = 'C:\Users\Xietao\Documents\AndroidSDK'
$script:Adb = Join-Path $script:Sdk 'platform-tools\adb.exe'
$script:Out = 'C:\Project\DSHarness-Works\TimeTrace\tools\captures'
New-Item -ItemType Directory -Force -Path $script:Out | Out-Null

function Adb { & $script:Adb @args }

function Wait-Seconds([int]$s = 2) { Start-Sleep -Seconds $s }

function Shot([string]$name) {
  $remote = '/sdcard/ui_shot.png'
  Adb shell rm -f $remote | Out-Null
  Adb shell screencap -p $remote | Out-Null
  $local = Join-Path $script:Out ($name + '.png')
  Adb pull $remote $local | Out-Null
  "[shot] $local"
}

function Get-Ui {
  $local = Join-Path $script:Out 'ui.xml'
  # Remove the previous dump first so a failed dump cannot be mistaken for fresh data.
  if (Test-Path $local) { Remove-Item $local -Force }
  $dump = Adb shell uiautomator dump /sdcard/ui.xml 2>&1 | Out-String
  if ($dump -notmatch 'dumped to') { "[ui] dump failed: " + $dump.Trim() }
  Adb pull /sdcard/ui.xml $local 2>&1 | Out-Null
  if (-not (Test-Path $local)) { return $null }
  return [xml](Get-Content $local -Encoding UTF8 -Raw)
}

function Find-Node([xml]$ui, [string]$pattern) {
  if (-not $ui) { return $null }
  foreach ($n in $ui.SelectNodes('//node')) {
    $t = $n.GetAttribute('text')
    $d = $n.GetAttribute('content-desc')
    if (($t -and $t -like "*$pattern*") -or ($d -and $d -like "*$pattern*")) { return $n }
  }
  return $null
}

function Get-Center([string]$bounds) {
  if ($bounds -match '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') {
    # Bind to locals first: casting an inline expression here confuses the parser.
    $x1 = [int]$matches[1]; $y1 = [int]$matches[2]
    $x2 = [int]$matches[3]; $y2 = [int]$matches[4]
    $cx = [int](($x1 + $x2) / 2)
    $cy = [int](($y1 + $y2) / 2)
    return @($cx, $cy)
  }
  return $null
}

# Tap the first node whose text or content description contains $pattern.
function Tap-Text([string]$pattern, [int]$settle = 2) {
  $ui = Get-Ui
  $n = Find-Node $ui $pattern
  if (-not $n) { "[tap] NOT FOUND: $pattern"; return $false }
  $c = Get-Center $n.GetAttribute('bounds')
  if (-not $c) { "[tap] no bounds for: $pattern"; return $false }
  Adb shell input tap $c[0] $c[1] | Out-Null
  "[tap] '$pattern' at $($c[0]),$($c[1])"
  Wait-Seconds $settle
  return $true
}

# Match on exact text only; dialogs often sit behind buttons with similar labels.
function Find-NodeExact([xml]$ui, [string]$text) {
  if (-not $ui) { return $null }
  foreach ($n in $ui.SelectNodes('//node')) {
    if ($n.GetAttribute('text') -eq $text) { return $n }
  }
  return $null
}

function Tap-TextExact([string]$text, [int]$settle = 2) {
  $ui = Get-Ui
  $n = Find-NodeExact $ui $text
  if (-not $n) { "[tap] NOT FOUND (exact): $text"; return $false }
  $c = Get-Center $n.GetAttribute('bounds')
  if (-not $c) { "[tap] no bounds for: $text"; return $false }
  Adb shell input tap $c[0] $c[1] | Out-Null
  "[tap] exact '$text' at $($c[0]),$($c[1])"
  Wait-Seconds $settle
  return $true
}

function Tap-Xy([int]$x, [int]$y, [int]$settle = 2) {
  Adb shell input tap $x $y | Out-Null
  "[tap] $x,$y"
  Wait-Seconds $settle
}

function Type-Text([string]$text) {
  $escaped = $text -replace ' ', '%s'
  Adb shell input text $escaped | Out-Null
  "[type] $text"
  Wait-Seconds 1
}

function Key-Back([int]$settle = 2) {
  Adb shell input keyevent 4 | Out-Null
  Wait-Seconds $settle
}

function Get-UiTexts {
  $ui = Get-Ui
  if (-not $ui) { return @() }
  $ui.SelectNodes('//node') |
    ForEach-Object {
      $t = $_.GetAttribute('text'); $d = $_.GetAttribute('content-desc')
      if ($t) { $t } elseif ($d) { "[$d]" }
    } | Where-Object { $_ } | Select-Object -Unique
}

function Show-Logcat([int]$lines = 300) {
  $log = Join-Path $script:Out 'logcat-latest.txt'
  Adb logcat -d -t $lines | Out-File -FilePath $log -Encoding UTF8
  $hits = Select-String -Path $log -Pattern 'FATAL EXCEPTION|AndroidRuntime|E .*timetrace'
  if ($hits) { "---- problems ----"; $hits | Select-Object -First 30 | ForEach-Object { $_.Line } }
  else { "[logcat] no crash lines (saved $log)" }
}
