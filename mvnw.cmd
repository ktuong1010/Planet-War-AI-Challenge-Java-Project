@echo off
setlocal

REM Minimal Maven Wrapper for this project (no Maven install needed)

set "MAVEN_PROJECTBASEDIR=%~dp0"
if "%MAVEN_PROJECTBASEDIR:~-1%"=="\" set "MAVEN_PROJECTBASEDIR=%MAVEN_PROJECTBASEDIR:~0,-1%"

set "WRAPPER_JAR=%MAVEN_PROJECTBASEDIR%\.mvn\wrapper\maven-wrapper.jar"

if not exist "%WRAPPER_JAR%" (
  if not exist "%MAVEN_PROJECTBASEDIR%\.mvn\wrapper" mkdir "%MAVEN_PROJECTBASEDIR%\.mvn\wrapper"
  echo Downloading Maven Wrapper...
  powershell -NoProfile -ExecutionPolicy Bypass -Command "[Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; (New-Object Net.WebClient).DownloadFile('https://repo.maven.apache.org/maven2/io/takari/maven-wrapper/0.5.6/maven-wrapper-0.5.6.jar','%WRAPPER_JAR%')"
)

set "JAVA_EXE=java"
if defined JAVA_HOME (
  REM Handle both cases:
  REM 1) JAVA_HOME=/path/to/jdk (then java.exe is under JAVA_HOME/bin/java.exe)
  REM 2) JAVA_HOME=/path/to/java.exe (wrong but seen on this machine)
  if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
  if exist "%JAVA_HOME%\java.exe" set "JAVA_EXE=%JAVA_HOME%\java.exe"
  if exist "%JAVA_HOME%" set "JAVA_EXE=%JAVA_HOME%"
)

"%JAVA_EXE%" -cp "%WRAPPER_JAR%" -Dmaven.multiModuleProjectDirectory="%MAVEN_PROJECTBASEDIR%" org.apache.maven.wrapper.MavenWrapperMain %*

endlocal
