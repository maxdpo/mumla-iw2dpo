@echo off
REM ============================================================
REM  install.bat - IW2DPO Mumlah installer for POC (via USB/adb)
REM  1) finds adb.exe (this folder, PATH, Android SDK, usual folders,
REM     and as last resort a full search on the disks)
REM  2) runs adb.exe FROM ITS OWN FOLDER (some PCs refuse to run it elsewhere)
REM  3) uninstalls se.lublin.mumla.beta (old) and se.lublin.mumla (new)
REM  4) installs mumlah.apk found in the SAME folder as this file
REM ============================================================
setlocal EnableExtensions
title Mumlah installer

set "HERE=%~dp0"
set "APK=%~dp0mumlah.apk"
set "OLDPKG=se.lublin.mumla.beta"
set "NEWPKG=se.lublin.mumla"

echo.
echo === Mumlah installer ===
echo.

REM --- 1. look for mumlah.apk -------------------------------------
if exist "%APK%" goto apk_ok
echo ************************************************************
echo  WARNING: mumlah.apk NOT FOUND
echo.
echo  install.bat and mumlah.apk must be in the SAME folder:
echo  %HERE%
echo ************************************************************
echo.
pause
exit /b 1
:apk_ok
echo Found APK : %APK%

REM --- 2. look for adb.exe ---------------------------------------
set "ADBDIR="
REM 2a. same folder as install.bat
call :try "%HERE%"
REM 2b. PATH
if not defined ADBDIR for /f "delims=" %%A in ('where adb.exe 2^>nul') do if not defined ADBDIR set "ADBDIR=%%~dpA"
REM 2c. Android SDK variables
if not defined ADBDIR if defined ANDROID_HOME call :try "%ANDROID_HOME%\platform-tools\"
if not defined ADBDIR if defined ANDROID_SDK_ROOT call :try "%ANDROID_SDK_ROOT%\platform-tools\"
REM 2d. usual folders (Android Studio SDK, platform-tools zip, Minimal ADB)
if not defined ADBDIR call :try "%LOCALAPPDATA%\Android\Sdk\platform-tools\"
if not defined ADBDIR call :try "%USERPROFILE%\AppData\Local\Android\Sdk\platform-tools\"
if not defined ADBDIR call :try "C:\platform-tools\"
if not defined ADBDIR call :try "C:\adb\"
if not defined ADBDIR call :try "C:\Android\platform-tools\"
if not defined ADBDIR call :try "C:\Android\Sdk\platform-tools\"
if not defined ADBDIR call :try "%ProgramFiles%\platform-tools\"
if not defined ADBDIR call :try "%ProgramFiles(x86)%\platform-tools\"
if not defined ADBDIR call :try "%ProgramFiles(x86)%\Minimal ADB and Fastboot\"
if not defined ADBDIR call :try "%ProgramFiles%\Minimal ADB and Fastboot\"
if not defined ADBDIR call :try "%USERPROFILE%\Downloads\platform-tools\"
if not defined ADBDIR call :try "%USERPROFILE%\Desktop\platform-tools\"
REM 2e. last resort: search the whole disks (can take some minutes)
if defined ADBDIR goto adb_found
echo adb.exe not found in the usual folders: searching the disks, please wait...
for %%D in (C D E F) do if not defined ADBDIR if exist %%D:\ for /f "delims=" %%A in ('where /r %%D:\ adb.exe 2^>nul') do if not defined ADBDIR set "ADBDIR=%%~dpA"
if defined ADBDIR goto adb_found
echo.
echo ************************************************************
echo  ERROR: adb.exe NOT FOUND on this PC.
echo  Download "SDK Platform-Tools for Windows", unzip it and copy
echo  adb.exe, AdbWinApi.dll and AdbWinUsbApi.dll in this folder:
echo  %HERE%
echo ************************************************************
echo.
pause
exit /b 1

:adb_found
echo Found adb : %ADBDIR%adb.exe
REM run adb from its own folder (needed on some PCs)
cd /d "%ADBDIR%"
adb.exe version >nul 2>&1
if errorlevel 1 (
    echo ERROR: adb.exe found but it does not start. Try to run this file as administrator.
    pause
    exit /b 1
)

REM --- 3. check the POC is connected ------------------------------
echo.
echo Waiting for the POC (connect USB cable, enable USB debugging)...
adb.exe wait-for-device
adb.exe get-state | findstr /i "device" >nul
if errorlevel 1 (
    echo ERROR: POC not ready. Check the USB cable and authorize this PC on the POC.
    pause
    exit /b 1
)

echo.
echo Mumla packages installed BEFORE:
adb.exe shell pm list packages | findstr /i mumla
if errorlevel 1 echo    (none)

REM --- 4. uninstall old and new package, ONLY if it exists ---------
REM before "adb uninstall" check that the app exists on the POC,
REM otherwise skip it (no more "Unknown package" Java exception)
echo.
call :uninst %OLDPKG%
call :uninst %NEWPKG%

REM --- 5. install mumlah.apk (full path, adb runs from its folder) -
echo.
echo Installing mumlah.apk ...
adb.exe install -r "%APK%"
if errorlevel 1 (
    echo.
    echo ERROR: installation FAILED. See the message above.
    pause
    exit /b 1
)

REM --- 6. IW2DPO 07-12-2026-1: "All files access" for the automatic
REM        import of Download\mumla-servers.json at the first start
echo.
echo Granting "All files access" (automatic import of mumla-servers.json) ...
adb.exe shell appops set %NEWPKG% MANAGE_EXTERNAL_STORAGE allow
if errorlevel 1 echo    WARNING: not granted, Mumlah will ask for it at the first start.

echo.
echo Mumla packages installed AFTER:
adb.exe shell pm list packages | findstr /i mumla

echo.
echo === DONE: Mumlah installed (%NEWPKG%) ===
echo NOTE: settings and servers were removed with the uninstall.
echo       At the first start Mumlah imports the servers automatically
echo       from /sdcard/Download/mumla-servers.json (if the file exists).
echo.
pause
endlocal
exit /b 0

REM --- subroutine: uninstalls package %1 only if it exists ---------
REM "pm path <package>" prints "package:/data/app/..." only if that EXACT
REM package is installed, nothing otherwise
:uninst
adb.exe shell pm path %~1 2>nul | findstr /b /c:"package:" >nul
if errorlevel 1 (
    echo %~1 not installed: uninstall skipped
    exit /b 0
)
echo %~1 found: uninstalling ...
adb.exe uninstall %~1
exit /b 0

REM --- subroutine: sets ADBDIR if adb.exe is in folder %1 ---------
:try
if exist "%~1adb.exe" set "ADBDIR=%~1"
exit /b 0
