@echo off
rem Plain-javac build of the ModLoader server jar (core plugin + dedicated server boot). Equivalent to: gradlew.bat jar
setlocal
cd /d "%~dp0"
set "VERSION=1.2.0-pre1"
set "GAME=0.0.8-Debug"
set "JAR=%OPENVOXEL_GAME_JAR%"
if "%JAR%"=="" set "JAR=%OPENVOXEL_SERVER_JAR%"
if "%JAR%"=="" if exist "server\openvoxel.jar" set "JAR=server\openvoxel.jar"
if "%JAR%"=="" if exist "server\openvoxel-%GAME%.jar" set "JAR=server\openvoxel-%GAME%.jar"
if "%JAR%"=="" if exist "..\..\..\Game\versions\%GAME%\openvoxel-%GAME%.jar" set "JAR=..\..\..\Game\versions\%GAME%\openvoxel-%GAME%.jar"
if "%JAR%"=="" ( echo Game JAR not found. Set OPENVOXEL_GAME_JAR=^<openvoxel-%GAME%.jar^> or copy it to server\openvoxel.jar & exit /b 1 )
set "OUT=dist\ModLoader-v%VERSION%-vgame-%GAME%-server.jar"
if exist build\classes rmdir /s /q build\classes
mkdir build\classes
if not exist dist mkdir dist
dir /s /b src\main\java\*.java > build\sources.txt
javac --release 11 -encoding UTF-8 -Xlint:-options -classpath "%JAR%" -d build\classes @build\sources.txt
if errorlevel 1 exit /b 1
del build\sources.txt
xcopy /e /i /y /q src\main\resources build\classes >nul
jar --create --file "%OUT%" --main-class com.happyuky7.openvoxelmoding.server.boot.ServerBoot -C build\classes .
if errorlevel 1 exit /b 1
echo Built %OUT%
exit /b 0
