# Builds and tests a debug APK on a Windows PC with Android Studio/SDK installed.
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$log=Join-Path $PSScriptRoot 'build-output.log'
Start-Transcript -Path $log -Force | Out-Null
try {
    if (!$env:JAVA_HOME) {
        $jbr=Join-Path $env:ProgramFiles 'Android\Android Studio\jbr'
        if (Test-Path "$jbr\bin\java.exe") {$env:JAVA_HOME=$jbr}
    }
    if ($env:JAVA_HOME) {$env:Path="$env:JAVA_HOME\bin;$env:Path"}
    if (!(Get-Command java.exe -ErrorAction SilentlyContinue)) {throw 'Android Studio or a compatible JDK is needed. Install Android Studio first.'}
    if (!$env:ANDROID_HOME) {
        if ($env:ANDROID_SDK_ROOT) {$env:ANDROID_HOME=$env:ANDROID_SDK_ROOT}
        else {$env:ANDROID_HOME=Join-Path $env:LOCALAPPDATA 'Android\Sdk'}
    }
    if (!(Test-Path $env:ANDROID_HOME)) {throw 'Android SDK not found. Install it using Android Studio first.'}
    $env:ANDROID_SDK_ROOT=$env:ANDROID_HOME
    $platform=Join-Path $env:ANDROID_HOME 'platforms\android-35\android.jar'
    $buildtools=Join-Path $env:ANDROID_HOME 'build-tools\35.0.0\aapt2.exe'
    if (!(Test-Path $platform) -or !(Test-Path $buildtools)) {
        $sdkmanager=Get-ChildItem (Join-Path $env:ANDROID_HOME 'cmdline-tools') -Filter sdkmanager.bat -Recurse -ErrorAction SilentlyContinue | Select-Object -First 1
        if (!$sdkmanager) {throw 'Install Android SDK Platform 35, Build Tools 35.0.0 and Android SDK Command-line Tools using Android Studio SDK Manager.'}
        Write-Host 'Installing missing SDK packages. Review any license prompts.'
        & $sdkmanager.FullName '--install' 'platforms;android-35' 'build-tools;35.0.0' 'platform-tools'
        if ($LASTEXITCODE -ne 0 -or !(Test-Path $platform) -or !(Test-Path $buildtools)) {throw 'SDK installation did not complete.'}
    }
    # Missing optional photos must be reported, not mistaken for successful downloads.
    $resourcesOK=$true
    try { & "$PSScriptRoot\setup-assets.ps1" } catch {Write-Warning "Resource download: $_"; $resourcesOK=$false}
    try { & "$PSScriptRoot\verify-assets.ps1" -IncludeOfflineTour } catch {Write-Warning "Resource verification: $_"; $resourcesOK=$false}
    if (!(Test-Path "$PSScriptRoot\gradlew.bat") -or !(Test-Path "$PSScriptRoot\gradle\wrapper\gradle-wrapper.jar")) {
        & "$PSScriptRoot\setup-gradle.ps1"
    }
    & "$PSScriptRoot\gradlew.bat" --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
    if ($LASTEXITCODE -ne 0) {throw 'Gradle build, unit tests or lint failed. Inspect build-output.log.'}
    $apk=Join-Path $PSScriptRoot 'app\build\outputs\apk\debug\app-debug.apk'
    if (!(Test-Path $apk)) {throw 'Expected APK not found.'}
    $output=Join-Path $PSScriptRoot 'build\delivery'
    New-Item -ItemType Directory -Force -Path $output | Out-Null
    Copy-Item $apk (Join-Path $output 'HeritageQuest-debug.apk') -Force
    Write-Host "APK generated: $output\HeritageQuest-debug.apk" -ForegroundColor Green
    if (!$resourcesOK) {Write-Warning 'APK was built but some licensed image/panorama assets are missing. Do not claim these features are verified.'}
    $adb=Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe'
    if (Test-Path $adb) {
        $devices=@(& $adb devices | Where-Object {$_ -match '^\S+\s+device\s*$'})
        if ($devices.Count -eq 1) {
            $serial=($devices[0] -split '\s+')[0]
            & $adb -s $serial install -r $apk
            if ($LASTEXITCODE -eq 0) {& $adb -s $serial shell am start -n 'com.example.heritagequest/.MainActivity'}
            else {Write-Warning 'APK exists but automatic installation failed.'}
        } else {Write-Host 'Connect exactly one authorized Android device or start one emulator for automatic installation.'}
    }
    Write-Host 'Build checks complete. Live UI, cloud, TTS and panorama tests still require verification.'
} catch {Write-Host "FAILED: $_" -ForegroundColor Red; exit 1}
finally {Stop-Transcript | Out-Null}
