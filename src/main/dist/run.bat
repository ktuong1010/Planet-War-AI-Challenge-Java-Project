@echo off
setlocal
cd /d "%~dp0"
REM JavaFX 11+ needs modules on the module path (single fat-jar is unreliable for JavaFX).
java --module-path "lib" --add-modules javafx.controls,javafx.fxml -cp "planet-wars-ai-1.0.0-SNAPSHOT.jar" com.planetwars.Main %*
if errorlevel 1 pause
