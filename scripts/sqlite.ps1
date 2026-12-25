# Download once into the ignored build directory.
$jar = Join-Path $PSScriptRoot '../out/lib/sqlite-jdbc.jar'
if (!(Test-Path -LiteralPath $jar)) {
    New-Item -ItemType Directory -Force -Path (Split-Path $jar) | Out-Null
    Invoke-WebRequest 'https://repo.maven.apache.org/maven2/org/xerial/sqlite-jdbc/3.49.1.0/sqlite-jdbc-3.49.1.0.jar' -OutFile $jar
}
if ((Get-FileHash $jar -Algorithm SHA256).Hash -ne '5C8609D2CA341DEB8C6F71778974B5BA4995C7D32D7C7C89D9392A3E72C39291') {
    throw 'Unexpected sqlite-jdbc file.'
}
(Resolve-Path $jar).Path
