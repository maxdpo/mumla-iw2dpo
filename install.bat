@echo off
REM ============================================================
REM  install.bat - IW2DPO Mumlah installer for POC (via USB/adb)
REM  1) finds adb.exe (this folder, PATH, Android SDK, usual folders,
REM     and as last resort a full search on the disks)
REM  2) runs adb.exe FROM ITS OWN FOLDER (some PCs refuse to run it elsewhere)
REM  3) uninstalls only se.lublin.mumla.beta (old package)
REM  4) installs mumlah.apk (SAME folder as this file) as an UPDATE:
REM     servers, Microphone volume and all the settings are kept
REM ============================================================
setlocal EnableExtensions
title Mumlah installer

set "HERE=%~dp0"
set "APK=%~dp0mumlah.apk"
set "OLDPKG=se.lublin.mumla.beta"
set "NEWPKG=se.lublin.mumla"
REM IW2DPO 07-12-2026: coloured progress bar (PowerShell) used by :progress.
REM Runs "adb.exe %PB_ARGS%" in background and draws 20 coloured squares
REM (red, yellow, green) in at least 5 seconds; exit code = adb exit code.
set "PB_PS=$adb=$env:ADBDIR+'adb.exe'; $p=Start-Process -FilePath $adb -ArgumentList $env:PB_ARGS -NoNewWindow -PassThru -RedirectStandardOutput $env:PB_LOG -RedirectStandardError ($env:PB_LOG+'.err'); $null=$p.Handle; $n=20; Write-Host -NoNewline ($env:PB_LABEL.PadRight(20)); $t=[Diagnostics.Stopwatch]::StartNew(); for($i=1; $i -le $n; $i++){ while($t.ElapsedMilliseconds -lt ($i*5000/$n)){ Start-Sleep -Milliseconds 50 }; if($i -eq $n){ $p.WaitForExit() }; if($i -le 7){$c='Red'} elseif($i -le 14){$c='Yellow'} else {$c='Green'}; Write-Host -NoNewline -BackgroundColor $c '  '; Write-Host -NoNewline ' ' }; $p.WaitForExit(); if($p.ExitCode -eq 0){ Write-Host ' OK' -ForegroundColor Green } else { Write-Host ' FAILED' -ForegroundColor Red }; exit $p.ExitCode"

