# Set the eight frosted-bar tuning sliders on the developer page, by position.
#
#   .\tools\tuning-set.ps1 -Show
#   .\tools\tuning-set.ps1 -Values 10,36,90,30,10,36,90,55
#
# The developer page must already be open and developer mode must be on; this only drives the
# sliders that are composed on it. Sliders are addressed by their order on the page (top bar's
# four, then the bottom bar's four) rather than by label, so this file needs no non-ASCII text
# and cannot be broken by a renamed slider.
#
# Values are set by tapping the track: Compose's Slider moves its thumb to a press anywhere on
# it, which is far more reliable than dragging (a drag near the screen edge is the system's back
# gesture, and a drag with any vertical component scrolls the page). Each tap is verified by
# reading the value back out of the accessibility dump and corrected once if it missed.
#
# The track's usable span was calibrated against the thumb positions uiautomator reports:
# value 10/80 -> x 187, value 80/80 -> x 1025, value 10/95 -> x 119, so x = 67 + 958 * fraction.
param(
  [string]$Values = '',
  [switch]$Show
)

$ErrorActionPreference = 'Continue'
. (Join-Path $PSScriptRoot 'ui-drive.ps1')

$script:Ranges = @(
  @(0, 90),
  @(0, 80), @(0, 80), @(0, 100), @(5, 100),
  @(0, 80), @(0, 80), @(0, 100), @(5, 100)
)
$script:TrackX0 = 67
$script:TrackX1 = 1025

function Get-Nodes {
  $ui = Get-Ui
  if (-not $ui) { return @() }
  $list = @()
  foreach ($n in $ui.SelectNodes('//node')) {
    $b = $n.GetAttribute('bounds')
    if ($b -match '^\[(\d+),(\d+)\]\[(\d+),(\d+)\]$') {
      $list += [pscustomobject]@{
        Class = $n.GetAttribute('class')
        Text  = $n.GetAttribute('text')
        X1    = [int]$matches[1]
        Y1    = [int]$matches[2]
        X2    = [int]$matches[3]
        Y2    = [int]$matches[4]
      }
    }
  }
  return $list
}

# The eight tuning rows as (bar, value readout) pairs, in page order.
function Get-Tuning {
  $nodes = Get-Nodes
  $bars = @($nodes | Where-Object { $_.Class -eq 'android.widget.SeekBar' } | Sort-Object Y1)
  $rows = @()
  foreach ($bar in $bars) {
    $val = $nodes | Where-Object {
      $_.Text -match '^\d+\s?(dp|%)$' -and $_.Y2 -le $bar.Y1 -and ($bar.Y1 - $_.Y2) -lt 40
    } | Select-Object -First 1
    $rows += [pscustomobject]@{
      Bar     = $bar
      Value   = if ($val) { [int]($val.Text -replace '[^\d]', '') } else { -1 }
      Y       = [int](($bar.Y1 + $bar.Y2) / 2)
    }
  }
  return $rows
}

function Set-Slider([int]$index, [int]$target) {
  $range = $script:Ranges[$index]
  $x = [int]($script:TrackX0 + ($script:TrackX1 - $script:TrackX0) *
    (($target - $range[0]) / ($range[1] - $range[0])))
  $rows = Get-Tuning
  if ($index -ge $rows.Count) { "  [$index] not on screen"; return }
  $y = $rows[$index].Y
  Adb shell input tap $x $y | Out-Null
  Start-Sleep -Milliseconds 450
  $now = (Get-Tuning)[$index]
  if ($now.Value -ne $target) {
    # One correction: the error is in slider units, so the next tap aims one unit further.
    $x2 = [int]($x + ($target - $now.Value) * (($script:TrackX1 - $script:TrackX0) / ($range[1] - $range[0])))
    Adb shell input tap $x2 $y | Out-Null
    Start-Sleep -Milliseconds 450
    $now = (Get-Tuning)[$index]
  }
  $mark = if ($now.Value -eq $target) { 'ok  ' } else { 'MISS' }
  "  [$index] target $target -> $($now.Value)  $mark"
}

if ($Show) {
  $i = 0
  foreach ($row in Get-Tuning) { "  [$i] = $($row.Value)"; $i++ }
  return
}

if (-not $Values) { throw 'pass -Values 10,80,85,10,10,80,85,40 or -Show' }
$targets = @($Values.Split(',') | ForEach-Object { [int]$_ })
"[tuning] applying $($targets -join ',')"
for ($i = 0; $i -lt $targets.Count; $i++) { Set-Slider $i $targets[$i] }
"[tuning] readback: $((Get-Tuning | ForEach-Object { $_.Value }) -join ',')"
