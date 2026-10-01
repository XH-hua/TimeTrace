# Create an AVD for testing if one does not exist yet.
# ASCII only (PowerShell 5.1 reads BOM-less .ps1 files as ANSI).
$ErrorActionPreference = 'Continue'

$Sdk      = 'C:\Users\Xietao\Documents\AndroidSDK'
$env:JAVA_HOME = 'C:\Users\Xietao\.jdks\openjdk-25'
$env:ANDROID_HOME = $Sdk
$env:ANDROID_SDK_ROOT = $Sdk

# avdmanager's own JDK check misreads Java 25's version string and rejects it;
# its error message names this override.
$env:SKIP_JDK_VERSION_CHECK = '1'

$AvdManager = Join-Path $Sdk 'cmdline-tools\latest\bin\avdmanager.bat'
$Image      = 'system-images;android-36;google_apis;x86_64'
$AvdName    = 'timetrace36'

function Step($m) { "[{0}] {1}" -f (Get-Date -Format 'HH:mm:ss'), $m }

if (-not (Test-Path $AvdManager)) { throw "avdmanager not found: $AvdManager" }

$existing = & $AvdManager list avd 2>&1 | Out-String
if ($existing -match [regex]::Escape("Name: $AvdName")) {
  Step "AVD '$AvdName' already exists"
} else {
  $devices = & $AvdManager list device 2>&1 | Out-String
  $device = if ($devices -match '"pixel_6"') { 'pixel_6' }
            elseif ($devices -match '"pixel_7"') { 'pixel_7' }
            elseif ($devices -match '"pixel"') { 'pixel' }
            else { $null }
  Step "hw profile: $device"

  $a = @('create', 'avd', '-n', $AvdName, '-k', $Image, '--force')
  if ($device) { $a += @('-d', $device) }

  Step "creating AVD $AvdName ..."
  'no' | & $AvdManager @a
  Step "create exit=$LASTEXITCODE"
}

Step "AVD list:"
& $AvdManager list avd 2>&1 | Select-Object -First 30
