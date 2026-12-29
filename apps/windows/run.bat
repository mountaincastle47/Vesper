@echo off
setlocal
cd /d "%~dp0"

if not exist "libmpv-2.dll" (
    echo [Vesper] Fetching libmpv-2.dll and Anime4K shaders...
    powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\fetch-runtime.ps1"
    if errorlevel 1 exit /b 1
)

if not exist "..\..\node_modules" (
    if not exist "node_modules" (
        echo [Vesper] Installing frontend dependencies...
        call npm install
        if errorlevel 1 exit /b 1
    )
)

if not exist "src-tauri\target\release\vesper.exe" (
    echo [Vesper] Building Vesper for Windows...
    call npm run build
    if errorlevel 1 exit /b 1
    pushd src-tauri
    cargo build --release
    if errorlevel 1 (
        popd
        exit /b 1
    )
    popd
)

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\fetch-runtime.ps1" >nul
start "" "%~dp0src-tauri\target\release\vesper.exe" %*
