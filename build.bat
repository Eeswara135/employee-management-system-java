@echo off
setlocal enabledelayedexpansion

echo ============================================================
echo Building Employee Management System (Plain Servlets + JDBC)
echo ============================================================

set "CLASSES_DIR=WebContent\WEB-INF\classes"
set "BUILD_DIR=build"
set "SERVLET_JAR="
set "JAVAC_EXE=javac"
set "JAR_EXE=jar"

if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\javac.exe" (
        set "JAVAC_EXE=%JAVA_HOME%\bin\javac.exe"
        set "JAR_EXE=%JAVA_HOME%\bin\jar.exe"
    )
) else if exist "C:\Program Files\Java\jdk-25\bin\javac.exe" (
    set "JAVAC_EXE=C:\Program Files\Java\jdk-25\bin\javac.exe"
    set "JAR_EXE=C:\Program Files\Java\jdk-25\bin\jar.exe"
)

if exist "lib-compile\servlet-api.jar" (
    set "SERVLET_JAR=lib-compile\servlet-api.jar"
) else if exist "lib-compile\tomcat-embed-core-10.1.28.jar" (
    set "SERVLET_JAR=lib-compile\tomcat-embed-core-10.1.28.jar"
) else if defined CATALINA_HOME (
    if exist "%CATALINA_HOME%\lib\servlet-api.jar" (
        set "SERVLET_JAR=%CATALINA_HOME%\lib\servlet-api.jar"
    )
)

if "%SERVLET_JAR%"=="" (
    echo [ERROR] Servlet API JAR not found in lib-compile\ or CATALINA_HOME\lib\.
    exit /b 1
)

if not exist "%CLASSES_DIR%" mkdir "%CLASSES_DIR%"
if not exist "%BUILD_DIR%" mkdir "%BUILD_DIR%"

del /q "%BUILD_DIR%\sources.txt" 2>nul
for /r src %%f in (*.java) do echo "%%f">> "%BUILD_DIR%\sources.txt"

echo Compiling Java sources using %SERVLET_JAR%...
"%JAVAC_EXE%" -encoding UTF-8 -cp "%SERVLET_JAR%;WebContent\WEB-INF\lib\*" -d "%CLASSES_DIR%" @"%BUILD_DIR%\sources.txt"
if errorlevel 1 (
    echo [ERROR] Compilation failed.
    exit /b 1
)

copy /y "src\db.properties" "%CLASSES_DIR%\db.properties" >nul

echo Packaging WAR archive at %BUILD_DIR%\ems.war...
"%JAR_EXE%" -cf "%BUILD_DIR%\ems.war" -C WebContent .
if errorlevel 1 (
    echo [ERROR] WAR packaging failed.
    exit /b 1
)

echo [SUCCESS] Build complete: %BUILD_DIR%\ems.war
endlocal
