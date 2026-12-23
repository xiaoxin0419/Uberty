@echo off
cd /d "%~dp0"
if exist "%~dp0pythonw.exe" goto SILENT
if exist "%~dp0python.exe" goto CONSOLE
python main.py
goto END
:SILENT
start "" "%~dp0pythonw.exe" main.py
goto END
:CONSOLE
start "" "%~dp0python.exe" main.py
:END
