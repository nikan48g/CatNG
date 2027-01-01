param([string]$Work = (Join-Path $PSScriptRoot "..\..\build\engines\openvpn"))

$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"
[Net.ServicePointManager]::SecurityProtocol = "Tls12"

$openVpn = "2.7.10"
$openSsl = "3.5.10"
$nasmVersion = "2.16.03"
$root = (Resolve-Path (Join-Path $PSScriptRoot "..\..\..")).Path
$dest = Join-Path $root "desktop\runtime\windows-x64\uac-openvpn.exe"
$stamp = Join-Path (Split-Path $dest) "uac-openvpn.inputs.sha256"
$downloads = Join-Path $Work "dl"
$build = Join-Path $Work "rebuild"

function Get-Pinned([string]$Url, [string]$Name, [string]$Sha256) {
    $file = Join-Path $downloads $Name
    if (-not (Test-Path -LiteralPath $file)) { Invoke-WebRequest $Url -OutFile $file -UseBasicParsing }
    $actual = (Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash
    if ($actual -ne $Sha256) { throw "Checksum of $file is $actual, expected $Sha256" }
    return $file
}

function Get-TextSha([string]$Path) {
    $sha = [Security.Cryptography.SHA256]::Create()
    try {
        $text = [IO.File]::ReadAllText($Path).Replace("`r`n", "`n")
        return [BitConverter]::ToString($sha.ComputeHash([Text.Encoding]::UTF8.GetBytes($text))).Replace("-", "").ToLower()
    } finally { $sha.Dispose() }
}

function Invoke-Tool([string]$What, [string]$Exe, [string[]]$Arguments) {
    $ErrorActionPreference = "Continue"
    & $Exe @Arguments 2>&1 | ForEach-Object { "$_" } | Add-Content -LiteralPath $log -Encoding UTF8
    $code = $LASTEXITCODE
    $ErrorActionPreference = "Stop"
    if ($code -ne 0) { throw "$What failed with exit code $code, see $log" }
}

$recipeSha = Get-TextSha $PSCommandPath
$patchSha = Get-TextSha (Join-Path $PSScriptRoot "pipe-tun.patch")
New-Item -ItemType Directory -Force $downloads, (Split-Path $dest) | Out-Null
if (Test-Path -LiteralPath $build) { Remove-Item -LiteralPath $build -Recurse -Force }
New-Item -ItemType Directory -Force $build, "$build\include" | Out-Null
$log = Join-Path $build "build.log"

$openVpnArchive = Get-Pinned "https://github.com/OpenVPN/openvpn/releases/download/v$openVpn/openvpn-$openVpn.tar.gz" `
    "openvpn-$openVpn.tar.gz" "0584613ade97a5ab67bf3e7b99feaaf6a70d50f8a2600a66cc32ed2458d64d63"
$openSslArchive = Get-Pinned "https://github.com/openssl/openssl/releases/download/openssl-$openSsl/openssl-$openSsl.tar.gz" `
    "openssl-$openSsl.tar.gz" "809c73022dfbda5dc7c6c6908cb838d59cbbace61c02f4e6b5cbf0b3c456ca03"
$tapHeader = Get-Pinned "https://raw.githubusercontent.com/OpenVPN/tap-windows6/9.27.0/src/tap-windows.h" `
    "tap-windows-9.27.0.h" "0b9ea5e4b4dc2c2764fde3383440af9a11a1ead3f2a4bbec674be40da384d10e"
$perlArchive = Get-Pinned "https://strawberryperl.com/download/5.32.1.1/strawberry-perl-5.32.1.1-64bit-portable.zip" `
    "strawberry-perl-5.32.1.1-64bit-portable.zip" "692646105b0f5e058198a852dc52a48f1cebcaf676d63bbdeae12f4eaee9bf5c"
$nasmArchive = Get-Pinned "https://www.nasm.us/pub/nasm/releasebuilds/$nasmVersion/win64/nasm-$nasmVersion-win64.zip" `
    "nasm-$nasmVersion-win64.zip" "3ee4782247bcb874378d02f7eab4e294a84d3d15f3f6ee2de2f47a46aa7226e6"

$tar = Join-Path $env:SystemRoot "System32\tar.exe"
Invoke-Tool "Unpacking OpenVPN" $tar @("-xzf", $openVpnArchive, "-C", $build)
Invoke-Tool "Unpacking OpenSSL" $tar @("-xzf", $openSslArchive, "-C", $build)
Invoke-Tool "Unpacking NASM" $tar @("-xf", $nasmArchive, "-C", $build)
$perl = Join-Path $Work "perl"
if (-not (Test-Path -LiteralPath "$perl\perl\bin\perl.exe")) {
    New-Item -ItemType Directory -Force $perl | Out-Null
    Invoke-Tool "Unpacking Perl" $tar @("-xf", $perlArchive, "-C", $perl)
}
Copy-Item -LiteralPath $tapHeader -Destination "$build\include\tap-windows.h"

$vswhere = Join-Path ${env:ProgramFiles(x86)} "Microsoft Visual Studio\Installer\vswhere.exe"
$vs = & $vswhere -latest -version "[17.0,18.0)" -products * -requires Microsoft.VisualStudio.Component.VC.Tools.x86.x64 -property installationPath
if (-not $vs) { throw "Visual Studio 2022 with the C++ x64 tools is not installed" }
$cmake = Join-Path $vs "Common7\IDE\CommonExtensions\Microsoft\CMake\CMake\bin\cmake.exe"
if (-not (Test-Path -LiteralPath $cmake)) { $cmake = "C:\AndroidSdk\cmake\3.22.1\bin\cmake.exe" }

$savedEnvironment = [Environment]::GetEnvironmentVariables("Process")
try {
    foreach ($name in "CL", "_CL_", "LINK", "_LINK_", "CFLAGS", "LDFLAGS", "PERL5LIB", "PERL5OPT") {
        [Environment]::SetEnvironmentVariable($name, $null)
    }
    foreach ($line in (& $env:ComSpec /d /c "`"$vs\VC\Auxiliary\Build\vcvars64.bat`" >nul 2>&1 && set")) {
        $split = $line.IndexOf("=")
        if ($split -gt 0) { [Environment]::SetEnvironmentVariable($line.Substring(0, $split), $line.Substring($split + 1)) }
    }
    $env:PATH = "$perl\perl\bin;$build\nasm-$nasmVersion;$env:PATH"

    $ssl = Join-Path $build "openssl-$openSsl"
    Push-Location -LiteralPath $ssl
    try {
        Invoke-Tool "OpenSSL Configure" "perl" @("Configure", "VC-WIN64A", "no-shared", "no-tests", "no-docs", "no-apps",
            "no-engine", "no-dso", "no-module", "no-legacy", "no-autoload-config", "no-quic", "no-srp", "no-psk",
            "--prefix=C:\Windows\System32\uac-none", "--openssldir=C:\Windows\System32\uac-none")
        $env:CL = "/MP"
        Invoke-Tool "OpenSSL build" "nmake" @("/nologo", "build_libs")
        $env:CL = $null
    } finally { Pop-Location }
    Copy-Item -LiteralPath "$ssl\ms\applink.c" -Destination "$ssl\include\openssl\applink.c"

    # --- OpenVPN ------------------------------------------------------------------------------

    $source = Join-Path $build "openvpn-$openVpn"
    $patch = Join-Path $build "pipe-tun.patch"
    [IO.File]::WriteAllText($patch, [IO.File]::ReadAllText((Join-Path $PSScriptRoot "pipe-tun.patch")).Replace("`r`n", "`n"))
    Push-Location -LiteralPath $source
    try {
        $env:GIT_CEILING_DIRECTORIES = $build
        Invoke-Tool "Patching OpenVPN" "git" @("-c", "core.autocrlf=false", "apply", "--verbose", $patch)
        if (-not (Select-String -LiteralPath "src\openvpn\tun_afunix.c" -Pattern "SECURITY_ANONYMOUS" -Quiet)) { throw "The patch was not applied" }
    } finally { Pop-Location }

    $sslPath = $ssl.Replace("\", "/")
    $env:CL = "/I`"$build\include`""
    Invoke-Tool "OpenVPN configure" $cmake @("-S", $source, "-B", "$build\out", "-G", "Visual Studio 17 2022", "-A", "x64",
        "-DCMAKE_POLICY_DEFAULT_CMP0091=NEW", "-DCMAKE_MSVC_RUNTIME_LIBRARY=MultiThreaded",
        "-DPKG_CONFIG_EXECUTABLE=$($perl.Replace('\', '/'))/perl/bin/pkg-config.bat",
        "-DENABLE_LZO=OFF", "-DENABLE_LZ4=OFF", "-DENABLE_PKCS11=OFF", "-DBUILD_TESTING=OFF",
        "-DOPENSSL_USE_STATIC_LIBS=TRUE", "-DOPENSSL_INCLUDE_DIR=$sslPath/include",
        "-DLIB_EAY_RELEASE=$sslPath/libcrypto.lib", "-DSSL_EAY_RELEASE=$sslPath/libssl.lib",
        "-DCMAKE_EXE_LINKER_FLAGS=/PDBALTPATH:uac-openvpn.pdb")
    Invoke-Tool "OpenVPN build" $cmake @("--build", "$build\out", "--config", "Release", "--target", "openvpn",
        "--", "/p:SpectreMitigation=false", "/nologo", "/v:m")

    # --- Result -------------------------------------------------------------------------------

    $built = Join-Path $build "out\Release\openvpn.exe"
    $dlls = @(& dumpbin /nologo /dependents $built | ForEach-Object { $_.Trim() } | Where-Object { $_ -match "^[\w.-]+\.dll$" })
    if ($LASTEXITCODE -ne 0 -or -not $dlls) { throw "dumpbin could not read $built" }
    $extra = @($dlls | Where-Object { -not (Test-Path -LiteralPath (Join-Path $env:SystemRoot "System32\$_")) -or $_ -match "^(vcruntime|msvcp|ucrtbase|api-ms-win-crt)" })
    if ($extra) { throw "$built needs $($extra -join ', ')" }
    if (Test-Path -LiteralPath $stamp) { Remove-Item -LiteralPath $stamp -Force }
    Copy-Item -LiteralPath $built -Destination $dest -Force
    $exeSha = (Get-FileHash -LiteralPath $dest -Algorithm SHA256).Hash.ToLower()
    [IO.File]::WriteAllText($stamp, "build.ps1=$recipeSha`npipe-tun.patch=$patchSha`nuac-openvpn.exe=$exeSha`n")
}
finally {
    foreach ($name in @([Environment]::GetEnvironmentVariables("Process").Keys)) {
        if (-not $savedEnvironment.Contains($name)) { [Environment]::SetEnvironmentVariable($name, $null) }
    }
    foreach ($name in $savedEnvironment.Keys) { [Environment]::SetEnvironmentVariable($name, $savedEnvironment[$name]) }
}
"uac-openvpn.exe sha256 $exeSha"
