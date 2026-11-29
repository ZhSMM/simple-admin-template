@echo off
chcp 65001 >nul
rem ============================================================================
rem  环境自检脚本：跑项目之前，先确认这台机器的工具都装好了
rem  用法：双击运行，或在终端执行 scripts\check-env.cmd
rem ============================================================================

echo ============================================================
echo  环境自检
echo ============================================================
echo.

echo [1] JDK
where java >nul 2>nul
if errorlevel 1 (
    echo     [X] 没找到 java，请安装 JDK 21 并配置 PATH
) else (
    java -version 2>&1 | findstr /C:"version" | more
    java -version 2>&1 | findstr /C:"version"
)
echo     JAVA_HOME = %JAVA_HOME%
echo.

echo [2] Maven
where mvn >nul 2>nul
if errorlevel 1 (
    echo     [X] 没找到 mvn。项目自带 Maven Wrapper，可直接用 backend\mvnw.cmd，无需安装
) else (
    mvn -v 2>&1 | findstr /C:"Apache Maven"
)
echo     MAVEN_HOME = %MAVEN_HOME%
echo.

echo [3] Node.js
where node >nul 2>nul
if errorlevel 1 (
    echo     [X] 没找到 node，请安装 Node.js 18+
) else (
    node -v
)
where npm >nul 2>nul
if errorlevel 1 (
    echo     [X] 没找到 npm
) else (
    npm -v
)
echo.

echo ============================================================
echo  提示：本项目后端要求 JDK 21+，前端要求 Node 18+
echo ============================================================
pause
