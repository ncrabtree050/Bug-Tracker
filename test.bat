@echo off
call build.bat
if %ERRORLEVEL% EQU 0 java -cp out Main
