# Install Android SDK platform + build-tools using the new 'android' CLI.
# ASCII only (Windows PowerShell 5.1 reads BOM-less .ps1 files as ANSI).
$ErrorActionPreference = 'Continue'
$ProgressPreference = 'SilentlyContinue'

$SdkRoot = 'C:\Users\Xietao\Documents\AndroidSDK'
$env:JAVA_HOME = 'C:\Users\Xietao\.jdks\openjdk-25'
$A = Join-Path $SdkRoot 'cmdline-tools\latest\bin\android.exe'

function Step($m) { "[{0}] {1}" -f (Get-Date -Format 'HH:mm:ss'), $m }

Step "android CLI: $A exists=$(Test-Path $A)"

foreach ($pkg in @('platforms/android-36', 'build-tools/36.0.0')) {
  Step "installing $pkg ..."
  & $A "--sdk=$SdkRoot" sdk install $pkg
  Step "  exit=$LASTEXITCODE"
}

Step "installed packages:"
& $A "--sdk=$SdkRoot" sdk list 2>&1 | Select-Object -First 20

Step "verifying files:"
$ok = $true
foreach ($d in @('platform-tools\adb.exe', 'platforms\android-36\android.jar', 'build-tools\36.0.0\aapt2.exe', 'build-tools\36.0.0\apksigner.bat', 'build-tools\36.0.0\lib\d8.jar')) {
  $present = Test-Path (Join-Path $SdkRoot $d)
  if (-not $present) { $ok = $false }
  "{0,-46} {1}" -f $d, $present
}
if ($ok) { Step "SDK READY" } else { Step "SDK INCOMPLETE" }