REM IW2DPO 08-12-2026: ask to connect the POC first. The double line is
REM drawn by PowerShell (char U+2550) so this file stays plain ASCII and
REM the line is shown correctly whatever the console code page.
echo.
powershell -NoProfile -Command "$l=[string][char]0x2550*58; Write-Host $l -ForegroundColor Yellow; Write-Host ' CONNECT THE USB TO THE POC AND PRESS ENTER TO CONTINUE' -ForegroundColor Yellow; Write-Host $l -ForegroundColor Yellow" 2>nul
if errorlevel 1 (
    echo ==========================================================
    echo  CONNECT THE USB TO THE POC AND PRESS ENTER TO CONTINUE
    echo ==========================================================
)
set /p "PB_ENTER="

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
REM 2.0 IW2DPO 08-12-2026: the path of adb.exe found the first time is stored
REM     in adb_path.txt (same folder as install.bat): read it, no search needed
set "ADBDB=%HERE%adb_path.txt"
set "ADBCACHE="
set "ADBFROMCACHE="
if exist "%ADBDB%" set /p "ADBCACHE=" < "%ADBDB%"
if defined ADBCACHE call :try "%ADBCACHE%"
if defined ADBDIR set "ADBFROMCACHE=1"
if defined ADBDIR echo adb.exe path read from adb_path.txt
if defined ADBDIR goto adb_found
:adb_search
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
echo searching for adb.exe..... it takes some minutes, wait.......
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
if not errorlevel 1 goto adb_ok
REM IW2DPO 08-12-2026: stored path no longer valid: delete it and search again
if not defined ADBFROMCACHE goto adb_broken
echo adb.exe stored in adb_path.txt does not start: searching again ...
cd /d "%HERE%"
del "%ADBDB%" >nul 2>&1
set "ADBDIR="
set "ADBFROMCACHE="
goto adb_search
:adb_broken
echo ERROR: adb.exe found but it does not start. Try to run this file as administrator.
pause
exit /b 1
:adb_ok
REM IW2DPO 08-12-2026: store the path for the next time
if defined ADBFROMCACHE goto adb_saved
>"%ADBDB%" echo(%ADBDIR%
if errorlevel 1 (echo    WARNING: cannot write adb_path.txt) else (echo adb.exe path stored in adb_path.txt)
:adb_saved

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
REM IW2DPO 30-12-2026: %NEWPKG% is NO MORE uninstalled here: it deleted all
REM the settings (Microphone volume back to 100%%). "install -r" keeps them.

REM --- 5. install mumlah.apk (full path, adb runs from its folder) -
echo.
echo Installing mumlah.apk ...
set "PB_ARGS=install -r "%APK%""
call :progress "mumlah.apk"
if not errorlevel 1 goto install_ok
REM IW2DPO 30-12-2026: uninstall ONLY if Android refuses the update, and ask first
if not defined PB_REFUSED goto install_failed
echo.
echo WARNING: this APK cannot update the installed Mumlah (different key or older version).
echo It must be uninstalled first: ALL the settings on the POC will be LOST.
set "PB_YES="
set /p "PB_YES=Type YES to uninstall it, or press ENTER to stop: "
if /i not "%PB_YES%"=="YES" goto install_failed
call :uninst %NEWPKG%
call :progress "mumlah.apk"
if not errorlevel 1 goto install_ok
:install_failed
echo.
echo ERROR: installation FAILED. See the message above.
pause
exit /b 1
:install_ok

REM --- 6. IW2DPO 07-12-2026-1: "All files access" for the automatic
REM        import of Download\mumla-servers.json at the first start.
REM        Silent (07-12-2026): on some firmware appops does not know
REM        MANAGE_EXTERNAL_STORAGE; then Mumlah asks for it at the first start
adb.exe shell appops set %NEWPKG% MANAGE_EXTERNAL_STORAGE allow >nul 2>&1

echo.
echo Mumla packages installed AFTER:
adb.exe shell pm list packages | findstr /i mumla

REM --- 7. IW2DPO 07-12-2026: copy mumla-servers.json (if present in the
REM        same folder as this file) to /sdcard/Download/ on the POC:
REM        Mumlah imports it automatically at the first start
echo.
if not exist "%HERE%mumla-servers.json" goto no_servers_file
echo Found mumla-servers.json: copying it to /sdcard/Download/ ...
set "PB_ARGS=push "%HERE%mumla-servers.json" /sdcard/Download/mumla-servers.json"
call :progress "mumla-servers.json"
if errorlevel 1 echo    WARNING: copy FAILED, add the servers manually.
goto servers_file_done
:no_servers_file
echo mumla-servers.json not found in "%HERE%": copy skipped
:servers_file_done

REM --- 8. IW2DPO 08-12-2026: mumla-servers.json NOT in this folder but
REM         present on the POC (/sdcard/Download): download it from the
REM         POC and save it here, alongside install.bat (coloured bar)
if exist "%HERE%mumla-servers.json" goto servers_local_ok
adb.exe shell "test -f /sdcard/Download/mumla-servers.json && echo FOUND" 2>nul | findstr /c:"FOUND" >nul
if errorlevel 1 goto servers_local_ok
echo.
echo mumla-servers.json found on the POC: downloading it to this folder ...
set "PB_ARGS=pull /sdcard/Download/mumla-servers.json "%HERE%mumla-servers.json""
call :progress "mumla-servers.json"
if errorlevel 1 echo    WARNING: download FAILED.
:servers_local_ok

echo.
echo === DONE: Mumlah installed (%NEWPKG%) ===
echo NOTE: servers are re-imported automatically if the file exists
echo       in /sdcard/Download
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

REM --- subroutine: IW2DPO 07-12-2026 coloured progress bar ---------
REM %1 = label shown before the bar; PB_ARGS = adb.exe arguments.
REM The adb messages (e.g. "Success") are shown after the bar.
:progress
set "PB_LABEL=%~1"
set "PB_LOG=%TEMP%\mumlah_progress.log"
del "%PB_LOG%" "%PB_LOG%.err" >nul 2>&1
powershell -NoProfile -ExecutionPolicy Bypass -Command "%PB_PS%"
set "PB_RC=%errorlevel%"
type "%PB_LOG%" 2>nul
type "%PB_LOG%.err" 2>nul
set "PB_REFUSED="
findstr /c:"INSTALL_FAILED_UPDATE_INCOMPATIBLE" /c:"INSTALL_FAILED_VERSION_DOWNGRADE" "%PB_LOG%" "%PB_LOG%.err" >nul 2>&1
if not errorlevel 1 set "PB_REFUSED=1"
del "%PB_LOG%" "%PB_LOG%.err" >nul 2>&1
exit /b %PB_RC%

REM --- subroutine: sets ADBDIR if adb.exe is in folder %1 ---------
:try
if exist "%~1adb.exe" set "ADBDIR=%~1"
exit /b 0
