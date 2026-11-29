@REM ----------------------------------------------------------------------------
@REM LogiFlow Maven Wrapper Script
@REM Uses IntelliJ IDEA bundled Maven or System Maven
@REM ----------------------------------------------------------------------------
@echo off
setlocal

set "IDEA_MAVEN=C:\Program Files\JetBrains\IntelliJ IDEA 2026.2.3\plugins\maven-plugin\lib\maven3\bin\mvn.cmd"

if exist "%IDEA_MAVEN%" (
    call "%IDEA_MAVEN%" %*
    exit /b %ERRORLEVEL%
)

where mvn >nul 2>nul
if %ERRORLEVEL% equ 0 (
    call mvn %*
    exit /b %ERRORLEVEL%
)

echo [ERROR] Maven not found. Please ensure IntelliJ IDEA or Apache Maven is installed.
exit /b 1
