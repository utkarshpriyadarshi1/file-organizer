@echo off
setlocal
REM Build Native Android APK (Kotlin + Jetpack Compose) & Run Unit Tests
pushd "%~dp0..\..\android"
if exist gradlew.bat (
    call gradlew.bat testDebugUnitTest assembleDebug
) else (
    gradle testDebugUnitTest assembleDebug
)
popd
