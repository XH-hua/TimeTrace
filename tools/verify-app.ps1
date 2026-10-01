# Wait for the emulator, install the APK, launch it and capture evidence.
# ASCII only (PowerShell 5.1 reads BOM-less .ps1 files as ANSI).
$ErrorActionPreference = 'Continue'

$Sdk = 'C:\Users\Xietao\Documents\AndroidSDK'
$Adb = Join-Path $Sdk 'platform-tools\adb.exe'
$Apk = 'C:\Project\DSHarness-Works\TimeTrace\app\build\outputs\apk\debug\app-debug.apk'
$Out = 'C:\Project\DSHarness-Works\TimeTrace\tools\captures'
$Pkg = 'com.timetrace.app'
New-Item -ItemType Directory -Force -Path $Out | Out-Null

function Step($m) { "[{0}] {1}" -f (Get-Date -Format 'HH:mm:ss'), $m }

Step "waiting for device ..."
& $Adb wait-for-device

Step "waiting for boot to complete (up to 5 min) ..."
$booted = $false
for ($i = 0; $i -lt 100; $i++) {
  $state = (& $Adb shell getprop sys.boot_completed 2>&1 | Out-String).Trim()
  if ($state -eq '1') { $booted = $true; break }
  Start-Sleep -Seconds 3
}
if (-not $booted) { Step "BOOT TIMEOUT"; exit 1 }
Step "booted"

& $Adb shell settings put global window_animation_scale 0      | Out-Null
& $Adb shell settings put global transition_animation_scale 0  | Out-Null
& $Adb shell settings put global animator_duration_scale 0     | Out-Null
Start-Sleep -Seconds 3

Step "installing $Apk ..."
& $Adb install -r $Apk
Step "install exit=$LASTEXITCODE"

& $Adb logcat -c
Step "launching $Pkg ..."
& $Adb shell am start -n "$Pkg/.MainActivity"
Start-Sleep -Seconds 8

Step "screenshot ..."
& $Adb shell rm -f /sdcard/shot.png
& $Adb shell screencap -p /sdcard/shot.png
$shot = Join-Path $Out 'shot-01-notes.png'
& $Adb pull /sdcard/shot.png $shot | Out-Null
Step "saved $shot"

Step "logcat summary ..."
$log = Join-Path $Out 'logcat-01.txt'
& $Adb logcat -d -t 500 | Out-File -FilePath $log -Encoding UTF8
$hits = Select-String -Path $log -Pattern 'FATAL EXCEPTION|AndroidRuntime|E ActivityManager.*timetrace|timetrace'
if ($hits) { "---- app / crash lines ----"; $hits | Select-Object -First 40 | ForEach-Object { $_.Line } }
else { "no app or crash lines found" }

Step "DONE"
