@echo off
rem Makes the app that opens with a double-click. See "Make the double-click app" in the README.
rem
rem   Double-click this file:               builds it in "Frances University" in your user folder
rem   build-app.bat "D:\Another folder"     builds it there instead, without asking anything
rem
rem Needs the Java Development Kit (JDK) 21 or newer. Nothing is downloaded.

setlocal
cd /d "%~dp0"
set "NAME=Frances University"
set "TARGET=%USERPROFILE%\%NAME%"
set "ASK=yes"
if not "%~1"=="" (
    set "TARGET=%~f1"
    set "ASK="
)
set "WORK=%TEMP%\sers-build-%RANDOM%"

rem The parts of Java that go into the app. The last two are not used by our code directly: secure email needs
rem jdk.crypto.ec, and screen readers need jdk.accessibility.
set "MODULES=java.desktop,java.management,java.naming,java.security.jgss,java.security.sasl,java.sql,jdk.crypto.ec,jdk.accessibility"

set "JDK="
if exist "%JAVA_HOME%\bin\jpackage.exe" set "JDK=%JAVA_HOME%\bin\"
if not defined JDK for /f "delims=" %%P in ('where jpackage.exe 2^>nul') do if not defined JDK set "JDK=%%~dpP"
if not defined JDK (
    echo The Java Development Kit was not found. Please install JDK 21 or newer, for example from https://adoptium.net
    goto stop
)

tasklist /fi "imagename eq %NAME%.exe" 2>nul | find /i "%NAME%.exe" >nul && (
    echo The app is open. Please close it first, then try again.
    goto stop
)
rem Never touch a folder with these names that this script did not make.
set "OTHER="
if exist "%TARGET%\app" set "OTHER=yes"
if exist "%TARGET%\runtime" set "OTHER=yes"
if exist "%TARGET%\app\sers.jar" set "OTHER="
if defined OTHER (
    echo "%TARGET%" belongs to another program. Please choose another folder.
    goto stop
)

echo Compiling the code...
mkdir "%WORK%\classes" "%WORK%\input" || goto stop
"%JDK%javac" -proc:none --release 21 -encoding UTF-8 -cp "lib/*" -sourcepath src -d "%WORK%\classes" src\sers\App.java || goto stop
xcopy /e /i /q src\images "%WORK%\classes\images" >nul || goto stop
"%JDK%jar" --create --file "%WORK%\input\sers.jar" --main-class sers.App -C "%WORK%\classes" . || goto stop
copy /y lib\*.jar "%WORK%\input" >nul || goto stop

echo Building the app. This takes about half a minute...
"%JDK%jpackage" --type app-image --name "%NAME%" --dest "%WORK%" --input "%WORK%\input" --main-jar sers.jar ^
    --main-class sers.App --icon tools\app.ico --app-version 1.0.0 --vendor "Group 1" ^
    --description "Student Registration and Enrollment System" --add-modules %MODULES% ^
    --java-options "-Dsers.config=$APPDIR\..\config.properties" || goto stop

rem Replace only the parts this script made. The settings and everything else in the folder stay.
if not exist "%TARGET%" mkdir "%TARGET%" || goto stop
if exist "%TARGET%\app" rmdir /s /q "%TARGET%\app"
if exist "%TARGET%\runtime" rmdir /s /q "%TARGET%\runtime"
xcopy /e /i /q /y "%WORK%\%NAME%" "%TARGET%" >nul || goto stop

if exist "%TARGET%\config.properties" (
    echo Kept the settings that were already in "%TARGET%\config.properties".
) else if exist config.properties (
    copy config.properties "%TARGET%" >nul || goto stop
    echo Copied your settings to "%TARGET%\config.properties".
) else (
    copy config.example.properties "%TARGET%\config.properties" >nul || goto stop
    echo Please open "%TARGET%\config.properties" and fill in your database password.
)
rmdir /s /q "%WORK%"

echo.
echo Done. The app is "%TARGET%\%NAME%.exe".
if not defined ASK exit /b 0

echo.
choice /c YN /m "Put a shortcut on your Desktop"
if not errorlevel 2 powershell -NoProfile -Command "$l = (New-Object -ComObject WScript.Shell).CreateShortcut((Join-Path ([Environment]::GetFolderPath('Desktop')) ($env:NAME + '.lnk'))); $l.TargetPath = Join-Path $env:TARGET ($env:NAME + '.exe'); $l.WorkingDirectory = $env:TARGET; $l.Save()"
start "" explorer "%TARGET%"
exit /b 0

:stop
echo.
echo The app was not built.
if exist "%WORK%" rmdir /s /q "%WORK%"
if defined ASK pause
exit /b 1
