# Install Android SDK (command-line tools + platform + build-tools)
# Re-runnable. ASCII only: Windows PowerShell 5.1 reads BOM-less .ps1 files as ANSI.
#
# IMPORTANT (PowerShell 5.1 quirk): with $ErrorActionPreference='Stop', ANY stderr
# output from a native command (curl progress, sdkmanager warnings) is promoted to a
# terminating NativeCommandError. So we keep 'Continue' and check $LASTEXITCODE.
$ErrorActionPreference = 'Continue'
$ProgressPreference = 'SilentlyContinue'

$SdkRoot   = 'C:\Users\Xietao\Documents\AndroidSDK'
$JdkHome   = 'C:\Users\Xietao\.jdks\openjdk-25'
$ToolsZip  = Join-Path $env:TEMP 'commandlinetools-win-16111833_latest.zip'
$ToolsUrl  = 'https://dl.google.com/android/repository/commandlinetools-win-16111833_latest.zip'
$ToolsSha1 = '57d04f2d75eb8e8fffc5000a987e5de4b5a63e9d'

New-Item -ItemType Directory -Force -Path $SdkRoot | Out-Null

function Step($m) { "[{0}] {1}" -f (Get-Date -Format 'HH:mm:ss'), $m }

Step "SDK root: $SdkRoot"
$env:JAVA_HOME = $JdkHome
$env:ANDROID_HOME = $SdkRoot
$env:ANDROID_SDK_ROOT = $SdkRoot

# 1) Download command-line tools
$needDownload = $true
if (Test-Path $ToolsZip) {
  if ((Get-Item $ToolsZip).Length -gt 100MB) { $needDownload = $false }
}
if ($needDownload) {
  Step "downloading cmdline-tools ..."
  & curl.exe -L --fail --retry 3 --silent --show-error -o $ToolsZip $ToolsUrl
  if ($LASTEXITCODE -ne 0) { throw "curl failed with exit $LASTEXITCODE" }
} else {
  Step "zip already present"
}

$hash = (Get-FileHash $ToolsZip -Algorithm SHA1).Hash.ToLower()
Step "sha1=$hash"
if ($hash -ne $ToolsSha1) { throw "sha1 mismatch" }

# 2) Extract. The zip contains a 'cmdline-tools' folder which must become 'latest'.
$staging = Join-Path $SdkRoot '_staging_tools'
if (Test-Path $staging) { Remove-Item $staging -Recurse -Force }
Step "extracting ..."
Add-Type -AssemblyName System.IO.Compression.FileSystem
[System.IO.Compression.ZipFile]::ExtractToDirectory($ToolsZip, $staging)

$target = Join-Path $SdkRoot 'cmdline-tools\latest'
New-Item -ItemType Directory -Force -Path (Split-Path $target) | Out-Null
if (Test-Path $target) { Remove-Item $target -Recurse -Force }
Move-Item (Join-Path $staging 'cmdline-tools') $target
Remove-Item $staging -Recurse -Force

$sdkmanager = Join-Path $target 'bin\sdkmanager.bat'
Step "sdkmanager: $sdkmanager exists=$(Test-Path $sdkmanager)"

# 3) Install packages (skip any already present)
Step "installing packages ..."
$packages = @('platform-tools', 'platforms;android-36', 'build-tools;36.0.0')
& $sdkmanager "--sdk_root=$SdkRoot" @packages
Step "sdkmanager exit=$LASTEXITCODE"

# 4) Accept licenses
Step "accepting licenses ..."
$yes = @()
1..80 | ForEach-Object { $yes += 'y' }
$yes | & $sdkmanager "--sdk_root=$SdkRoot" --licenses
Step "licenses exit=$LASTEXITCODE"

# 5) Verify
Step "verifying installed components:"
$ok = $true
foreach ($d in @('platform-tools\adb.exe', 'platforms\android-36\android.jar', 'build-tools\36.0.0\aapt2.exe', 'build-tools\36.0.0\apksigner.bat', 'licenses\android-sdk-license')) {
  $present = Test-Path (Join-Path $SdkRoot $d)
  if (-not $present) { $ok = $false }
  "{0,-46} {1}" -f $d, $present
}
if ($ok) { Step "SDK READY" } else { Step "SDK INCOMPLETE" }
