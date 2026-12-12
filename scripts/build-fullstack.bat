@echo off
setlocal
set ROOT=%~dp0..
cd /d "%ROOT%\frontend" || exit /b 1
call npm install || exit /b 1
set VITE_API_URL=/api
call npm run build || exit /b 1
if exist "%ROOT%\backend\src\main\resources\static" rmdir /s /q "%ROOT%\backend\src\main\resources\static"
mkdir "%ROOT%\backend\src\main\resources\static"
xcopy /e /i /y dist "%ROOT%\backend\src\main\resources\static" >nul
cd /d "%ROOT%\backend" || exit /b 1
call mvn -DskipTests clean package || exit /b 1
echo.
echo Done. Start the whole shop with:  java -jar backend\target\shopsphere.jar
