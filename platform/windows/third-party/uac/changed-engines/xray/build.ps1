param(
    [string]$Work = (Join-Path $PSScriptRoot "..\..\build\engines\xray"),
    [string]$OutFile = (Join-Path $PSScriptRoot "..\..\runtime\windows-x64\uac-xray.exe")
)
$ErrorActionPreference = "Stop"

$repo = "https://github.com/XTLS/Xray-core.git"
$version = "26.7.28"
$commit = "5ca6f4b7d4dc20a881d4330e498892697627ec0c"
$goVersion = "go1.26.10"
$expectedSha256 = "bb4f815e8bbba89ca4eeeefc6bc06420ad08207f4f4247cde01e2b5ca5a3a61b"

function Invoke-Checked([string]$Program, [string[]]$Arguments) {
    $ErrorActionPreference = "Continue"
    & $Program @Arguments 2>&1 | ForEach-Object { "$_" } | Out-Host
    if ($LASTEXITCODE -ne 0) { throw "$Program $($Arguments[0]) failed with exit code $LASTEXITCODE" }
}

$source = Join-Path $Work "Xray-core"
if (-not (Test-Path -LiteralPath (Join-Path $source ".git"))) {
    New-Item -ItemType Directory -Force $source | Out-Null
    Invoke-Checked git @("-C", $source, "init", "-q")
    Invoke-Checked git @("-C", $source, "remote", "add", "origin", $repo)
    Invoke-Checked git @("-C", $source, "fetch", "-q", "--depth", "1", "origin", $commit)
    Invoke-Checked git @("-C", $source, "-c", "core.autocrlf=false", "checkout", "-q", $commit)
}
if ((git -C $source rev-parse HEAD) -ne $commit -or (git -C $source status --porcelain)) {
    throw "Expected a clean Xray checkout of $commit in $source"
}

$main = Join-Path $source "main"
$overlay = Join-Path $Work "overlay.json"
$files = @{
    (Join-Path $main "underlay.go") = (Resolve-Path (Join-Path $PSScriptRoot "..\underlay\underlay.go")).Path
    (Join-Path $main "underlay_xray.go") = (Join-Path $PSScriptRoot "underlay_xray.go")
    (Join-Path $main "underlay_xray_test.go") = (Join-Path $PSScriptRoot "underlay_xray_test.go")
}
[IO.File]::WriteAllText($overlay, (@{ Replace = $files } | ConvertTo-Json))

$settings = @{
    GOTOOLCHAIN = $goVersion; GOOS = "windows"; GOARCH = "amd64"; GOAMD64 = "v1"
    CGO_ENABLED = "0"; GOFLAGS = ""; GOWORK = "off"; GOEXPERIMENT = ""
}
$before = @{}
foreach ($name in $settings.Keys) {
    $before[$name] = [Environment]::GetEnvironmentVariable($name)
    [Environment]::SetEnvironmentVariable($name, $settings[$name])
}
$built = Join-Path $Work "uac-xray.exe"
$about = Join-Path $main "uac-xray.syso"
Push-Location -LiteralPath $source
try {
    Copy-Item -LiteralPath (Join-Path $PSScriptRoot "uac-xray.syso") $about
    Invoke-Checked go @("test", "-count=1", "-v", "-overlay", $overlay, "-run",
        "OrdinaryStart|InternetStarts|LocalDestinations|UnreachableDestinations|UnboundUdp|NameWithSeveral", "./main")
    Invoke-Checked go @("build", "-overlay", $overlay, "-trimpath", "-buildvcs=false", "-gcflags=all=-l=4",
        "-ldflags=-X github.com/xtls/xray-core/core.build=$($commit.Substring(0, 7)) -s -w -buildid=", "-o", $built, "./main")
} finally {
    Remove-Item -LiteralPath $about -ErrorAction SilentlyContinue
    Pop-Location
    foreach ($name in $before.Keys) { [Environment]::SetEnvironmentVariable($name, $before[$name]) }
}

$line = (& $built version | Select-Object -First 1)
if ($line -notmatch "^Xray $([regex]::Escape($version)) .* $($commit.Substring(0, 7)) ") { throw "Unexpected Xray build: $line" }
$sha256 = (Get-FileHash -LiteralPath $built -Algorithm SHA256).Hash.ToLower()
New-Item -ItemType Directory -Force (Split-Path $OutFile) | Out-Null
Copy-Item -LiteralPath $built -Destination $OutFile -Force
"$line"
"uac-xray.exe sha256 $sha256"
if ($sha256 -ne $expectedSha256) {
    Write-Warning "The checksum differs from the one noted in build.ps1 ($expectedSha256). Update it if the sources were changed on purpose."
}
