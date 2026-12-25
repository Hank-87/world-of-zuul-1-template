param(
    [string]$JdkHome = $env:JAVA_HOME,
    [string]$Classes = (Join-Path $PSScriptRoot '../out/smoke')
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$javac = if ($JdkHome) { Join-Path $JdkHome 'bin/javac.exe' } else { 'javac' }
$java = if ($JdkHome) { Join-Path $JdkHome 'bin/java.exe' } else { 'java' }
$sources = Get-ChildItem (Join-Path $root 'src') -Recurse -Filter '*.java'
& $javac -encoding UTF-8 -Xlint:all -Werror -d $Classes $sources.FullName
if ($LASTEXITCODE -ne 0) { throw 'Compilation failed.' }

# Each command must produce its own response before the next prompt.
$cases = @(
    @{ Command = 'help'; Expected = 'go\s+quit\s+help' }
    @{ Command = 'go east'; Expected = 'in a lecture theater' }
    @{ Command = 'go west'; Expected = 'outside the main entrance' }
    @{ Command = 'go north'; Expected = 'There is no door!' }
    @{ Command = 'go'; Expected = 'Go where\?' }
    @{ Command = 'xyz'; Expected = "I don't know what you mean" }
    @{ Command = 'quit now'; Expected = 'Quit what\?' }
    @{ Command = 'quit'; Expected = 'Good bye\.' }
)
$driver = & "$PSScriptRoot/sqlite.ps1"
Copy-Item "$root/docs/save-schema.sql" $classes
$lines = $cases.Command | & $java -cp "$classes$([IO.Path]::PathSeparator)$driver" cn.edu.whut.sept.zuul.Main
if ($LASTEXITCODE -ne 0) { throw 'Game exited abnormally.' }
$parts = ($lines -join "`n") -split '(?m)^> '
if ($parts.Count -ne ($cases.Count + 1)) { throw 'Unexpected prompt count.' }
for ($i = 0; $i -lt $cases.Count; $i++) {
    $case = $cases[$i]
    if ($parts[$i + 1] -notmatch $case.Expected) {
        throw "Unexpected response to '$($case.Command)': $($parts[$i + 1])"
    }
    Write-Output "PASS $($case.Command)"
}
