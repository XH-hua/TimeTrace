# Compile helper: build.ps1 [-Tasks <gradle tasks>] [-Extra <extra args>]
# ASCII only (Windows PowerShell 5.1 reads BOM-less .ps1 files as ANSI).
param(
  [string[]]$Tasks = @(':app:assembleDebug'),
  [string]$Extra = ''
)

$ErrorActionPreference = 'Continue'
$env:JAVA_HOME = 'C:\Users\Xietao\.jdks\openjdk-25'
$env:ANDROID_HOME = 'C:\Users\Xietao\Documents\AndroidSDK'
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME

Set-Location 'C:\Project\DSHarness-Works\TimeTrace'

if ($Extra -ne '') {
  & .\gradlew.bat @Tasks --console=plain $Extra
} else {
  & .\gradlew.bat @Tasks --console=plain
}
$code = $LASTEXITCODE
"GRADLE_EXIT=$code"
# Propagate the failure: printing it while exiting 0 makes every caller believe the build
# succeeded (HANDOFF 39.10 has the incident this caused).
exit $code
