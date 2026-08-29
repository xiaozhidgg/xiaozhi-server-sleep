@echo off
setlocal
rem Build the ServerSleep mod. Uses the neoforged mirror so it works even when
rem maven.neoforged.net is blocked (mainland China). Output: build\libs\xiaozhiserversleep-1.1.0-neoforge-1.21.1.jar
set DIR=%~dp0
call "%DIR%gradlew.bat" -p "%DIR%" --console=plain --init-script "%DIR%gradle\neoforged-mirror.init.gradle" build %*
endlocal
