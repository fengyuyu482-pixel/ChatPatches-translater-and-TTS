param(
    [switch]$Force
)

$ErrorActionPreference = 'Stop'

$instance = Join-Path $HOME 'Desktop\pcl2\.minecraft\versions\mia1.21.11-Fabric 0.19.3'
$version = (Select-String -LiteralPath "$PSScriptRoot/gradle.properties" -Pattern '^mod[.]version=([0-9A-Za-z.-]+)$').Matches[0].Groups[1].Value
$name = "chatpatches-$version+1.21.11-fabric.jar"
$src = Join-Path $PSScriptRoot "versions/1.21.11-fabric/build/libs/$name"
$mods = Join-Path $instance 'mods'
$dst = Join-Path $mods $name
$bakDir = Join-Path $instance '_backup-mods'
$existing = @(Get-ChildItem -LiteralPath $mods -File -Force -Filter '*chatpatch*.jar')
if ($existing.Count -ne 1 -or $existing[0].Name -notlike 'chatpatches-*+1.21.11-fabric.jar') {
    throw 'Expected exactly one ChatPatches 1.21.11 Fabric jar in MIA.'
}
$original = $existing[0].FullName
$bak = Join-Path $bakDir ((Get-Date -Format 'yyyyMMdd-HHmmss-fff') + '-' + $existing[0].Name)
$temp = Join-Path $mods ('.' + [guid]::NewGuid().ToString() + '.tmp')
$hash = (Get-FileHash -LiteralPath $src -Algorithm SHA256).Hash
$oldHash = (Get-FileHash -LiteralPath $original -Algorithm SHA256).Hash
if ($oldHash -eq $hash -and $original -eq $dst) { Write-Host "Already installed: $dst"; return }

# Read every entry before touching the installed jar.
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::OpenRead($src)
try {
    if (!$zip.GetEntry('fabric.mod.json') -or !$zip.GetEntry('assets/chatpatches/languages.json')) {
        throw 'Missing Fabric metadata or language registry.'
    }
    foreach ($entry in $zip.Entries) {
        $stream = $entry.Open()
        try { $stream.CopyTo([System.IO.Stream]::Null) } finally { $stream.Dispose() }
    }
} finally { $zip.Dispose() }

$game = Get-CimInstance Win32_Process -Filter "Name='java.exe' OR Name='javaw.exe'" |
    Where-Object { $_.CommandLine -match 'minecraft|fabric-loader|net\.fabricmc' }
if ($game -and !$Force) { throw 'Exit Minecraft before replacing the mod.' }
New-Item -ItemType Directory -Force -Path $bakDir | Out-Null
$moved = $false
$installed = $false
try {
    Copy-Item -LiteralPath $src -Destination $temp
    if ((Get-FileHash -LiteralPath $temp).Hash -ne $hash) { throw 'Staging hash mismatch.' }
    if ((Get-FileHash -LiteralPath $original).Hash -ne $oldHash) { throw 'Existing mod changed.' }
    Move-Item -LiteralPath $original -Destination $bak
    $moved = $true
    Move-Item -LiteralPath $temp -Destination $dst
    $installed = $true
    if ((Get-FileHash -LiteralPath $dst).Hash -ne $hash) { throw 'Installed hash mismatch.' }
} catch {
    if ($installed) { Remove-Item -LiteralPath $dst }
    if ($moved) { Copy-Item -LiteralPath $bak -Destination $original }
    throw
} finally {
    if (Test-Path -LiteralPath $temp) { Remove-Item -LiteralPath $temp }
}
Write-Host "[OK] installed: $dst"
Write-Host "[OK] sha256: $hash"
Write-Host "[OK] backup: $bak"
