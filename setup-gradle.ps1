$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$version='8.11.1'
$zip=Join-Path $env:TEMP "gradle-$version-bin.zip"
$dir=Join-Path $env:TEMP "heritagequest-gradle-$version"
$url="https://services.gradle.org/distributions/gradle-$version-bin.zip"
if (!(Test-Path $zip)) { & curl.exe --fail --location --retry 2 --output $zip $url; if($LASTEXITCODE -ne 0){throw 'Gradle download failed'} }
$expected=(Invoke-RestMethod "$url.sha256").ToString().Trim().Split()[0]
if((Get-FileHash $zip -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expected.ToLowerInvariant()){throw 'Gradle checksum mismatch. Delete the temp ZIP and retry.'}
Expand-Archive $zip $dir -Force
$gradle=Join-Path $dir "gradle-$version/bin/gradle.bat"
if (!$env:JAVA_HOME -and (Test-Path 'C:\Program Files\Android\Android Studio\jbr')) {$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'}
& $gradle wrapper --gradle-version $version --distribution-type bin
if ($LASTEXITCODE -ne 0){throw 'Gradle wrapper setup failed. Check JDK, SDK and network.'}
