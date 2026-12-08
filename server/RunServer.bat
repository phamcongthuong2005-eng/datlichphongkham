@echo off
chcp 65001 > nul
echo ===================================================
echo   DANG KHOI DONG SERVER TCP/IP PHONG KHAM LE LOI
echo   Chuyen Khoa: Co Xuong Khop - Lap Trinh Mang
echo ===================================================
cd /d "%~dp0"

set "JAVAC_CMD=javac"
set "JAVA_CMD=java"

if exist "D:\DAU_2027\Lap trinh di dong\jbr\bin\javac.exe" (
    set "JAVAC_CMD=D:\DAU_2027\Lap trinh di dong\jbr\bin\javac.exe"
    set "JAVA_CMD=D:\DAU_2027\Lap trinh di dong\jbr\bin\java.exe"
)
if not exist "%JAVAC_CMD%" if exist "C:\Program Files\Android\Android Studio\jbr\bin\javac.exe" (
    set "JAVAC_CMD=C:\Program Files\Android\Android Studio\jbr\bin\javac.exe"
    set "JAVA_CMD=C:\Program Files\Android\Android Studio\jbr\bin\java.exe"
)
if not exist "%JAVAC_CMD%" if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" (
    set "JAVAC_CMD=%JAVA_HOME%\bin\javac.exe"
    set "JAVA_CMD=%JAVA_HOME%\bin\java.exe"
)

if not exist "bin" mkdir "bin"

echo [1/2] Dang bien dich ma nguon Java Server TCP/IP...
"%JAVAC_CMD%" -encoding UTF-8 -d bin src\org\json\*.java src\com\phongkham\server\*.java

if errorlevel 1 (
    echo.
    echo [LUU Y] Bien dich that bai. Hay kiem tra duong dan JDK.
    echo.
    pause
    exit /b 1
)

echo [2/2] Khoi chay Server TCP/IP Phong Kham Le Loi tren cong 8888...
echo.
"%JAVA_CMD%" -Dfile.encoding=UTF-8 -cp bin com.phongkham.server.ServerMain
pause
