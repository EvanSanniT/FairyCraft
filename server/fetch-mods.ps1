# Downloads any mod in mods\required-mods.txt that mods\ does not have yet (mods FairyCraft
# needs on the server but may not bundle). start-neoforge.bat runs this.
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$list = 'mods\required-mods.txt'
if (-not (Test-Path -LiteralPath $list)) { exit 0 }
foreach ($line in Get-Content -LiteralPath $list) {
    if (-not $line.Trim() -or $line.StartsWith('#')) { continue }
    $file, $url = $line -split "`t", 2
    $dest = Join-Path 'mods' $file
    if (Test-Path -LiteralPath $dest) { continue }
    Write-Output "Downloading $file"
    # -OutFile reads [ and ] in a name as a wildcard, so download to a plain name and rename it after.
    $part = 'mods\download.part'
    Invoke-WebRequest -Uri $url -OutFile $part -UseBasicParsing
    [IO.File]::Move((Join-Path $PSScriptRoot $part), (Join-Path $PSScriptRoot $dest))
}
