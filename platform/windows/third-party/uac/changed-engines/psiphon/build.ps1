param(
    [string]$WorkDir = (Join-Path $env:TEMP 'uac-psiphon-build'),
    [string]$OutFile = (Join-Path $PSScriptRoot '..\..\runtime\windows-x64\uac-psiphon.exe')
)
$ErrorActionPreference = 'Stop'

$Repo = 'https://github.com/Psiphon-Labs/psiphon-tunnel-core.git'
$Commit = '97c7eb11de4e7f5ebb3cfe7ee4c823764ca6aa21'   # tag v2.0.44
$GoVersion = 'go1.26.10'
$BuildDate = '2026-11-26T22:02:01+00:00'
$Tags = 'PSIPHON_ENABLE_INPROXY,PSIPHON_ENABLE_REFRACTION_NETWORKING'
$ExpectedSha256 = '72081f7adc676296341d6f18d4dac8477310dab5411f1c5f4b4fea9ab8ff098b'

function Invoke-Checked([string]$Program, [string[]]$Arguments) {
    $ErrorActionPreference = 'Continue'
    & $Program @Arguments 2>&1 | ForEach-Object { "$_" } | Out-Host
    if ($LASTEXITCODE -ne 0) { throw "$Program $($Arguments[0]) failed with exit code $LASTEXITCODE" }
}

$source = Join-Path $WorkDir 'psiphon-tunnel-core'
if (-not (Test-Path (Join-Path $source '.git'))) {
    New-Item -ItemType Directory -Force $source | Out-Null
    Invoke-Checked git @('-C', $source, 'init', '-q')
    Invoke-Checked git @('-C', $source, 'remote', 'add', 'origin', $Repo)
}
$ErrorActionPreference = 'Continue'; git -C $source cat-file -e $Commit 2>$null; $present = $LASTEXITCODE -eq 0; $ErrorActionPreference = 'Stop'
if (-not $present) { Invoke-Checked git @('-C', $source, 'fetch', '-q', '--depth', '1', 'origin', $Commit) }
Invoke-Checked git @('-C', $source, '-c', 'core.autocrlf=false', 'checkout', '-q', '--force', $Commit)
Invoke-Checked git @('-C', $source, 'clean', '-q', '-f', '-d', '-x')

$package = Join-Path $source 'UacPsiphon'
New-Item -ItemType Directory -Force $package | Out-Null
Copy-Item (Join-Path $PSScriptRoot '*.go') $package
Copy-Item (Join-Path $PSScriptRoot 'uac-psiphon.syso') $package   # the name that Windows shows, see uac-psiphon.rc
Copy-Item (Join-Path $PSScriptRoot '..\underlay\underlay.go') $package

$dialer = Join-Path $source 'psiphon\TCPConn.go'
$text = [IO.File]::ReadAllText($dialer)
$old = 'if config.DeviceBinder != nil {'
if (($text -split [regex]::Escape($old)).Count -ne 2) { throw "TCPConn.go has changed: '$old' is not there exactly once" }
[IO.File]::WriteAllText($dialer, $text.Replace($old, 'if config.DeviceBinder != nil && !ipAddrs[index].IsLoopback() {'))

$info = 'github.com/Psiphon-Labs/psiphon-tunnel-core/psiphon/common/buildinfo'
$ldflags = "-s -w -X $info.buildDate=$BuildDate -X $info.buildRepo=$Repo " +
    "-X $info.buildRev=$($Commit.Substring(0, 10)) -X $info.goVersion=$GoVersion"
$settings = @{
    GOTOOLCHAIN = $GoVersion; GOOS = 'windows'; GOARCH = 'amd64'; GOAMD64 = 'v1'
    CGO_ENABLED = '0'; GOFLAGS = ''; GOWORK = 'off'; GOEXPERIMENT = ''
}
$before = @{}
foreach ($name in $settings.Keys) {
    $before[$name] = [Environment]::GetEnvironmentVariable($name)
    [Environment]::SetEnvironmentVariable($name, $settings[$name])
}
$built = Join-Path $WorkDir 'uac-psiphon.exe'
try {
    Push-Location $source
    Invoke-Checked go @('build', '-mod=vendor', '-trimpath', '-buildvcs=false', '-tags', $Tags,
        '-ldflags', $ldflags, '-o', $built, './UacPsiphon')
} finally {
    Pop-Location
    foreach ($name in $before.Keys) { [Environment]::SetEnvironmentVariable($name, $before[$name]) }
}

$sha256 = (Get-FileHash $built -Algorithm SHA256).Hash.ToLowerInvariant()
New-Item -ItemType Directory -Force (Split-Path $OutFile) | Out-Null
Copy-Item -Force $built $OutFile
Write-Host "uac-psiphon.exe $((Get-Item $built).Length) bytes, SHA-256 $sha256"
if ($sha256 -ne $ExpectedSha256) {
    Write-Warning "The checksum differs from the one noted in build.ps1 ($ExpectedSha256). Update it if the sources were changed on purpose."
}
