@echo off
setlocal enabledelayedexpansion

echo Iniciando build do MVP Schulz Calibracao...

set "BUILD_DIR=build_mvp"
set "CLASSES_DIR=%BUILD_DIR%\classes"
set "DIST_DIR=dist_executavel"
set "DIST_LIB=%DIST_DIR%\lib"
set "JAR_NAME=Schulz_Calibracao.jar"
set "EXE_NAME=Schulz_Calibracao"
set "MAIN_CLASS=GeradorCertificadoSchulz"

where javac >nul 2>nul
if %errorlevel% neq 0 (
    echo [ERRO] Compilador javac nao encontrado no PATH.
    pause
    exit /b 1
)

set "CP_LIBS="
set "MANIFEST_CP="
for %%F in (lib\*.jar) do (
    if defined CP_LIBS (
        set "CP_LIBS=!CP_LIBS!;%%F"
        set "MANIFEST_CP=!MANIFEST_CP! lib/%%~nxF"
    ) else (
        set "CP_LIBS=%%F"
        set "MANIFEST_CP=lib/%%~nxF"
    )
)

if not defined CP_LIBS (
    echo [ERRO] Nenhum arquivo .jar encontrado na pasta lib.
    pause
    exit /b 1
)

echo [1/4] Bibliotecas encontradas em lib: !CP_LIBS!

if exist "%BUILD_DIR%" rmdir /s /q "%BUILD_DIR%"
if exist "%DIST_DIR%" rmdir /s /q "%DIST_DIR%"
mkdir "%CLASSES_DIR%"
mkdir "%DIST_LIB%"

echo [2/4] Compilando classes Java...
javac -encoding UTF-8 -cp "!CP_LIBS!" -d "%CLASSES_DIR%" 04_classes.java 07_gerador_certificado.java
if %errorlevel% neq 0 (
    echo [ERRO] Falha na compilacao Java.
    pause
    exit /b 1
)

echo [3/4] Gerando %JAR_NAME% e copiando dependencias...
copy /y "lib\*.jar" "%DIST_LIB%\" >nul

(
    echo Manifest-Version: 1.0
    echo Main-Class: %MAIN_CLASS%
    echo Class-Path: !MANIFEST_CP!
) > "%BUILD_DIR%\manifest.mf"

jar cfm "%DIST_DIR%\%JAR_NAME%" "%BUILD_DIR%\manifest.mf" -C "%CLASSES_DIR%" .
if %errorlevel% neq 0 (
    echo [ERRO] Falha ao empacotar o JAR.
    pause
    exit /b 1
)

if exist "03_banco.sql" copy /y "03_banco.sql" "%DIST_DIR%\03_banco.sql" >nul

echo [4/4] Criando lancador Windows...
(
    echo Set WshShell = CreateObject^("WScript.Shell"^)
    echo WshShell.CurrentDirectory = CreateObject^("Scripting.FileSystemObject"^).GetParentFolderName^(WScript.ScriptFullName^)
    echo WshShell.Run "javaw -jar %JAR_NAME%", 0, False
) > "%DIST_DIR%\Iniciar_Schulz_Calibracao.vbs"

where jpackage >nul 2>nul
if %errorlevel% equ 0 (
    jpackage --type app-image --input "%DIST_DIR%" --dest "%DIST_DIR%" --name "%EXE_NAME%" --main-jar "%JAR_NAME%" --main-class "%MAIN_CLASS%" --app-version "1.0.0" --vendor "Schulz S.A."
)

if exist "%BUILD_DIR%" rmdir /s /q "%BUILD_DIR%"

echo BUILD CONCLUIDO COM SUCESSO! Pasta gerada: %DIST_DIR%
pause