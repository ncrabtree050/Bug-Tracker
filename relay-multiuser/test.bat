@echo off
cd /d "%~dp0"
call build.bat
if errorlevel 1 exit /b 1
javac -cp "out;lib\*" -d out tests\*.java tests\server\*.java
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp "out;lib\*" tests.TestSuite %*
