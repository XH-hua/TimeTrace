# Download the Android Emulator and an Android 16 (API 36) x86_64 system image.
# ASCII only (PowerShell 5.1 reads BOM-less .ps1 files as ANSI).
$ErrorActionPreference = 'Continue'
$Sdk = 'C:\Users\Xietao\Documents\AndroidSDK'
$env:JAVA_HOME = 'C:\Users\Xietao\.jdks\openjdk-25'
$A = Join-Path $Sdk 'cmdline-tools\latest\bin\android.exe'

function Step($m) { "[{0}] {1}" -f (Get-Date -Format 'HH:mm:ss'), $m }

foreach ($pkg in @('emulator', 'system-images/android-36/google_apis/x86_64')) {
  Step "installing $pkg ..."
  & $A "--sdk=$Sdk" sdk install $pkg
  Step "  exit=$LASTEXITCODE"
}

Step "installed:"
& $A "--sdk=$Sdk" sdk list 2>&1 | Select-Object -First 15

Step "verifying:"
foreach ($p in @(
  "$Sdk\emulator\emulator.exe",
  "$Sdk\system-images\android-36\google_apis\x86_64\system.img"
)) { "{0,-70} {1}" -f $p, (Test-Path $p) }
Step "EMULATOR SDK READY"
