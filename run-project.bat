
@echo off

title House Construction Tracker

echo Starting House Construction Tracker...

set "MAVEN_HOME=C:\apache-maven-3.10.0"
set "PATH=%MAVEN_HOME%\bin;%PATH%"

cd /d "%~dp0"

echo.
echo Compiling project...

call mvn clean compile

if errorlevel 1 (
    echo.
    echo Compilation failed!
    pause
    exit /b 1
)

echo.
echo Starting application...

call mvn org.codehaus.mojo:exec-maven-plugin:3.5.0:java "-Dexec.mainClass=LoginForm"

pause
