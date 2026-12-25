param(
    [string]$JdkHome = $env:JAVA_HOME,
    [string]$JUnitJar = (Join-Path $PSScriptRoot '../out/junit-platform-console-standalone-1.11.4.jar')
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$javac = if ($JdkHome) { Join-Path $JdkHome 'bin/javac.exe' } else { 'javac' }
$java = if ($JdkHome) { Join-Path $JdkHome 'bin/java.exe' } else { 'java' }
$expected = 'B016EF6B1C3454D6D7C2C88CE081DABF289699686AF6622D6E4E2E1B54B4A2FC'
if (!(Test-Path -LiteralPath $JUnitJar)) {
    New-Item -ItemType Directory -Force -Path (Split-Path -Parent $JUnitJar) | Out-Null
    $url = 'https://repo.maven.apache.org/maven2/org/junit/platform/junit-platform-console-standalone/1.11.4/junit-platform-console-standalone-1.11.4.jar'
    Invoke-WebRequest -Uri $url -OutFile $JUnitJar
}
if ((Get-FileHash -LiteralPath $JUnitJar -Algorithm SHA256).Hash -ne $expected) {
    throw 'JUnit 1.11.4 SHA-256 mismatch.'
}

# A fresh directory prevents deleted tests from being discovered again.
$classes = Join-Path $root ("out/tests-" + [guid]::NewGuid())
$sources = Get-ChildItem -Path "$root/src" -Recurse -Filter '*.java'
$tests = Get-ChildItem -Path "$root/test" -Recurse -Filter '*.java'
& $javac -encoding UTF-8 -Xlint:all -Werror -d $classes $sources.FullName
if ($LASTEXITCODE -ne 0) { throw 'Production compilation failed.' }
& $javac -encoding UTF-8 -Xlint:all -Werror -cp "$classes$([IO.Path]::PathSeparator)$JUnitJar" -d $classes $tests.FullName
if ($LASTEXITCODE -ne 0) { throw 'Test compilation failed.' }
$driver = & "$PSScriptRoot/sqlite.ps1"
Copy-Item "$root/docs/save-schema.sql" $classes
& $java -jar $JUnitJar execute --class-path $classes --class-path $driver --scan-class-path --fail-if-no-tests --details=summary --disable-ansi-colors
if ($LASTEXITCODE -ne 0) { throw 'JUnit failed.' }
