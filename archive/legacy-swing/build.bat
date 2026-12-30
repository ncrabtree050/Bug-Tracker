@echo off
if not exist out mkdir out
javac -d out src\Main.java src\app\*.java src\model\*.java src\repository\*.java src\service\*.java src\ui\*.java
if %ERRORLEVEL% EQU 0 echo Build successful.
