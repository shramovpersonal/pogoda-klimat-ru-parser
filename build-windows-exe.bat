@echo off
setlocal

cd /d "%~dp0"

echo Building portable Windows app image...
call gradlew.bat clean windowsPortableZip
if errorlevel 1 exit /b %errorlevel%

echo.
echo Portable EXE:
echo %CD%\build\jpackage\pogodaiklimatruPARSER\pogodaiklimatruPARSER.exe
echo.
echo Portable ZIP:
echo %CD%\build\distributions\pogodaiklimatruPARSER-1.0.0-windows-x64-portable.zip
echo.
echo Important: for the portable build, copy the whole pogodaiklimatruPARSER folder or use the ZIP.
echo The EXE needs the bundled runtime folders next to it.
echo.

where candle.exe >nul 2>nul
if errorlevel 1 (
    echo Installer EXE skipped. Install WiX Toolset 3.x and add it to PATH to build the installer.
    exit /b 0
)

where light.exe >nul 2>nul
if errorlevel 1 (
    echo Installer EXE skipped. Install WiX Toolset 3.x and add it to PATH to build the installer.
    exit /b 0
)

echo Building Windows installer EXE...
call gradlew.bat jpackage
if errorlevel 1 exit /b %errorlevel%

echo.
echo Installer EXE is in:
echo %CD%\build\jpackage

endlocal
