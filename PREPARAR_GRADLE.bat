@echo off
cd /d "%~dp0"
echo Preparando el wrapper oficial de Gradle 8.9...
call gradlew.bat wrapper --gradle-version 8.9 --distribution-type bin
if errorlevel 1 (
  echo.
  echo Error: verifica tu conexion a Internet, Java 17 y la instalacion del SDK Android.
  pause
  exit /b 1
)
echo.
echo Wrapper creado. Abre la carpeta Incidentia en Android Studio y sincroniza el proyecto.
pause
