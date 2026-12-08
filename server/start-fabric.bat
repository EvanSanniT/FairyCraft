@echo off
rem Starts a FairyCraft Fabric server. Install Fabric Loader 0.16.14 for Minecraft 1.21.1 here first (see README.md).
cd /d "%~dp0"
if "%MIN_RAM%"=="" set MIN_RAM=4G
if "%MAX_RAM%"=="" set MAX_RAM=6G
set JAR=fabric-server-launch.jar
if not exist "%JAR%" for %%f in (fabric-server-mc.*.jar) do set JAR=%%f
if not exist "%JAR%" (
  echo Fabric is not installed here. Run:
  echo   java -jar fabric-installer.jar server -mcversion 1.21.1 -loader 0.16.14 -downloadMinecraft
  pause
  exit /b 1
)
if not exist server.properties copy server.properties.example server.properties >nul
set /p FLAGS=<jvm-flags.txt
java -Xms%MIN_RAM% -Xmx%MAX_RAM% %FLAGS% -jar "%JAR%" nogui %*
pause
