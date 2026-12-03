@echo off
REM ==========================================================================
REM Installe le kernel, construit le DSL Groovy puis genere le code Arduino
REM de chaque script scripts\Scenario*.groovy.
REM double-cliquer/run "generate-scenarios.bat" depuis embeddeds\groovy\GroovuinoML
REM Resultat : generated\<Scenario>\<Scenario>.ino
REM ==========================================================================
setlocal enabledelayedexpansion

REM Se placer dans le dossier du script (GroovuinoML), d'ou qu'on le lance
cd /d "%~dp0"

set JAR=target\dsl-groovy-1.0-jar-with-dependencies.jar

REM Le DSL utilise le kernel installe dans le depot Maven local : on le reinstalle
REM pour que les derniers changements du kernel soient pris en compte.
echo [1/3] Installation du kernel...
pushd ..\..\..\kernels\jvm
call mvn -q install -DskipTests
set BUILD_ERROR=%ERRORLEVEL%
popd
if not %BUILD_ERROR%==0 (
    echo ERREUR : la compilation du kernel a echoue, aucun .ino genere.
    pause
    exit /b 1
)

echo [2/3] Construction du DSL Groovy...
call mvn -q clean compile assembly:single
if not %ERRORLEVEL%==0 (
    echo ERREUR : la construction du DSL a echoue, aucun .ino genere.
    pause
    exit /b 1
)

REM Tous les scripts scripts\Scenario*.groovy : un nouveau scenario est pris automatiquement
echo [3/3] Generation des fichiers .ino...
for %%F in (scripts\Scenario*.groovy) do (
    set NAME=%%~nF
    if not exist generated\!NAME! mkdir generated\!NAME!
    java -jar %JAR% %%F > generated\!NAME!\!NAME!.ino
    set RUN_ERROR=!ERRORLEVEL!
    REM modele invalide : le validateur affiche ses erreurs et rien n'est ecrit (fichier vide)
    for %%I in (generated\!NAME!\!NAME!.ino) do set SIZE=%%~zI
    set OK=0
    if !RUN_ERROR!==0 if not !SIZE!==0 set OK=1
    if !OK!==1 (
        echo   OK      generated\!NAME!\!NAME!.ino
    ) else (
        echo   ERREUR  !NAME! : script invalide, voir les messages ci-dessus
        del generated\!NAME!\!NAME!.ino
    )
)

echo Termine.
pause
