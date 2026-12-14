@echo off
rem Generates the Javadoc of the whole server (plugin API first, then internals) into dist\javadoc.
setlocal
cd /d "%~dp0"
set "GAME=0.0.8-Debug"
set "JAR=%OPENVOXEL_GAME_JAR%"
if "%JAR%"=="" set "JAR=%OPENVOXEL_SERVER_JAR%"
if "%JAR%"=="" if exist "server\openvoxel.jar" set "JAR=server\openvoxel.jar"
if "%JAR%"=="" if exist "..\..\..\Game\versions\%GAME%\openvoxel-%GAME%.jar" set "JAR=..\..\..\Game\versions\%GAME%\openvoxel-%GAME%.jar"
if "%JAR%"=="" ( echo Game JAR not found; set OPENVOXEL_GAME_JAR. & exit /b 1 )
if exist dist\javadoc rmdir /s /q dist\javadoc
javadoc --release 11 -quiet -Xdoclint:none -encoding UTF-8 -charset UTF-8 -windowtitle "OpenVoxel ModLoader server 1.2.0" -doctitle "OpenVoxel ModLoader server 1.2.0 (game 0.0.8-Debug)" -sourcepath src\main\java -classpath "%JAR%" -link https://docs.oracle.com/en/java/javase/11/docs/api/ -d dist\javadoc -overview src\main\javadoc\overview.html -subpackages com.happyuky7.openvoxelmoding.server -group "Plugin API" "com.happyuky7.openvoxelmoding.server.api:com.happyuky7.openvoxelmoding.server.permissions" -group "Internals" "com.happyuky7.openvoxelmoding.server.*"
if errorlevel 1 exit /b 1
echo Javadoc in dist\javadoc
