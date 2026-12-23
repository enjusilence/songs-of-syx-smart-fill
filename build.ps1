[CmdletBinding()]
param(
    [string]$GameJar = 'D:\Games\Steam\steamapps\common\Songs of Syx\SongsOfSyx.jar',
    [string]$Jdk = $env:JAVA_HOME,
    [switch]$Dev
)
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    if (-not $Jdk) {
        $Jdk = (Get-ChildItem .tools -Directory -ErrorAction SilentlyContinue |
            Where-Object { Test-Path (Join-Path $_.FullName 'bin/javac.exe') } |
            Select-Object -First 1).FullName
    }
    if (-not $Jdk -or -not (Test-Path (Join-Path $Jdk 'bin/javac.exe'))) {
        throw 'JDK 21 required. Put it in .tools or set JAVA_HOME / -Jdk.'
    }
    $GameJar = (Resolve-Path -LiteralPath $GameJar).Path
    $javac = Join-Path $Jdk 'bin/javac.exe'
    $java = Join-Path $Jdk 'bin/java.exe'
    $jar = Join-Path $Jdk 'bin/jar.exe'
    function Run-Checked($exe, $arguments) {
        & $exe @arguments
        if ($LASTEXITCODE -ne 0) { throw "$exe failed ($LASTEXITCODE)" }
    }
    # Fresh output directories prevent stale classes from entering the package.
    $run = Join-Path $PSScriptRoot ("build/run-" + [Guid]::NewGuid().ToString('N'))
    $classes = Join-Path $run 'classes'
    $template = Join-Path $run 'template'
    $tests = Join-Path $run 'tests'
    New-Item -ItemType Directory -Force $classes,$template,$tests | Out-Null
    $mainSources = @(Get-ChildItem src/main/java -Recurse -Filter *.java | ForEach-Object FullName)
    $templateSources = @(Get-ChildItem src/brush-template -Recurse -Filter *.java | ForEach-Object FullName)
    $testSources = @(Get-ChildItem src/test/java -Recurse -Filter *.java | ForEach-Object FullName)
    Run-Checked $javac (@('--release','21','-encoding','UTF-8','-cp',$GameJar,'-d',$classes) + $mainSources)
    Run-Checked $javac (@('--release','21','-encoding','UTF-8','-cp',"$classes;$GameJar",'-d',$template) + $templateSources)
    # The game scans all .class entries. The hidden-class template is a resource,
    # and the compile-only shim must never be shipped.
    Copy-Item (Join-Path $template 'view/tool/SmartFillType.class') (Join-Path $classes 'smartfill/SmartFillType.bin')
    Copy-Item (Join-Path $template 'settlement/room/main/placement/FilteredRoomArea.class') (Join-Path $classes 'smartfill/FilteredRoomArea.bin')
    Run-Checked $javac (@('--release','21','-encoding','UTF-8','-cp',"$classes;$GameJar",'-d',$tests) + $testSources)
    Run-Checked $java @('-ea','-cp',"$tests;$classes;$GameJar",'smartfill.core.CoreTest')
    Run-Checked $java @('-ea','-cp',"$tests;$classes;$GameJar",'smartfill.game.BrushRegistrationTest')
    Run-Checked $java @('-ea','-cp',"$tests;$classes;$GameJar",'smartfill.game.BuildFlavorTest','SmartFill.json')
    if ($Dev) {
        Set-Content -LiteralPath (Join-Path $classes 'smartfill/dev-build') -Value DEV -Encoding ascii
    }
    $out = Join-Path $PSScriptRoot $(if ($Dev) { 'dist/Smart Fill DEV' } else { 'dist/Smart Fill' })
    $scripts = Join-Path $out 'V71/script'
    New-Item -ItemType Directory -Force $scripts | Out-Null
    $archive = Join-Path $scripts 'SmartFill.jar'
    Run-Checked $jar @('--create','--file',$archive,'-C',$classes,'.')
    $settingsFile = if ($Dev) { 'SmartFillDev.json' } else { 'SmartFill.json' }
    Run-Checked $java @('-ea','-cp',"$tests;$archive;$GameJar",'smartfill.game.BuildFlavorTest',$settingsFile)
    Copy-Item $(if ($Dev) { 'mod/_Info.dev.txt' } else { 'mod/_Info.txt' }) (Join-Path $out '_Info.txt') -Force
    Copy-Item 'LICENSE' (Join-Path $out 'LICENSE.txt') -Force
    Write-Host "$(if ($Dev) { 'DEV' } else { 'Release' }) package: $out"
} finally { Pop-Location }
