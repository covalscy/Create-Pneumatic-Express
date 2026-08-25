@rem Minimal Gradle wrapper launcher; gradle-wrapper.jar is the official Gradle 8.8 wrapper binary.
@echo off
setlocal
set DIR=%~dp0
java -classpath "%DIR%gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain %*
endlocal
