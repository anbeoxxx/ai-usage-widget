param([switch]$BuildOnly)
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$env:GIT_DIR="$pwd\.secrets\repository"
$env:GIT_WORK_TREE="$pwd"
$env:JAVA_HOME=(Get-ChildItem .secrets -Directory -Filter 'jdk-17*' | Select-Object -First 1).FullName
$env:ANDROID_HOME="$pwd\.secrets\sdk"
$env:GRADLE_USER_HOME="$pwd\.secrets\gradle"
$env:ANDROID_USER_HOME="$pwd\.secrets\android"
$env:JAVA_TOOL_OPTIONS="-Duser.home=$pwd\.secrets"
function Assert-ReleaseStep {if($LASTEXITCODE){throw "Release step failed ($LASTEXITCODE)"}}
$code=2
if(Test-Path dist/version.json){$code=1+[int](Get-Content dist/version.json -Raw | ConvertFrom-Json).versionCode}
try {
 $env:ANDROID_KEY_ALIAS='release'
 $env:ANDROID_KEYSTORE_PASSWORD=(Get-Content .secrets/password -Raw).Trim()
 $env:ANDROID_KEY_PASSWORD=$env:ANDROID_KEYSTORE_PASSWORD
 & .\gradlew.bat "-PwidgetVersion=$code" testDebugUnitTest assembleRelease --max-workers=2
 Assert-ReleaseStep
} finally {
 $env:ANDROID_KEYSTORE_PASSWORD=$null
 $env:ANDROID_KEY_PASSWORD=$null
 $env:ANDROID_KEY_ALIAS=$null
}
$out='app/build/outputs/apk/release'
$info=(Get-Content "$out/output-metadata.json" -Raw | ConvertFrom-Json).elements[0]
if($info.versionCode -ne $code){throw 'Version mismatch'}
& "$env:JAVA_HOME/bin/java.exe" -jar "$env:ANDROID_HOME/build-tools/34.0.0/lib/apksigner.jar" verify --verbose "$out/app-release.apk"
Assert-ReleaseStep
[IO.Directory]::CreateDirectory("$pwd/dist") | Out-Null
Copy-Item "$out/app-release.apk" dist/app-release.apk
@{versionCode=$code;versionName=$info.versionName;url='https://github.com/anbeoxxx/ai-usage-widget/releases/download/android-latest/app-release.apk'} | ConvertTo-Json | Set-Content dist/version.json -Encoding ascii
Get-FileHash dist/app-release.apk
if($BuildOnly){return}
git add -- dist/app-release.apk dist/version.json
Assert-ReleaseStep
git commit -m "Release Android $code" -- dist/app-release.apk dist/version.json
Assert-ReleaseStep
git -c 'core.sshCommand=ssh -i .secrets/deploy -o IdentitiesOnly=yes -o BatchMode=yes -o UserKnownHostsFile=.secrets/hosts -o ConnectTimeout=12' push origin main
Assert-ReleaseStep
