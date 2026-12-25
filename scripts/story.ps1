param([string]$JdkHome = $env:JAVA_HOME)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$java = if ($JdkHome) { Join-Path $JdkHome 'bin/java.exe' } else { 'java' }
$classes = Join-Path $root ("out/story-" + [guid]::NewGuid())
& "$PSScriptRoot/smoke.ps1" -JdkHome $JdkHome -Classes $classes
$driver = & "$PSScriptRoot/sqlite.ps1"

# Replay the published walkthrough so the instructions cannot silently go stale.
$spec = Get-Content -LiteralPath "$root/docs/campus.md" -Raw -Encoding utf8
$block = [regex]::Match($spec, '(?ms)^<!-- main-route -->\s*```text\r?\n(.+?)\r?\n```')
if (!$block.Success) { throw 'Missing main-route block in docs/campus.md.' }
$route = $block.Groups[1].Value -split '\r?\n'
$commands = $route + @('talk professor', 'task', 'go north', 'quit')
$lines = $commands | & $java -cp "$classes$([IO.Path]::PathSeparator)$driver" cn.edu.whut.sept.zuul.Main
if ($LASTEXITCODE -ne 0) { throw 'Game exited abnormally.' }
$parts = ($lines -join "`n") -split '(?m)^> '
if ($parts.Count -ne ($commands.Count + 1)) { throw 'Unexpected prompt count.' }
if ($parts[$route.Count] -notmatch 'Case closed:' -or
    $parts[$route.Count] -notmatch 'Badges: Good Neighbor, Repair Expert' -or
    ($parts -match 'Case closed:').Count -ne 1 -or
    $parts[-3] -notmatch 'Complete:' -or
    $parts[-2] -notmatch 'main entrance' -or
    $parts[-1] -notmatch 'Good bye') {
    throw "Story regression:`n$($lines -join [Environment]::NewLine)"
}
Write-Output "PASS $($route.Count) story commands, one ending, continued exploration and quit"
