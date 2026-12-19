[CmdletBinding()]
param(
    [Parameter(Mandatory)]
    [ValidatePattern('^[1-9][0-9]*$')]
    [string]$PublishedFileId,
    [Parameter(Mandatory)]
    [ValidateNotNullOrEmpty()]
    [string]$ChangeNote
)
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$content = Join-Path $root 'dist/Smart Fill'
$archive = Join-Path $content 'V71/script/SmartFill.jar'
$metadata = Get-Content -LiteralPath (Join-Path $content '_Info.txt') -Raw
if ($metadata -notmatch 'NAME:\s*"Smart Fill"' -or $metadata -notmatch 'VERSION:\s*"\d+\.\d+\.\d+"') {
    throw 'Build the stable release with build.ps1 (without -Dev).'
}
Add-Type -AssemblyName System.IO.Compression.FileSystem
$jar = [IO.Compression.ZipFile]::OpenRead($archive)
try {
    if ($jar.GetEntry('smartfill/dev-build')) { throw 'Refusing to upload a DEV JAR.' }
} finally { $jar.Dispose() }
function VdfString([string]$s) { $s.Replace('\','\\').Replace('"','\"').Replace("`r",'').Replace("`n",'\n') }
$config = Join-Path $root 'dist/smart-fill-update.vdf'
$vdf = @"
"workshopitem"
{
    "appid" "1162750"
    "publishedfileid" "$PublishedFileId"
    "contentfolder" "$(VdfString $content)"
    "changenote" "$(VdfString $ChangeNote)"
}
"@
[System.IO.File]::WriteAllText($config,$vdf,[System.Text.UTF8Encoding]::new($false))
Write-Host "Update configuration: $config"
Write-Host ('workshop_build_item "' + $config + '"')
