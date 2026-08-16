@echo off
set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-21.0.3.9-hotspot"
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo Starting Create: Pneumatic Express Dev Client (Minecraft 1.21.1)...
call gradlew.bat runClient
pause
