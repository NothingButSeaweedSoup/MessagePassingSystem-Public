@echo off
chcp 65001 >nul
echo ========================================
echo   启动消息传递系统 - 服务端
echo ========================================
echo.
java -Dfile.encoding=UTF-8 -jar target/message-server-jar-with-dependencies.jar
pause
