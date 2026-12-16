[CmdletBinding()]
param(
    [ValidateSet('Private','Public','FriendsOnly','Unlisted')]
    [string]$Visibility = 'Private',
    [string]$PublishedFileId
)
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$content = Join-Path $root 'dist/Smart Fill'
$preview = Join-Path $root 'dist/preview.png'
$config = Join-Path $root 'dist/smart-fill.vdf'
if (-not (Test-Path -LiteralPath (Join-Path $content 'V71/script/SmartFill.jar'))) {
    throw 'Build Smart Fill with build.ps1 first.'
}
if (-not (Test-Path -LiteralPath $preview)) { & (Join-Path $PSScriptRoot 'make-preview.ps1') -Out $preview }
if ((Get-Item -LiteralPath $preview).Length -ge 1MB) { throw 'Preview image must be smaller than 1 MB.' }
# SteamCMD writes the item ID back into the VDF. Retain it when rebuilding
# the configuration, otherwise an update would create a duplicate item.
if (-not $PublishedFileId -and (Test-Path -LiteralPath $config)) {
    $old = Get-Content -LiteralPath $config -Raw
    if ($old -match '"publishedfileid"\s+"(\d+)"') { $PublishedFileId = $Matches[1] }
}
if (-not $PublishedFileId) { $PublishedFileId = '0' }
if ($PublishedFileId -notmatch '^\d+$') { throw 'Invalid Workshop item ID.' }
$num = @{Public=0;FriendsOnly=1;Private=2;Unlisted=3}[$Visibility]
function VdfString([string]$s) {
    $s.Replace('\','\\').Replace('"','\"')
}
# Keep the initial description concise; paste the full BBCode description
# into the Workshop editor once the upload and source link have been verified.
$desc = 'Terrain-aware flood fill for farms, outdoor pastures, woodcutters, mines, fisheries and indoor farms and pastures. Smart Fill automatically fills connected, suitable tiles within the brush radius. For Songs of Syx v0.71.95. Code mod, MIT license. This mod was developed with substantial assistance from Codex. This is a courtesy warning for anyone who wishes to avoid accidental exposure to LLM-assisted code. Source: https://github.com/enjusilence/songs-of-syx-smart-fill'
$vdf = @"
"workshopitem"
{
    "appid" "1162750"
    "publishedfileid" "$PublishedFileId"
    "contentfolder" "$(VdfString $content)"
    "previewfile" "$(VdfString $preview)"
    "visibility" "$num"
    "title" "Smart Fill"
    "description" "$(VdfString $desc)"
    "changenote" "0.3.0 - First public release"
}
"@
[System.IO.File]::WriteAllText($config,$vdf,[System.Text.UTF8Encoding]::new($false))
Write-Host "Config ready ($Visibility): $config"
Write-Host 'Open SteamCMD and sign in directly; never put your password in a script.'
Write-Host ('workshop_build_item "' + $config + '"')
