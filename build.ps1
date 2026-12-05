param([Parameter(Mandatory=$true)][string]$SdkRoot, [Parameter(Mandatory=$true)][string]$JavaHome, [Parameter(Mandatory=$true)][string]$KeyStore)
$ErrorActionPreference='Stop'


$build=Join-Path $PSScriptRoot 'build'
New-Item -ItemType Directory -Force "$build\classes","$build\dex" | Out-Null
$tools=Join-Path $SdkRoot 'build-tools\35.0.0'
$platform=Join-Path $SdkRoot 'platforms\android-35\android.jar'
& "$tools\aapt2.exe" link -o "$build\base.apk" -I $platform --manifest "$PSScriptRoot\AndroidManifest.xml" -A "$PSScriptRoot\assets"
if($LASTEXITCODE){throw 'aapt2 failed'}
# aapt2 on Windows may place backslashes in nested asset ZIP names.
Add-Type -AssemblyName System.IO.Compression.FileSystem
$assetZip=[System.IO.Compression.ZipFile]::Open("$build\base.apk",[System.IO.Compression.ZipArchiveMode]::Update)
try {
    foreach($entry in @($assetZip.Entries)) {
        if($entry.FullName.Contains('\')) {
            $normalized=$entry.FullName.Replace('\','/')
            $replacement=$assetZip.CreateEntry($normalized)
            $sourceStream=$entry.Open()
            $targetStream=$replacement.Open()
            try { $sourceStream.CopyTo($targetStream) } finally { $sourceStream.Dispose(); $targetStream.Dispose() }
            $entry.Delete()
        }
    }
} finally { $assetZip.Dispose() }

& "$JavaHome\bin\javac.exe" --release 8 -encoding UTF-8 -classpath $platform -d "$build\classes" (Get-ChildItem "$PSScriptRoot\src\com\jonathan\ninebot\*.java").FullName
if($LASTEXITCODE){throw 'javac failed'}
& "$JavaHome\bin\jar.exe" cf "$build\classes.jar" -C "$build\classes" .
& "$tools\d8.bat" --lib $platform --min-api 26 --output "$build\dex" "$build\classes.jar"
if($LASTEXITCODE){throw 'd8 failed'}
Copy-Item "$build\base.apk" "$build\unsigned.apk" -Force
& "$JavaHome\bin\jar.exe" uf "$build\unsigned.apk" -C "$build\dex" classes.dex
& "$tools\zipalign.exe" -f -p 4 "$build\unsigned.apk" "$build\aligned.apk"
if (!(Test-Path $KeyStore)) { throw 'Signing keystore not found' }
if (!$env:GRIDE_STORE_PASSWORD) { throw 'Set GRIDE_STORE_PASSWORD' }
if (!$env:GRIDE_KEY_PASSWORD) { $env:GRIDE_KEY_PASSWORD=$env:GRIDE_STORE_PASSWORD }
if (!$env:GRIDE_KEY_ALIAS) { $env:GRIDE_KEY_ALIAS='g2ride' }
& "$tools\apksigner.bat" sign --ks $KeyStore --ks-key-alias $env:GRIDE_KEY_ALIAS --ks-pass env:GRIDE_STORE_PASSWORD --key-pass env:GRIDE_KEY_PASSWORD --out "$PSScriptRoot\..\Ninebot-GRide-v0.3.3.apk" "$build\aligned.apk"
if($LASTEXITCODE){throw 'sign failed'}
& "$tools\apksigner.bat" verify --verbose "$PSScriptRoot\..\Ninebot-GRide-v0.3.3.apk"






