@echo off
REM ============================================================
REM  build.bat - IW2DPO: builds mumlah.apk (variant betaDebug)
REM  from C:\mumla-iw2dpo, without opening Android Studio.
REM  Uses the Java (JBR) shipped with Android Studio.
REM  Output: app\build\outputs\apk\beta\debug\mumlah.apk
REM ============================================================
setlocal EnableExtensions
title Mumlah build
cd /d "%~dp0"

if not defined JAVA_HOME if exist "%ProgramFiles%\Android\Android Studio\jbr\bin\java.exe" set "JAVA_HOME=%ProgramFiles%\Android\Android Studio\jbr"
if not defined JAVA_HOME (
    echo ERROR: Java not found. Install Android Studio or set JAVA_HOME.
    pause
    exit /b 1
)
echo JAVA_HOME = %JAVA_HOME%
echo.
echo Building mumlah.apk (assembleBetaDebug) ...
echo.
call gradlew.bat :app:assembleBetaDebug
if errorlevel 1 (
    echo.
    echo ************************************************************
    echo  BUILD FAILED: see the errors above.
    echo ************************************************************
    pause
    exit /b 1
)
echo.
echo === BUILD OK ===
dir "app\build\outputs\apk\beta\debug\mumlah.apk"
echo.
pause
endlocal
exit /b 0
