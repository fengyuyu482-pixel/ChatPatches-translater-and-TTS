$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$version = (Select-String -Path "$root/gradle.properties" -Pattern '^mod[.]version=(.+)$').Matches[0].Groups[1].Value
$jar = "$root/versions/1.21.11-fabric/build/libs/chatpatches-$version+1.21.11-fabric.jar"
if (!(Test-Path -LiteralPath $jar)) { throw 'Build the 1.21.11 Fabric jar first.' }
$cache = "$HOME/.gradle/caches/modules-2/files-2.1"
$gson = (Get-ChildItem "$cache/com.google.code.gson/gson/2.13.2" -Recurse -Filter 'gson-2.13.2.jar' | Select-Object -First 1).FullName
$log = (Get-ChildItem "$cache/org.slf4j/slf4j-api/2.0.17" -Recurse -Filter 'slf4j-api-2.0.17.jar' | Select-Object -First 1).FullName
$out = Join-Path $root 'build/offline-checks'
New-Item -ItemType Directory -Force -Path $out | Out-Null
$cp = "$out;$jar;$gson;$log"
& javac -proc:none -encoding UTF-8 -cp $cp -d $out "$PSScriptRoot/ChatPatches.java" "$PSScriptRoot/Regression.java"
if ($LASTEXITCODE) { throw 'Check compilation failed' }
& java -cp $cp obro1961.chatpatches.translate.Regression
if ($LASTEXITCODE) { throw 'Offline checks failed' }
