@echo off
rem Bootstrap for Gradle 8.14.3: downloads Gradle once into %USERPROFILE%\.gradle\wrappers
rem and runs it, so Gradle does not need to be installed by hand.
setlocal
set "GRADLE_VERSION=8.14.3"
set "WRAP_DIR=%USERPROFILE%\.gradle\wrappers"
set "GRADLE_HOME=%WRAP_DIR%\gradle-%GRADLE_VERSION%"

if not exist "%GRADLE_HOME%\bin\gradle.bat" (
    echo Downloading Gradle %GRADLE_VERSION% ^(one time^)...
    if not exist "%WRAP_DIR%" mkdir "%WRAP_DIR%"
    powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip' -OutFile '%WRAP_DIR%\gradle.zip'; Expand-Archive -Path '%WRAP_DIR%\gradle.zip' -DestinationPath '%WRAP_DIR%' -Force; Remove-Item '%WRAP_DIR%\gradle.zip'"
    if errorlevel 1 (
        echo Failed to download Gradle. Check the internet connection.
        exit /b 1
    )
)

call "%GRADLE_HOME%\bin\gradle.bat" %*
exit /b %errorlevel%
