@REM ----------------------------------------------------------------------------
@REM Maven Wrapper startup script for Windows
@REM ----------------------------------------------------------------------------
@setlocal

@set WRAPPER_JAR="%~dp0\.mvn\wrapper\maven-wrapper.jar"
@set WRAPPER_PROPERTIES="%~dp0\.mvn\wrapper\maven-wrapper.properties"

@REM Download maven-wrapper.jar if not present
@if not exist %WRAPPER_JAR% (
    @echo Downloading Maven Wrapper...
    powershell -Command "Invoke-WebRequest -Uri 'https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.3.2/maven-wrapper-3.3.2.jar' -OutFile '%~dp0\.mvn\wrapper\maven-wrapper.jar'"
)

@REM Find Java
@if defined JAVA_HOME (
    @set "JAVACMD=%JAVA_HOME%\bin\java.exe"
) else (
    @set "JAVACMD=java"
)

%JAVACMD% -cp %WRAPPER_JAR% org.apache.maven.wrapper.MavenWrapperMain %*
