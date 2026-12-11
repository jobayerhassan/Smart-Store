$ErrorActionPreference='Stop'
$projectRoot=Split-Path -Parent $PSScriptRoot
$releaseRoot=Join-Path $projectRoot 'release'
$builtApk=Join-Path $projectRoot 'android/app/build/outputs/apk/release/app-release.apk'
if(-not(Test-Path -LiteralPath $builtApk)){throw 'Build and verify the release APK first.'}
New-Item -ItemType Directory -Force $releaseRoot | Out-Null
$apk=Join-Path $releaseRoot 'Smart-Store-Android.apk'
if(Test-Path -LiteralPath $apk){$previous=Join-Path $releaseRoot 'Smart-Store-Android-previous.apk';if(-not(Test-Path -LiteralPath $previous)){Copy-Item -LiteralPath $apk -Destination $previous}}
Copy-Item -LiteralPath $builtApk -Destination $apk -Force
Copy-Item -LiteralPath (Join-Path $projectRoot 'android/Install-on-Phone.txt') -Destination (Join-Path $releaseRoot 'Install-Android.txt') -Force
Copy-Item -LiteralPath (Join-Path $projectRoot 'docs/SETUP-BN.md') -Destination (Join-Path $releaseRoot 'SETUP-BN.md') -Force
$files=@(
 Get-Item -LiteralPath (Join-Path $projectRoot 'README.md'),(Join-Path $projectRoot 'MEMBER_TASKS.md'),(Join-Path $projectRoot '.gitignore'),(Join-Path $projectRoot 'Build-Android.cmd')
 Get-ChildItem -LiteralPath (Join-Path $projectRoot 'android') -File | Where-Object {$_.Name -in @('.gitignore','README.md','TASKS.md','VERIFICATION.md','THIRD-PARTY-NOTICES.md','Install-on-Phone.txt','build.gradle','settings.gradle','gradle.properties','gradlew','gradlew.bat','store-config.example.properties')}
 Get-ChildItem -LiteralPath (Join-Path $projectRoot 'android/gradle') -File -Recurse
 Get-Item -LiteralPath (Join-Path $projectRoot 'android/app/build.gradle'),(Join-Path $projectRoot 'android/app/proguard-rules.pro')
 Get-ChildItem -LiteralPath (Join-Path $projectRoot 'android/app/src') -File -Recurse
 Get-ChildItem -LiteralPath (Join-Path $projectRoot 'android/docs/v2') -File -Recurse
 Get-ChildItem -LiteralPath (Join-Path $projectRoot 'backend') -File -Recurse
 Get-Item -LiteralPath (Join-Path $projectRoot 'docs/SETUP-BN.md'),(Join-Path $projectRoot 'docs/CODE-MAP.md'),(Join-Path $projectRoot 'docs/TEAM-V2.md'),(Join-Path $projectRoot 'docs/REQUIREMENTS-V2.md')
 Get-Item -LiteralPath (Join-Path $projectRoot 'docs/LOGIN-REDESIGN.md'),(Join-Path $projectRoot 'docs/LIVE-SETUP-BN.md')
 Get-Item -LiteralPath (Join-Path $projectRoot 'scripts/build-android.ps1'),(Join-Path $projectRoot 'scripts/package-v2.ps1'),(Join-Path $projectRoot 'scripts/generate-catalog.cjs')
)
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zipPath=Join-Path $releaseRoot 'Smart-Store-Android.zip'
$stream=[IO.File]::Open($zipPath,[IO.FileMode]::Create)
$zip=[IO.Compression.ZipArchive]::new($stream,[IO.Compression.ZipArchiveMode]::Create)
try{
 foreach($file in $files){
   $relative=$file.FullName.Substring($projectRoot.Length+1).Replace('\','/')
   if($relative -match '(store-config\.properties|local\.properties|\.jks$|\.keystore$|\.env$|\.db$)'){throw 'Private file cannot be packaged.'}
   [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,$file.FullName,"SmartStore/$relative") | Out-Null
 }
 [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,$apk,'Smart-Store-Android.apk')|Out-Null
 [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,(Join-Path $projectRoot 'android/Install-on-Phone.txt'),'START-HERE.txt')|Out-Null
}finally{$zip.Dispose();$stream.Dispose()}
$hashes=foreach($file in @($apk,$zipPath)){$h=Get-FileHash -LiteralPath $file -Algorithm SHA256;'{0}  {1}' -f $h.Hash.ToLower(),[IO.Path]::GetFileName($file)}
Set-Content -LiteralPath (Join-Path $releaseRoot 'Android-SHA256SUMS.txt') -Value $hashes -Encoding ascii
Get-Item -LiteralPath $apk,$zipPath | Select-Object Name,Length
