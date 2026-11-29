@echo off
chcp 65001 >nul
rem ============================================================================
rem  后端一键启动脚本（Windows 双击即可运行）
rem  ----------------------------------------------------------------------------
rem  【它做了什么】
rem    1. 切换到脚本所在目录（backend），保证相对路径正确
rem    2. 检查 JAVA_HOME / java / mvnw.cmd 是否就绪
rem    3. 用 Maven Wrapper 启动 Spring Boot（首次会自动下载 Maven）
rem
rem  【想改 X 该动哪里】
rem    - 想换端口           → 改 src\main\resources\application.yml 里的 server.port
rem    - 想换数据库         → 改 application.yml 里的 spring.profiles.active（h2 / mysql）
rem    - 想打成一个 jar 包  → 把最后一行改成：call mvnw.cmd -DskipTests package
rem ============================================================================

cd /d "%~dp0"

echo ============================================================
echo  简单后台管理系统 - 后端启动器
echo ============================================================
echo.

echo [1/3] 检查环境...
echo       JAVA_HOME = %JAVA_HOME%
where java
where mvnw.cmd >nul 2>nul
if errorlevel 1 (
    echo.
    echo [错误] 没找到 mvnw.cmd，说明 backend 目录不完整。
    echo        请确认你是完整克隆了仓库。
    goto end
)
echo       [OK] Maven Wrapper 就绪
echo.

echo [2/3] 启动 Spring Boot（首次运行需要下载依赖，请耐心等待）...
echo.

echo [3/3] 启动完成后：
echo        后端地址   http://localhost:8080
echo        健康检查   http://localhost:8080/api/health
echo        默认账号   admin / 123456
echo        按 Ctrl+C 停止服务
echo.

call mvnw.cmd spring-boot:run

:end
echo.
pause
