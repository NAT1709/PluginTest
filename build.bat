@echo off
echo ==========================================
echo  Building SpinCraft v2.1.2 for Paper 26.2
echo ==========================================
mvn clean package
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo [ERROR] Build failed!
    pause
    exit /b 1
)
echo.
echo [SUCCESS] Your plugin JAR is ready at: target\SpinCraft-2.1.2.jar
pause
