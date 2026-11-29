@echo off
setlocal
cd /d "%~dp0"
chcp 65001 >nul
if not exist out mkdir out
javac -encoding UTF-8 --release 11 -d out src\*.java
if errorlevel 1 exit /b 1
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp "out;lib/*" Main %*
exit /b %errorlevel%
