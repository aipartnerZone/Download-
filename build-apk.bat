@echo off
setlocal
echo === Building Download Zone APK ===

if not exist debug.keystore (
    if exist debug.keystore.base64 (
        echo Decoding debug.keystore from debug.keystore.base64...
        certutil -decode debug.keystore.base64 debug.keystore >nul
    )
)

if exist gradlew.bat (
    call gradlew.bat :app:assembleDebug
) else (
    gradle :app:assembleDebug
)

if errorlevel 1 (
    echo.
    echo Build failed. Make sure Android SDK and Java 17+ are installed.
    pause
    exit /b 1
)

copy /Y app\build\outputs\apk\debug\app-debug.apk DownloadZone-debug.apk >nul
echo.
echo SUCCESS! APK created at: DownloadZone-debug.apk
pause
