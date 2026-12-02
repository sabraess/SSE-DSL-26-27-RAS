@echo off
REM ==========================================================================
REM Compile le kernel puis genere le code Arduino de chaque scenario.
REM double-cliquer/run "generate-scenarios.bat" depuis kernels\jvm
REM Resultat : generated\<Scenario>\<Scenario>.ino
REM ==========================================================================
setlocal enabledelayedexpansion

REM Se placer dans le dossier du script (kernels\jvm), d'ou qu'on le lance
cd /d "%~dp0"

REM --- Liste des scenarios a generer : ajouter les nouveaux ici ---
set SCENARIOS=Scenario1 Scenario2 Scenario3 Scenario4 ScenarioLcdHello ScenarioLcd ScenarioFireAlarm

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
for %%S in (%SCENARIOS%) do (
    if not exist generated\%%S mkdir generated\%%S
    java -cp out io.github.mosser.arduinoml.kernel.samples.%%S > generated\%%S\%%S.ino
    if !ERRORLEVEL!==0 (
        echo   OK      generated\%%S\%%S.ino
    ) else (
        echo   ERREUR  %%S : modele invalide, voir les messages ci-dessus
        del generated\%%S\%%S.ino
    )
)

echo Termine.
pause
