@echo off
chcp 65001 >nul
title Gimbo Launcher - Einrichtung / Setup
rem Doppelklick genügt: sucht Fire TV und Fernseher im Heimnetz und richtet alles ein.
rem Just double-click: finds Fire TV devices and TVs on your home network and sets everything up.
rem Vorher am Fire TV: Einstellungen > Mein Fire TV > Entwickleroptionen > ADB-Debugging an.
echo.
echo  Gimbo Launcher - Einrichtung / Setup
echo  -----------------------------------
echo  Am Fire TV muss ADB-Debugging eingeschaltet sein (Einstellungen ^> Mein Fire TV ^> Entwickleroptionen).
echo  ADB debugging must be on (Settings ^> My Fire TV ^> Developer options).
echo.
set "GIMBO_DIR=%LOCALAPPDATA%\Gimbo-Setup"
if not exist "%GIMBO_DIR%" mkdir "%GIMBO_DIR%"
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12;" ^
  "$f = Join-Path $env:GIMBO_DIR 'gimbo-setup.ps1';" ^
  "try { Invoke-WebRequest 'https://raw.githubusercontent.com/Hiarni/Gimbo-Launcher/main/setup/gimbo-setup.ps1' -OutFile $f -UseBasicParsing } catch { Write-Host 'GitHub nicht erreichbar / GitHub unreachable' -ForegroundColor Red; exit 1 };" ^
  "& $f"
echo.
pause
