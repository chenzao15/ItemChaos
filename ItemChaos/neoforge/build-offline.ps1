# Offline NeoForge build for Item Chaos.
#
# The machine this mod was prepared on has no working maven.neoforged.net, so the
# NeoForge language loader jars are unavailable. This script compiles the very same
# sources against a NeoForge "merged" artifact (Molang mappings, as produced by
# ModDevGradle) plus compile-only stubs for the few FML/bus types used by the mod.
# The stubs are NOT copied into the jar; a real NeoForge installation provides them.
#
# For a normal online build use ../neoforge/build.gradle (ModDevGradle) instead.

[CmdletBinding()]
param(
    [string]$MergedJar = 'J:\GC\build\moddev\artifacts\neoforge-21.1.232-merged.jar',
    [string]$JdkHome = 'C:\Program Files\Java\jdk-21.0.12.1'
)

$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
$modVersion = 'beta0.9.14'
$mcVersion = '1.21.1'
$gradleLibs = Join-Path $env:USERPROFILE '.gradle\caches\modules-2\files-2.1'

function Find-Jar {
    param([string]$GroupPath, [string]$Filter)
    $base = Join-Path $gradleLibs $GroupPath
    if (-not (Test-Path $base)) { throw "Gradle cache entry missing: $base" }
    $jar = Get-ChildItem $base -Recurse -File -Filter $Filter |
        Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $jar) { throw "No $Filter below $base" }
    return $jar.FullName
}

if (-not (Test-Path $MergedJar)) { throw "Merged NeoForge jar not found: $MergedJar" }
$javac = Join-Path $JdkHome 'bin\javac.exe'
$jarTool = Join-Path $JdkHome 'bin\jar.exe'
if (-not (Test-Path $javac)) { throw "javac not found: $javac" }

$gson = Find-Jar 'com.google.code.gson\gson' 'gson-*.jar'
$brigadier = Find-Jar 'com.mojang\brigadier' 'brigadier-*.jar'
$slf4j = Find-Jar 'org.slf4j\slf4j-api' 'slf4j-api-*.jar'
$mixin = Find-Jar 'net.fabricmc\sponge-mixin' '*.jar'
$dfu = Find-Jar 'com.mojang\datafixerupper' 'datafixerupper-*.jar'
$joml = Find-Jar 'org.joml\joml' 'joml-*.jar'

$classpath = @($MergedJar, $gson, $brigadier, $slf4j, $mixin, $dfu, $joml) -join ';'

$sourceDirs = @(
    (Join-Path $root 'common\src\main\java'),
    (Join-Path $PSScriptRoot 'src\main\java'),
    (Join-Path $PSScriptRoot 'stubs\src')
)
$sources = foreach ($dir in $sourceDirs) {
    Get-ChildItem $dir -Recurse -File -Filter '*.java' | ForEach-Object { $_.FullName }
}

$classes = Join-Path $root 'neoforge\build\classes'
Remove-Item $classes -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $classes | Out-Null

# -proc:none: the Mixin annotation processor is on the classpath only so that the
# @Mixin/@Inject annotations resolve. Its processor cannot run without ASM and the
# NeoForge jar needs no refmap because it runs on official (Mojang) names anyway.
& $javac -encoding UTF-8 --release 21 -proc:none -cp $classpath -d $classes @sources
if ($LASTEXITCODE -ne 0) { throw "javac failed with exit code $LASTEXITCODE" }

# The compile-only stubs must never ship: a real NeoForge install provides the
# genuine FML/bus classes, and a bundled copy could shadow them on the classpath.
Remove-Item (Join-Path $classes 'net\neoforged') -Recurse -Force -ErrorAction SilentlyContinue

$resourceDirs = @(
    (Join-Path $root 'common\src\main\resources'),
    (Join-Path $PSScriptRoot 'src\main\resources')
)
foreach ($dir in $resourceDirs) {
    Get-ChildItem $dir -Force | Copy-Item -Destination $classes -Recurse -Force
}

$dist = Join-Path $root 'dist'
New-Item -ItemType Directory -Force $dist | Out-Null
$out = Join-Path $dist "itemchaos-neoforge-$mcVersion-$modVersion.jar"
Remove-Item $out -Force -ErrorAction SilentlyContinue
& $jarTool --create --file $out -C $classes .
if ($LASTEXITCODE -ne 0) { throw "jar failed with exit code $LASTEXITCODE" }

Write-Host "Built $out"
& $jarTool tf $out | Select-Object -First 25
