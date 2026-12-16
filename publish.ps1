$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$env:GIT_DIR="$pwd\.secrets\repository"; $env:GIT_WORK_TREE="$pwd"; 
$repo='anbeoxxx/ai-usage-widget'
function Assert-PublishSuccess { if($LASTEXITCODE -ne 0){throw 'Publish stopped'} }
gh auth status
Assert-PublishSuccess
gh repo create $repo --public
Assert-PublishSuccess
gh repo deploy-key add .secrets/deploy.pub --allow-write --title widget -R $repo
Assert-PublishSuccess
$pass=(Get-Content .secrets/password -Raw).Trim()
$values=@{
 ANDROID_KEYSTORE_BASE64=[Convert]::ToBase64String([IO.File]::ReadAllBytes("$PSScriptRoot/.secrets/release.jks"))
 ANDROID_KEYSTORE_PASSWORD=$pass
 ANDROID_KEY_ALIAS='release'
 ANDROID_KEY_PASSWORD=$pass
}
foreach($entry in $values.GetEnumerator()){
 $entry.Value | gh secret set $entry.Key -R $repo
 Assert-PublishSuccess
}
git -c 'core.sshCommand=ssh -i .secrets/deploy -o IdentitiesOnly=yes' push -u origin main
Assert-PublishSuccess