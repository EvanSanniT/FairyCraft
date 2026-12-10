#Requires -Version 5.1
<#
.SYNOPSIS
Builds a CurseForge client export for the FairyCraft Apex 0.8.7 server.
.EXAMPLE
.\server\build-apex-client-pack.ps1 -SourceZip .\FairyCraft-0.8.7-NeoForge-CurseForge.zip
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory)]
    [string] $SourceZip,

    [string] $OutputDirectory
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem

$sourcePath = (Get-Item -LiteralPath $SourceZip).FullName
if (-not $OutputDirectory) {
    $OutputDirectory = [IO.Path]::GetDirectoryName($sourcePath)
}
$outputDirectoryPath = (Get-Item -LiteralPath $OutputDirectory).FullName

$packVersion = '0.8.7'
$outputPath = Join-Path $outputDirectoryPath "FairyCraft-$packVersion-Apex-CurseForge.zip"
if (Test-Path -LiteralPath $outputPath) {
    throw "Output already exists: $outputPath"
}

# Work on a copy and publish it only after the ZIP is closed successfully.
$tempPath = Join-Path $outputDirectoryPath ([IO.Path]::GetRandomFileName())
[IO.File]::Copy($sourcePath, $tempPath)
try {
    $archive = [IO.Compression.ZipFile]::Open($tempPath, [IO.Compression.ZipArchiveMode]::Update)
    try {
        $manifestEntries = @($archive.Entries | Where-Object FullName -CEQ 'manifest.json')
        if ($manifestEntries.Count -ne 1) {
            throw 'The source ZIP must contain one root manifest.json.'
        }
        $entry = $manifestEntries[0]
        $reader = [IO.StreamReader]::new($entry.Open())
        try {
            $manifest = $reader.ReadToEnd() | ConvertFrom-Json
        } finally {
            $reader.Dispose()
        }

        $loaders = @($manifest.minecraft.modLoaders)
        if ($manifest.manifestType -cne 'minecraftModpack' -or
            $manifest.manifestVersion -ne 1 -or
            $manifest.name -cne 'FairyCraft (NeoForge)' -or
            $manifest.version -cne $packVersion -or
            $manifest.minecraft.version -cne '1.21.1' -or
            $loaders.Count -ne 1 -or
            $loaders[0].id -cne 'neoforge-21.1.268' -or
            $loaders[0].primary -ne $true -or
            $manifest.overrides -cne 'overrides' -or
            $manifest.files -isnot [array]) {
            throw "Use the official FairyCraft $packVersion NeoForge CurseForge ZIP."
        }
        if (-not $archive.GetEntry("overrides/mods/arcaneguilds-neoforge-$packVersion.jar") -or
            -not $archive.GetEntry('overrides/mods/architectury-neoforge-13.0.8.jar')) {
            throw 'The source ZIP is missing the expected FairyCraft or Architectury mod.'
        }

        $ftbLibrary = @{ projectID = 404465; fileID = 7420412; required = $true }
        $listedLibrary = @($manifest.files | Where-Object projectID -EQ $ftbLibrary.projectID)
        if ($listedLibrary.Count -gt 0 -or ($archive.Entries.FullName -like 'overrides/mods/ftb-library*.jar')) {
            throw 'FTB Library is already present. Start with the official export.'
        }

        $manifest.name = 'FairyCraft (Apex NeoForge)'
        $manifest.files += $ftbLibrary
        $json = $manifest | ConvertTo-Json -Depth 32

        $entry.Delete()
        $writer = [IO.StreamWriter]::new($archive.CreateEntry('manifest.json').Open())
        try {
            $writer.WriteLine($json)
        } finally {
            $writer.Dispose()
        }
    } finally {
        $archive.Dispose()
    }

    [IO.File]::Move($tempPath, $outputPath)
    Write-Output $outputPath
} finally {
    if ([IO.File]::Exists($tempPath)) {
        [IO.File]::Delete($tempPath)
    }
}
