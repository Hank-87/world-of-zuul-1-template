param([string]$JdkHome = $env:JAVA_HOME)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$javadoc = if ($JdkHome) { Join-Path $JdkHome 'bin/javadoc.exe' } else { 'javadoc' }
$docs = Join-Path $root ("out/api-" + [guid]::NewGuid())
& $javadoc -quiet -private -Werror -Xdoclint:all -encoding UTF-8 -d $docs -sourcepath "$root/src" cn.edu.whut.sept.zuul
if ($LASTEXITCODE) { throw 'Javadoc failed.' }
Write-Output 'PASS Javadoc including private members'
& "$PSScriptRoot/test.ps1" -JdkHome $JdkHome
& "$PSScriptRoot/story.ps1" -JdkHome $JdkHome
