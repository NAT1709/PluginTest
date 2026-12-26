@echo off
echo ==========================================
echo  Building CS2Crate v2.1.0 for Paper 26.2
echo ==========================================
mvn clean package
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo [ERROR] Build failed!
    pause
    exit /b 1
)
echo.
echo [SUCCESS] Your plugin JAR is ready at: target\CS2Crate-2.1.0.jar
pause
