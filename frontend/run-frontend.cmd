@echo off
chcp 65001 >nul
rem ============================================================================
rem  前端一键启动脚本（Windows 双击即可运行）
rem  ----------------------------------------------------------------------------
rem  【它做了什么】
rem    1. 切到 frontend 目录
rem    2. 检查 node / npm 是否就绪
rem    3. 首次运行自动 npm install，之后直接启动 vite 开发服务器
rem
rem  【想改 X 该动哪里】
rem    - 想换端口         → 改 vite.config.ts 里的 server.port
rem    - 想换后端地址     → 改 vite.config.ts 里的 server.proxy.target
rem    - 想打包上线       → 把最后一行改成：call npm run build
rem ============================================================================

cd /d "%~dp0"

echo ============================================================
echo  简单后台管理系统 - 前端启动器
echo ============================================================
echo.

where node >nul 2>nul
if errorlevel 1 (
    echo [错误] 没有检测到 Node.js，请先安装 Node.js 18 或更高版本。
    goto end
)
echo [1/2] Node.js 版本: 
node -v
echo.

if not exist "node_modules" (
    echo [2/2] 首次运行，正在安装依赖（需要几分钟，请耐心等待）...
    call npm install
    if errorlevel 1 (
        echo [错误] 依赖安装失败，请检查网络。
        goto end
    )
) else (
    echo [2/2] 依赖已就绪，启动开发服务器...
)

echo.
echo  前端地址 http://localhost:5173
echo  默认账号 admin / 123456
echo  按 Ctrl+C 停止
echo.

call npm run dev

:end
echo.
pause
