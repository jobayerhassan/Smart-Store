param([switch]$Test)
$ErrorActionPreference='Stop'
$projectRoot=Split-Path -Parent $PSScriptRoot
$androidRoot=Join-Path $projectRoot 'android'
$localJdk=Join-Path $projectRoot '.tools/jdk17/jdk-17.0.20.1+1'
if(Test-Path -LiteralPath $localJdk){$env:JAVA_HOME=$localJdk}
if(-not $env:JAVA_HOME){throw 'Set JAVA_HOME to a JDK 17 installation, or use Android Studio with JDK 17.'}
$gradle=Join-Path $projectRoot '.tools/gradle/gradle-8.11.1/bin/gradle.bat'
if(-not(Test-Path -LiteralPath $gradle)){$gradle=Join-Path $androidRoot 'gradlew.bat'}
$env:GRADLE_USER_HOME=Join-Path $projectRoot '.gradle-home'
$androidUser=Join-Path $projectRoot '.tools/android-user'
if(Test-Path -LiteralPath $androidUser){$env:ANDROID_USER_HOME=$androidUser}
# OneDrive can add ReadOnly attributes to generated directories. Clear only build output attributes.
$buildRoot=[IO.Path]::GetFullPath((Join-Path $androidRoot 'app/build'))
if(-not $buildRoot.StartsWith([IO.Path]::GetFullPath($androidRoot)+[IO.Path]::DirectorySeparatorChar)){throw 'Build path outside Android workspace.'}
if(Test-Path -LiteralPath $buildRoot){
 Get-Item -LiteralPath $buildRoot | ForEach-Object { $_.Attributes=$_.Attributes -band (-bnot [IO.FileAttributes]::ReadOnly) }
 Get-ChildItem -LiteralPath $buildRoot -Recurse -Force | ForEach-Object { $_.Attributes=$_.Attributes -band (-bnot [IO.FileAttributes]::ReadOnly) }
}
$tasks=@(':app:assembleRelease')
if($Test){$tasks+=@(':app:testDebugUnitTest',':app:lintRelease')}
& $gradle -p $androidRoot @tasks --continue --console=plain
if($LASTEXITCODE -ne 0){throw 'Android checks failed. Read the first error above.'}
Write-Output ('APK: '+(Join-Path $androidRoot 'app/build/outputs/apk/release/app-release.apk'))
