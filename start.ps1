# OpenVoxel ModLoader - dedicated server launcher (Windows PowerShell). Console input stays attached.
# Runs the game's GameServer headless (game 0.0.8-Debug has no server jar of its own) through the ModLoader boot.
$ErrorActionPreference = 'Stop'
$base = Split-Path -Parent $MyInvocation.MyCommand.Path
$version = '1.2.0-pre1'; $game = '0.0.8-Debug'
$settings = @{}
$section = ''
foreach ($raw in Get-Content -LiteralPath (Join-Path $base 'server.properties.yml')) {
    $line = $raw.Trim()
    if (!$line -or $line.StartsWith('#')) { continue }
    if ($line.EndsWith(':') -and $line.IndexOf(':') -eq $line.Length - 1) { $section = $line.TrimEnd(':'); continue }
    $at = $line.IndexOf(':'); if ($at -lt 1) { continue }
    $key = $line.Substring(0,$at).Trim(); $value = $line.Substring($at+1).Trim().Trim("'",'"')
    $settings["$section.$key"] = $value
}
foreach ($d in 'mods','plugins','logs','crash-reports','dist') { New-Item -ItemType Directory -Force -Path (Join-Path $base $d) | Out-Null }
function Resolve-Rel($p) { if ([System.IO.Path]::IsPathRooted($p)) { $p } else { Join-Path $base $p } }

# Game jar (openvoxel-0.0.8-Debug.jar)
$jar = $settings['server.game-jar']; if (-not $jar) { $jar = $settings['server.jar'] }
if ($jar) { $jar = Resolve-Rel $jar }
if (-not $jar -and $env:OPENVOXEL_GAME_JAR) { $jar = $env:OPENVOXEL_GAME_JAR }
foreach ($c in @('server\openvoxel.jar', "server\openvoxel-$game.jar", "..\..\..\Game\versions\$game\openvoxel-$game.jar")) {
    if (-not $jar -and (Test-Path (Join-Path $base $c))) { $jar = (Resolve-Path (Join-Path $base $c)).Path }
}
if (-not $jar -or -not (Test-Path $jar)) {
    Write-Host "EN: Game jar not found. Set server.game-jar in server.properties.yml to openvoxel-$game.jar (launcher folder Game\versions\$game\) or copy it to server\openvoxel.jar."
    Write-Host "ES: No se encontro el jar del juego. Pon en server.game-jar de server.properties.yml la ruta de openvoxel-$game.jar (carpeta del launcher Game\versions\$game\) o copialo a server\openvoxel.jar."
    exit 1
}
# ModLoader server jar (core plugin + boot). It runs from the classpath, not from plugins\.
$core = Join-Path $base "dist\ModLoader-v$version-vgame-$game-server.jar"
if (!(Test-Path $core)) { $env:OPENVOXEL_GAME_JAR = $jar; & cmd /c (Join-Path $base 'build.bat'); if ($LASTEXITCODE -ne 0) { throw 'Build failed' } }
Get-ChildItem (Join-Path $base 'plugins') -Filter 'ModLoader-v*-server.jar' | Remove-Item -Force
# mods\ holds server plugins (plugin.yml -> copied to plugins\) and ModLoader mods (openvoxel.mod.properties ->
# read by the ModLoader agent for native blocks). A jar can be both.
Add-Type -AssemblyName System.IO.Compression.FileSystem
function Test-JarEntry($jarPath, $entry) { try { $z = [System.IO.Compression.ZipFile]::OpenRead($jarPath); try { return [bool]($z.Entries | Where-Object { $_.FullName -eq $entry }) } finally { $z.Dispose() } } catch { return $false } }
if ($settings['runtime.auto-deploy-mods'] -eq 'true') {
    Get-ChildItem (Join-Path $base 'mods') -Filter '*.jar' | Where-Object { Test-JarEntry $_.FullName 'plugin.yml' } | Copy-Item -Destination (Join-Path $base 'plugins') -Force
}
# Java: 'auto' = the game's Java 11 next to the launcher, else java from PATH
$java = $settings['jvm.java']
if (!$java -or $java -eq 'auto') {
    $bundled = Join-Path $base '..\..\..\Game\runtime\jre-11\bin\java.exe'
    $java = if (Test-Path $bundled) { (Resolve-Path $bundled).Path } else { 'java' }
}
$jvmArgs = @("-Xms$($settings['jvm.min-memory'])","-Xmx$($settings['jvm.max-memory'])")
if ($settings['jvm.use-g1gc'] -eq 'true') { $jvmArgs += '-XX:+UseG1GC' }
# ModLoader agent (native blocks from mods, server list MOTD/max players): agent\ModLoader-*-client.jar or OPENVOXEL_MODLOADER_AGENT
$agent = $env:OPENVOXEL_MODLOADER_AGENT
if (-not $agent) { $found = Get-ChildItem (Join-Path $base 'agent') -Filter 'ModLoader-v*-client.jar' -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1; if ($found) { $agent = $found.FullName } }
if ($agent -and (Test-Path $agent)) { $jvmArgs += "-javaagent:$agent=server"; Write-Host "ModLoader agent: $agent (native blocks enabled)" }
else { Write-Host 'ModLoader agent not found in agent\ - native mod blocks are disabled (plugins still work).' }
$jvmArgs += @('-cp', "$jar;$core", 'com.happyuky7.openvoxelmoding.server.boot.ServerBoot')
$log = Join-Path $base 'logs\latest.log'
"[$(Get-Date -Format s)] Starting $jar + $core with $java" | Set-Content -Encoding UTF8 $log
Write-Host "OpenVoxel ModLoader $version server (game $game) - output is shown here and saved to logs\latest.log"
Write-Host "Console: help, say <msg>, players, kick <name>, save, stop   |   Consola: help, say <msg>, players, kick <nombre>, save, stop"
Push-Location $base
try {
    & $java @jvmArgs @args 2>&1 | ForEach-Object { $text = $_.ToString(); Write-Host $text; Add-Content -Encoding UTF8 -Path $log -Value $text }
    $code = $LASTEXITCODE
}
catch { $_ | Out-String | Add-Content -Encoding UTF8 $log; $code = 1 }
finally { Pop-Location }
if ($code -ne 0 -and $settings['runtime.crash-reports'] -eq 'true') { "Exit code: $code`nSee: $log" | Set-Content (Join-Path $base 'crash-reports\latest-crash.txt') }
exit $code
