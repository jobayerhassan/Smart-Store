$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$releaseRoot = Join-Path $projectRoot 'release'
$builtApk = Join-Path $projectRoot 'android/app/build/outputs/apk/release/app-release.apk'

if (-not (Test-Path -LiteralPath $builtApk)) {
    throw 'Build and verify the release APK first.'
}

New-Item -ItemType Directory -Force $releaseRoot | Out-Null
$apk = Join-Path $releaseRoot 'Smart-Store-Android.apk'
if (Test-Path -LiteralPath $apk) {
    $previous = Join-Path $releaseRoot 'Smart-Store-Android-previous.apk'
    if (-not (Test-Path -LiteralPath $previous)) {
        Copy-Item -LiteralPath $apk -Destination $previous
    }
}
Copy-Item -LiteralPath $builtApk -Destination $apk -Force
Copy-Item -LiteralPath (Join-Path $projectRoot 'android/Install-on-Phone.txt') `
    -Destination (Join-Path $releaseRoot 'START-HERE.txt') -Force

$relativeFiles = @(
    'README.md',
    'MEMBER_TASKS.md',
    'FINAL-STATUS-BN.md',
    'CHANGELOG-2.2.0.md',
    'CHANGELOG-2.3.0.md',
    '.gitignore',
    'Build-Android.cmd',
    'android/.gitignore',
    'android/README.md',
    'android/VERIFICATION.md',
    'android/THIRD-PARTY-NOTICES.md',
    'android/Install-on-Phone.txt',
    'android/build.gradle',
    'android/settings.gradle',
    'android/gradle.properties',
    'android/gradlew',
    'android/gradlew.bat',
    'android/store-config.example.properties',
    'android/app/build.gradle',
    'android/app/proguard-rules.pro',
    'backend/README.md',
    'backend/config.toml',
    'docs/CODE-MAP.md',
    'docs/OOP-CLASS-MAP-BN.md',
    'docs/PROJECT-STRUCTURE.md',
    'docs/LIVE-SETUP-BN.md',
    'docs/LOGIN-REDESIGN.md',
    'docs/REQUIREMENTS-V2.md',
    'scripts/build-android.ps1',
    'scripts/package-v2.ps1',
    'scripts/generate-catalog.cjs'
)

foreach ($directory in @(
    'android/gradle/wrapper',
    'android/app/src',
    'android/docs/v2',
    'backend',
    'docs'
)) {
    if (Test-Path -LiteralPath (Join-Path $projectRoot $directory)) {
        $relativeFiles += Get-ChildItem -LiteralPath (Join-Path $projectRoot $directory) -File -Recurse |
            ForEach-Object { $_.FullName.Substring($projectRoot.Length + 1).Replace('\', '/') }
    }
}

$relativeFiles = $relativeFiles | Sort-Object -Unique
$resolvedFiles = foreach ($relative in $relativeFiles) {
    $fullPath = Join-Path $projectRoot $relative
    if (-not (Test-Path -LiteralPath $fullPath -PathType Leaf)) {
        throw "Required packaging file is missing: $relative"
    }
    if ($relative -match '(^|/)(store-config\.properties|local\.properties)$|\.jks$|\.keystore$|(^|/)\.env$|\.db$') {
        throw "Private/local file cannot be packaged: $relative"
    }
    Get-Item -LiteralPath $fullPath
}

Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zipPath = Join-Path $releaseRoot 'Smart-Store-Android.zip'
if (Test-Path -LiteralPath $zipPath) { Remove-Item -LiteralPath $zipPath -Force }

$stream = [IO.File]::Open($zipPath, [IO.FileMode]::Create)
$zip = [IO.Compression.ZipArchive]::new($stream, [IO.Compression.ZipArchiveMode]::Create)
try {
    foreach ($file in $resolvedFiles) {
        $relative = $file.FullName.Substring($projectRoot.Length + 1).Replace('\', '/')
        [IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
            $zip, $file.FullName, "SmartStore/$relative"
        ) | Out-Null
    }
    [IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
        $zip, $apk, 'Smart-Store-Android.apk'
    ) | Out-Null
    [IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
        $zip, (Join-Path $releaseRoot 'START-HERE.txt'), 'START-HERE.txt'
    ) | Out-Null
}
finally {
    $zip.Dispose()
    $stream.Dispose()
}

$hashes = foreach ($file in @($apk, $zipPath)) {
    $hash = Get-FileHash -LiteralPath $file -Algorithm SHA256
    '{0}  {1}' -f $hash.Hash.ToLower(), [IO.Path]::GetFileName($file)
}
Set-Content -LiteralPath (Join-Path $releaseRoot 'Android-SHA256SUMS.txt') `
    -Value $hashes -Encoding ascii
Get-Item -LiteralPath $apk, $zipPath | Select-Object Name, Length
