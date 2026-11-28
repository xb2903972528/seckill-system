@echo off
chcp 65001 >nul
echo ========================================
echo   秒杀系统 - 本地启动
echo ========================================
echo.

set "JAVA_HOME=D:\develop\JDK"
set "MAVEN_HOME=D:\develop\maven"
set "PATH=%MAVEN_HOME%\bin;%JAVA_HOME%\bin;%PATH%"

cd /d "%~dp0"

echo [1/2] 检查环境...
java -version 2>&1 | findstr /C:"version"
echo.

echo [2/2] 启动应用（Ctrl+C 停止）...
echo.
call mvn spring-boot:run

pause
