param(
    [switch]$Force
)

$ErrorActionPreference = 'Stop'

$instance = 'C:\Users\yushu\Desktop\pcl2\.minecraft\versions\mia1.21.11-Fabric 0.19.3'
$src = Join-Path $PSScriptRoot 'versions\1.21.11-fabric\build\libs\chatpatches-2.4.0+1.21.11-fabric.jar'
$mods = Join-Path $instance 'mods'
$dst = Join-Path $mods 'chatpatches-2.4.0+1.21.11-fabric.jar'
$bakDir = Join-Path $instance '_backup-mods'
$bak = Join-Path $bakDir ('chatpatches-before-install-' + (Get-Date -Format 'yyyyMMdd-HHmmss') + '.jar')

if (-not (Test-Path $src)) {
    throw "build jar not found: $src (run build-local.bat first)"
}

# 关键护栏：游戏运行时替换 jar，会让 Fabric 已打开的 ZipFile 偏移失效，
# 下次懒加载 class 时抛 ZipException: invalid LOC header（2026-11-26 实际踩过）。
$game = Get-CimInstance Win32_Process -Filter "Name='java.exe' OR Name='javaw.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'minecraft|fabric-loader|net\.fabricmc' }

if ($game -and -not $Force) {
    Write-Host '[ABORT] 检测到 Minecraft/Fabric 进程还在运行。' -ForegroundColor Red
    $game | Select-Object ProcessId, Name, @{n = 'Cmd'; e = { $_.CommandLine.Substring(0, [Math]::Min(120, $_.CommandLine.Length)) } } | Format-Table -AutoSize
    Write-Host '先完全退出游戏，再运行本脚本。确实要强制覆盖就加 -Force（不推荐）。' -ForegroundColor Yellow
    exit 1
}

New-Item -ItemType Directory -Force -Path $bakDir | Out-Null
if (Test-Path $dst) {
    Copy-Item $dst $bak -Force
}

Copy-Item $src $dst -Force

# 装完立刻校验：哈希一致 + 每个 entry 都能读，避免把半个 jar 装进去。
$srcHash = (Get-FileHash $src -Algorithm SHA256).Hash
$dstHash = (Get-FileHash $dst -Algorithm SHA256).Hash
if ($srcHash -ne $dstHash) {
    if (Test-Path $bak) { Copy-Item $bak $dst -Force }
    throw "hash mismatch after copy (src=$srcHash dst=$dstHash), restored backup"
}

Add-Type -AssemblyName System.IO.Compression.FileSystem
$bad = @()
$z = [System.IO.Compression.ZipFile]::OpenRead($dst)
try {
    foreach ($e in $z.Entries) {
        try {
            $s = $e.Open()
            $buf = New-Object byte[] 8192
            while ($s.Read($buf, 0, $buf.Length) -gt 0) { }
            $s.Dispose()
        } catch {
            $bad += "$($e.FullName): $($_.Exception.Message)"
        }
    }
} finally {
    $z.Dispose()
}

if ($bad.Count -gt 0) {
    if (Test-Path $bak) { Copy-Item $bak $dst -Force }
    $bad | ForEach-Object { Write-Host "BAD ENTRY: $_" -ForegroundColor Red }
    throw "jar validation failed (restored backup)"
}

Write-Host "[OK] installed: $dst" -ForegroundColor Green
Write-Host "[OK] sha256: $dstHash"
Write-Host "[OK] backup:  $bak"
