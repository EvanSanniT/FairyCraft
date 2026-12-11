@echo off
rem Starts a FairyCraft NeoForge server. Run the NeoForge 21.1.268 installer with --installServer here first.
cd /d "%~dp0"
if "%NEOFORGE_VERSION%"=="" set NEOFORGE_VERSION=21.1.268
if "%MIN_RAM%"=="" set MIN_RAM=4G
if "%MAX_RAM%"=="" set MAX_RAM=6G
set ARGS=libraries\net\neoforged\neoforge\%NEOFORGE_VERSION%\win_args.txt
if not exist "%ARGS%" (
  echo NeoForge %NEOFORGE_VERSION% is not installed here. Run:
  echo   java -jar neoforge-%NEOFORGE_VERSION%-installer.jar --installServer
  pause
  exit /b 1
)
powershell -NoProfile -ExecutionPolicy Bypass -File fetch-mods.ps1
if errorlevel 1 (
  echo Could not download the mods in mods\required-mods.txt.
  pause
  exit /b 1
)
if not exist server.properties copy server.properties.example server.properties >nul
set /p FLAGS=<jvm-flags.txt
java -Xms%MIN_RAM% -Xmx%MAX_RAM% %FLAGS% @%ARGS% nogui %*
pause
