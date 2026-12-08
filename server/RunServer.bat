@echo off
setlocal
cd /d "%~dp0.."
if not defined JAVA_HOME if exist "%ProgramFiles%\Android\Android Studio\jbr\bin\java.exe" (
    set "JAVA_HOME=%ProgramFiles%\Android\Android Studio\jbr"
)
if not defined JAVA_HOME if exist "D:\DAU_2027\Lap trinh di dong\jbr\bin\java.exe" (
    set "JAVA_HOME=D:\DAU_2027\Lap trinh di dong\jbr"
)
if not defined CLINIC_DB set "CLINIC_DB=%~dp0clinic.db"
if not defined CLINIC_TEST_OTP_DIR set "CLINIC_TEST_OTP_DIR=%~dp0test-otp"
call gradlew.bat :server:run
set "ERR=%errorlevel%"
if not "%ERR%"=="0" pause
exit /b %ERR%
