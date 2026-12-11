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
    Invoke-WebRequest -Uri $url -OutFile "$dest.part" -UseBasicParsing
    Move-Item -LiteralPath "$dest.part" -Destination $dest
}
