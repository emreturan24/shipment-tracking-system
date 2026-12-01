@echo off
chcp 65001 >nul
if exist out rmdir /s /q out
javac -encoding UTF-8 -d out src\kargo\Main.java src\kargo\model\*.java src\kargo\servis\*.java src\kargo\depo\*.java src\kargo\istisna\*.java src\kargo\ui\*.java || (pause & exit /b 1)
rem Arayuz icin: kargo.Main   |   Konsol menusu icin: kargo.Main konsol
java -Dstdout.encoding=UTF-8 -cp out kargo.Main %*
