param(
    [string]$GoBin = $env:GO_BIN,
    [string]$Abis = 'arm64-v8a,armeabi-v7a,x86_64'
)

$ErrorActionPreference = 'Stop'
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$appLibs = Join-Path $here '..\app\libs'
$build = Join-Path $here '.build'

if (-not $GoBin) {
    $cmd = Get-Command go -ErrorAction SilentlyContinue
    if ($cmd) { $GoBin = $cmd.Source } else { throw 'Go 1.25 or newer not found. Add go to PATH or set GO_BIN.' }
}
Write-Host "Using Go: $GoBin"
& $GoBin version

function Ensure-Repo([string]$Dir, [string]$Url, [string]$Commit) {
    if (-not (Test-Path (Join-Path $Dir '.git'))) {
        New-Item -ItemType Directory -Force -Path (Split-Path -Parent $Dir) | Out-Null
        git clone $Url $Dir
        if ($LASTEXITCODE -ne 0) { throw "clone failed: $Url" }
    }
    $head = (git -C $Dir rev-parse HEAD).Trim()
    if ($head -ne $Commit) {
        git -C $Dir fetch --all --tags
        git -C $Dir checkout --detach $Commit
        if ($LASTEXITCODE -ne 0) { throw "checkout $Commit failed in $Dir" }
    }
    $head = (git -C $Dir rev-parse HEAD).Trim()
    if ($head -ne $Commit) { throw "$Dir is at $head, expected $Commit" }
}

$engines = @(
    @{ Name = 'master'; Dir = 'master'; Repo = 'https://github.com/masterking32/MasterDnsVPN.git'; Commit = '7198b45b86c7def2e226e41bcca3eca8ca2ea502'; Out = 'libmasterdns_client.so' },
    @{ Name = 'storm';  Dir = 'storm';  Repo = 'https://github.com/iampedii/StormDNS.git';            Commit = '74385bc9854d4f4aab9cb7d78dc8c90de75860bd'; Out = 'libstormdns_client.so' },
    @{ Name = 'cotten'; Dir = 'cotten'; Repo = 'https://github.com/WhiteDNS/CottenDns.git';            Commit = 'ac8e86ed83a5006ab320468daaebe759d9574da6'; Out = 'libcottendns_client.so' }
)
$soarCommit = '8e947a7733796954418fbc0027d6f81ea8ec71fb'

foreach ($e in $engines) {
    Ensure-Repo (Join-Path $build $e.Dir) $e.Repo $e.Commit
}
Ensure-Repo (Join-Path $build 'soar') 'https://github.com/getlantern/soar.git' $soarCommit

$targets = @{
    'arm64-v8a'   = @{ Arch = 'arm64'; Arm = '' }
    'armeabi-v7a' = @{ Arch = 'arm';   Arm = '7' }
    'x86_64'      = @{ Arch = 'amd64'; Arm = '' }
}

$env:CGO_ENABLED = '0'
$env:GOOS = 'linux'
if (-not $env:GOPROXY) { $env:GOPROXY = 'https://proxy.golang.org,direct' }

foreach ($abi in $Abis.Split(',')) {
    $abi = $abi.Trim()
    if (-not $targets.ContainsKey($abi)) { throw "Unknown ABI: $abi" }
    $target = $targets[$abi]
    $outDir = Join-Path $appLibs $abi
    New-Item -ItemType Directory -Force -Path $outDir | Out-Null
    $env:GOARCH = $target.Arch
    if ($target.Arm) { $env:GOARM = $target.Arm } else { Remove-Item Env:GOARM -ErrorAction SilentlyContinue }

    Write-Host "=== $abi ($($target.Arch)) ==="
    foreach ($e in $engines) {
        $src = Join-Path $build $e.Dir
        $out = Join-Path $outDir $e.Out
        Push-Location $src
        try {
            # 16 KiB segment alignment: Android 15+ devices may run on 16 KiB pages;
            # a 4 KiB-aligned text segment is only partially mapped there and crashes.
            & $GoBin build -trimpath -ldflags '-s -w -R 16384' -o $out ./cmd/client
            if ($LASTEXITCODE -ne 0) { throw "build failed: $($e.Name) $abi" }
        } finally { Pop-Location }
        Write-Host ("  {0} -> {1} ({2:N1} MB)" -f $e.Name, $e.Out, ((Get-Item $out).Length / 1MB))
    }

    Push-Location (Join-Path $here 'soar-client')
    try {
        $out = Join-Path $outDir 'libsoar_client.so'
        & $GoBin build -trimpath -ldflags '-s -w -R 16384' -o $out .
        if ($LASTEXITCODE -ne 0) { throw "build failed: soar-client $abi" }
        Write-Host ("  soar-client -> libsoar_client.so ({0:N1} MB)" -f ((Get-Item $out).Length / 1MB))
    } finally { Pop-Location }
}

Write-Host 'Done. Binaries copied into platform/android/app/libs/<abi>/'
