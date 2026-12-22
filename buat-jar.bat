@echo off
REM Membuat SIPADU.jar.
setlocal
cd /d "%~dp0"

set "JDK_BIN="
where jar >nul 2>&1
if errorlevel 1 (
    if defined JAVA_HOME if exist "%JAVA_HOME%\bin\jar.exe" set "JDK_BIN=%JAVA_HOME%\bin\"
    if not defined JDK_BIN (
        for /d %%D in ("C:\Program Files\Java\jdk-*") do (
            if exist "%%~fD\bin\jar.exe" set "JDK_BIN=%%~fD\bin\"
        )
    )
)

if exist build rmdir /s /q build
mkdir build\classes

"%JDK_BIN%javac" -encoding UTF-8 -cp "lib\*" -sourcepath src\main\java -d build\classes src\main\java\com\sipadu\gui\DesktopMain.java
if errorlevel 1 goto error

xcopy src\main\resources build\classes /E /I /Y >nul
if errorlevel 1 goto error

(
echo Class-Path: lib/zxing-core-3.5.3.jar lib/zxing-javase-3.5.3.jar
echo.
) > build\manifest.txt

"%JDK_BIN%jar" --create --file SIPADU.jar --main-class com.sipadu.gui.DesktopMain --manifest build\manifest.txt -C build\classes .
if errorlevel 1 goto error

echo.
echo Selesai. Jalankan: jalankan.bat atau SIPADU.jar
exit /b 0

:error
echo.
echo Gagal membuat JAR. Pastikan JDK 17+ terpasang.
exit /b 1
