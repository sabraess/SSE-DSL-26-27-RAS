
@echo off
REM ==========================================================================
REM Compile le kernel puis genere le code Arduino de chaque scenario.
REM double-cliquer/run "generate-scenarios.bat" depuis kernels\jvm
REM Resultat : generated\<Scenario>\<Scenario>.ino
REM ==========================================================================
setlocal enabledelayedexpansion

REM Se placer dans le dossier du script (kernels\jvm), d'ou qu'on le lance
cd /d "%~dp0"

echo [1/2] Compilation du kernel...
if exist out rmdir /s /q out
dir /s /b src\main\java\*.java > sources.txt
javac -encoding UTF-8 -d out @sources.txt
set COMPILE_ERROR=%ERRORLEVEL%
del sources.txt
if not %COMPILE_ERROR%==0 (
    echo ERREUR : la compilation a echoue, aucun .ino genere.
    pause
    exit /b 1
)

echo [2/2] Generation des fichiers .ino...

REM Detection automatique des classes Scenario*.java
for /r src\main\java %%F in (Scenario*.java) do (
    set NAME=%%~nF

    REM Recuperation du package depuis le chemin du fichier
    set CLASS=%%~nF

    REM Generation du fichier Arduino
    if not exist generated\!NAME! mkdir generated\!NAME!

    java -cp out io.github.mosser.arduinoml.kernel.samples.!CLASS! > generated\!NAME!\!NAME!.ino
    set RUN_ERROR=!ERRORLEVEL!
    for %%I in (generated\!NAME!\!NAME!.ino) do set SIZE=%%~zI
    set OK=0
    if !RUN_ERROR!==0 if not !SIZE!==0 set OK=1
    if !OK!==1 (
        echo   OK      generated\!NAME!\!NAME!.ino
    ) else (
        echo   ERREUR  !NAME! : modele invalide, voir les messages ci-dessus
        del generated\!NAME!\!NAME!.ino
    )
)

echo Termine.
pause
