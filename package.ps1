# Builds the ready-to-use server bundle: dist\ModLoader-Server-v1.2.0-pre1-vgame-0.0.8-Debug.zip
# Contents: dist\<core jar>, start.bat/.ps1/.sh, server.properties.yml, mods\ plugins\ server\ folders, README, LICENSE.
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $root
$jar = 'dist\ModLoader-v1.2.0-pre1-vgame-0.0.8-Debug-server.jar'
if (!(Test-Path $jar)) { & cmd /c build.bat; if ($LASTEXITCODE -ne 0) { throw 'Build failed' } }
$stage = Join-Path $env:TEMP 'ModLoader-Server-bundle'
if (Test-Path $stage) { Remove-Item -Recurse -Force $stage }
$bundle = Join-Path $stage 'ModLoader-Server'
New-Item -ItemType Directory -Force (Join-Path $bundle 'dist') | Out-Null
Copy-Item $jar (Join-Path $bundle 'dist')
foreach ($f in 'start.bat','start.ps1','start.sh','server.properties.yml','README.md','LICENSE') { Copy-Item $f $bundle }
foreach ($d in 'mods','plugins','server','logs','agent') { New-Item -ItemType Directory -Force (Join-Path $bundle $d) | Out-Null }
Copy-Item 'agent\README.txt' (Join-Path $bundle 'agent')
# Bundle the ModLoader agent (client jar) when it is built next to this repo: enables native blocks from mods.
$agentJar = Get-ChildItem '..\ModLoader-Client\dist' -Filter 'ModLoader-v*-client.jar' -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if ($agentJar) { Copy-Item $agentJar.FullName (Join-Path $bundle 'agent') }
Set-Content (Join-Path $bundle 'server\PUT-openvoxel.jar-HERE.txt') "Copy openvoxel-0.0.8-Debug.jar (launcher folder Game/versions/0.0.8-Debug/) here as openvoxel.jar, or set server.game-jar in server.properties.yml. / Copia openvoxel-0.0.8-Debug.jar aqui como openvoxel.jar o indica server.game-jar."
$zip = Join-Path $root 'dist\ModLoader-Server-v1.2.0-pre1-vgame-0.0.8-Debug.zip'
if (Test-Path $zip) { Remove-Item $zip }
# Windows PowerShell 5 Compress-Archive writes '\' in entry names: Linux unzip then makes files called
# "ModLoader-X\logs\" instead of folders. The bundled tar (bsdtar) writes standard zips with '/'.
& tar.exe -a -c -f $zip -C $stage (Split-Path -Leaf $bundle)
if ($LASTEXITCODE -ne 0) { throw 'zip failed' }
Remove-Item -Recurse -Force $stage
Write-Host "Built $zip"
