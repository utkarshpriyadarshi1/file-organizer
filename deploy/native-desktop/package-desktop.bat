@echo off
setlocal
REM Build Native Desktop App Executables (Windows NSIS Installer + Portable .exe)
REM Optional args: --portable | --win | --mac | --linux
node "%~dp0..\..\scripts\build.js" %*
