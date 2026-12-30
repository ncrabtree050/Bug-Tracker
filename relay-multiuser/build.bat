@echo off
cd /d "%~dp0"
where javac >nul 2>nul
if errorlevel 1 (
	echo A JDK 17 or newer with javac on PATH is required.
	exit /b 1
)
if exist out rmdir /S /Q out
mkdir out
javac -d out src\Main.java src\server\*.java
if errorlevel 1 exit /b 1
echo Build successful.
