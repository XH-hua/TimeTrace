# Install the debug APK on a USB-connected phone and gather evidence.
# ASCII only (Windows PowerShell 5.1 reads BOM-less .ps1 files as ANSI).
$ErrorActionPreference = 'Continue'

$Sdk  = 'C:\Users\Xietao\Documents\AndroidSDK'
$Adb  = Join-Path $Sdk 'platform-tools\adb.exe'
$Apk  = 'C:\Project\DSHarness-Works\TimeTrace\app\build\outputs\apk\debug\app-debug.apk'
$Out  = 'C:\Project\DSHarness-Works\TimeTrace\tools\captures'
$Pkg  = 'com.timetrace.app'

New-Item -ItemType Directory -Force -Path $Out | Out-Null

function Step($m) { "[{0}] {1}" -f (Get-Date -Format 'HH:mm:ss'), $m }

if (-not (Test-Path $Apk)) { throw "APK not found: $Apk" }

Step "checking for a connected device ..."
$devices = & $Adb devices | Select-String -Pattern "^\S+\s+device$" | ForEach-Object { ($_ -split "\s+")[0] }
if (-not $devices) {
  Step "NO DEVICE. Enable Developer Options + USB debugging, plug in the cable, accept the prompt, then re-run."
  & $Adb devices -l
  exit 2
}
Step ("device(s): " + ($devices -join ', '))

Step "installing (this replaces any previous build) ..."
& $Adb install -r $Apk
Step "install exit=$LASTEXITCODE"

Step "clearing old logcat ..."
& $Adb logcat -c

Step "launching ..."
& $Adb shell am start -n "$Pkg/.MainActivity"

Start-Sleep -Seconds 6

Step "capturing screenshot ..."
& $Adb shell rm -f /sdcard/timetrace_shot.png
& $Adb shell screencap -p /sdcard/timetrace_shot.png
$shot = Join-Path $Out 'shot-01-notes.png'
& $Adb pull /sdcard/timetrace_shot.png $shot
Step ("screenshot -> " + $shot)

Step "collecting logcat (crashes and app output) ..."
$log = Join-Path $Out 'logcat.txt'
& $Adb logcat -d -t 400 | Out-File -FilePath $log -Encoding UTF8
$fatal = Select-String -Path $log -Pattern 'FATAL|AndroidRuntime|com\.timetrace' -SimpleMatch:$false
if ($fatal) { "---- matching log lines ----"; $fatal | Select-Object -First 40 | ForEach-Object { $_.Line } }
else { "no crash / app lines in logcat" }

Step "DONE. Screenshot: $shot   Log: $log"
