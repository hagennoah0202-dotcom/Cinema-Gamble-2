@echo off
cd /d "%~dp0"
call gradlew.bat build
if errorlevel 1 (
  echo.
  echo FEHLER. Kopiere die Meldung oben und schick sie Claude. Ist Java 25 (JDK) installiert?
  pause
  exit /b 1
)
if not exist "%APPDATA%\.minecraft\mods" mkdir "%APPDATA%\.minecraft\mods"
copy /y "build\libs\paycinema-1.0.0.jar" "%APPDATA%\.minecraft\mods\"
echo.
echo FERTIG. Die Mod liegt im mods-Ordner.
pause
