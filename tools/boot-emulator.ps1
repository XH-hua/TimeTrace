# Boot the AVD headless. Intended to run as a long-lived background job.
# ASCII only (PowerShell 5.1 reads BOM-less .ps1 files as ANSI).
$ErrorActionPreference = 'Continue'

$Sdk = 'C:\Users\Xietao\Documents\AndroidSDK'
$env:JAVA_HOME = 'C:\Users\Xietao\.jdks\openjdk-25'
$env:ANDROID_HOME = $Sdk
$env:ANDROID_SDK_ROOT = $Sdk
$env:ANDROID_AVD_HOME = Join-Path $env:USERPROFILE '.android\avd'

$Emulator = Join-Path $Sdk 'emulator\emulator.exe'
$AvdName  = 'timetrace36'

"[{0}] starting $AvdName ..." -f (Get-Date -Format 'HH:mm:ss')

# Host GL, not swiftshader: software rendering crashes the whole emulator the moment the
# frosted bars are drawn (HANDOFF 41.5 / 43.3). Headless still works with -gpu host.
& $Emulator -avd $AvdName -no-window -no-audio -no-boot-anim -no-snapshot -no-metrics -gpu host

"[{0}] emulator exited with $LASTEXITCODE" -f (Get-Date -Format 'HH:mm:ss')
