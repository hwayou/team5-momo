@echo off
setlocal
cd /d "%~dp0"
chcp 65001 >nul
if not exist out mkdir out
set "sourceRoot=..\server\src\main\java"
javac -encoding UTF-8 --release 11 -d out -sourcepath "%sourceRoot%" "%sourceRoot%\kr\ac\knu\team5\momo\console\Main.java"
if errorlevel 1 exit /b 1
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp "out;lib/*" kr.ac.knu.team5.momo.console.Main %*
exit /b %errorlevel%
