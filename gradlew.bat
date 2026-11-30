@echo off
set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot"
set "PATH=%JAVA_HOME%\bin;%PATH%"
"C:\gradle\gradle-8.11.1\bin\gradle.bat" %*
