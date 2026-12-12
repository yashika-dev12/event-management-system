@echo off
title Event Management System - Console Test
cd /d "%~dp0src"

echo ========================================================
echo   Compiling Event Management Module (Module 2)...
echo ========================================================

javac util\ValidationUtil.java util\DateUtil.java dto\EventDTO.java model\Event.java database\DBConnection.java dao\EventDAO.java service\EventService.java console\ConsoleInput.java console\EventConsole.java test\MockTestRunner.java

if %errorlevel% neq 0 (
    echo.
    echo [ERROR] Compilation failed. Please check if all files exist in src\
    pause
    exit /b %errorlevel%
)

echo.
echo ========================================================
echo   Compilation successful! Starting Console Interface...
echo ========================================================
echo.

java test.MockTestRunner

pause
