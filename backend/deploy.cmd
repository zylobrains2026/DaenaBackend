@echo off
REM =====================================================
REM Production Deployment Script (Windows)
REM =====================================================
REM Usage: deploy.cmd [baseline|build|run]

setlocal EnableDelayedExpansion

set PROFILE=prod
set JAR_NAME=backend-0.0.1-SNAPSHOT.jar
set JAR_PATH=target\%JAR_NAME%

if "%1"=="" goto :usage
if "%1"=="baseline" goto :baseline
if "%1"=="build" goto :build
if "%1"=="run" goto :run
goto :usage

:baseline
echo ==^> Running Flyway baseline...
call mvnw.cmd flyway:baseline -Dspring.profiles.active=%PROFILE%
if errorlevel 1 (
    echo ERROR: Flyway baseline failed
    exit /b 1
)
echo ==^> Flyway baseline completed
goto :end

:build
echo ==^> Building production JAR...
call mvnw.cmd clean package -DskipTests
if errorlevel 1 (
    echo ERROR: Build failed
    exit /b 1
)
if not exist "%JAR_PATH%" (
    echo ERROR: JAR file not found at %JAR_PATH%
    exit /b 1
)
echo ==^> Build completed: %JAR_PATH%
goto :end

:run
echo ==^> Starting production server...
echo WARNING: Make sure environment variables are set!
echo.
if not exist "%JAR_PATH%" (
    echo ERROR: JAR not found. Run 'deploy.cmd build' first
    exit /b 1
)
java -Xms512m -Xmx2048m -jar "%JAR_PATH%" --spring.profiles.active=%PROFILE%
goto :end

:usage
echo Usage: %0 {baseline^|build^|run}
echo.
echo Commands:
echo   baseline  - Run Flyway baseline (first deployment only)
echo   build     - Build production JAR
echo   run       - Run production server
echo.
echo Example deployment flow:
echo   1. Set environment variables (use 'set' command)
echo   2. deploy.cmd baseline    REM First time only
echo   3. deploy.cmd build
echo   4. deploy.cmd run
echo.
echo Required environment variables:
echo   set DATABASE_URL=jdbc:postgresql://...
echo   set DATABASE_USERNAME=postgres
echo   set DATABASE_PASSWORD=your_password
echo   set JWT_SECRET=your_secret
echo   set STRIPE_SECRET_KEY=sk_live_...
echo   set S3_BUCKET_NAME=your-bucket
echo   set AWS_ACCESS_KEY_ID=your_key
echo   set AWS_SECRET_ACCESS_KEY=your_secret
echo   set MAIL_USERNAME=your_email
echo   set MAIL_PASSWORD=your_password
exit /b 1

:end
endlocal
