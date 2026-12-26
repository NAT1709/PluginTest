@echo off
echo ==========================================
echo  Building CS2Crate Plugin for Paper 26.2
echo ==========================================
mvn clean package
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo [ERROR] Build failed! Please make sure JDK 25 and Maven are installed.
    pause
    exit /b 1
)
echo.
echo [SUCCESS] Your plugin JAR is ready at: target\CS2Crate-2.0.0.jar
pause
