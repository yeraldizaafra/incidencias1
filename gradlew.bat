@echo off
setlocal
set "APP_HOME=%~dp0"
set "GRADLE_VERSION=8.9"
if not defined GRADLE_USER_HOME set "GRADLE_USER_HOME=%USERPROFILE%\.gradle"
set "BOOT_DIR=%GRADLE_USER_HOME%\incidentia-bootstrap"
set "GRADLE_EXE=%BOOT_DIR%\gradle-%GRADLE_VERSION%\bin\gradle.bat"
if not exist "%GRADLE_EXE%" (
  echo Descargando y verificando Gradle %GRADLE_VERSION%...
  powershell -NoProfile -ExecutionPolicy Bypass -File "%APP_HOME%gradle\download-gradle.ps1" -Destination "%BOOT_DIR%" -Version "%GRADLE_VERSION%"
  if errorlevel 1 exit /b 1
)
pushd "%APP_HOME%"
call "%GRADLE_EXE%" -p "%CD%" %*
set "RESULT=%ERRORLEVEL%"
popd
exit /b %RESULT%
