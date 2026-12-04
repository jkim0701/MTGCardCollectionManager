@echo off
cd /d "%~dp0"
if not exist bin mkdir bin
javac -d bin src\mtgmanager\*.java src\mtgmanager\model\*.java src\mtgmanager\service\*.java src\mtgmanager\storage\*.java
if %errorlevel% neq 0 exit /b %errorlevel%
java -cp bin mtgmanager.Main
