param([string]$JdkHome = $env:JAVA_HOME)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$driver = & "$PSScriptRoot/sqlite.ps1"
$build = Join-Path $root ("out/desktop-" + [guid]::NewGuid().ToString('N').Substring(0,8))
$inputDir = Join-Path $build 'input'
$classes = Join-Path $build 'classes'
$entry = 'cn.edu.whut.sept.zuul.Main'
New-Item -ItemType Directory -Force -Path $inputDir | Out-Null
$sources = Get-ChildItem "$root/src" -Recurse -Filter '*.java'
& "$JdkHome/bin/javac.exe" -encoding UTF-8 -Xlint:all -Werror -d $classes $sources.FullName
if ($LASTEXITCODE) { throw 'Compilation failed.' }
Copy-Item "$root/docs/save-schema.sql" $classes
Copy-Item $driver $inputDir
Set-Content "$build/manifest.txt" -Value 'Class-Path: sqlite-jdbc.jar' -Encoding ascii
& "$JdkHome/bin/jar.exe" --create --file "$inputDir/campus.jar" --main-class $entry --manifest "$build/manifest.txt" -C $classes .
if ($LASTEXITCODE) { throw 'Jar creation failed.' }
Set-Content "$build/console.properties" -Value @('arguments=--cli','win-console=true') -Encoding ascii
& "$JdkHome/bin/jpackage.exe" "-J-Duser.language=en" --type app-image --dest "$build/windows" --name Campus --app-version 0.6.0 `
    --input $inputDir --main-jar campus.jar --main-class $entry --arguments '--gui' `
    --add-modules 'java.desktop,java.sql,java.logging,jdk.unsupported,jdk.charsets' `
    --add-launcher "Console=$build/console.properties"
if ($LASTEXITCODE) { throw 'Windows packaging failed.' }
Join-Path $build 'windows/Campus'
