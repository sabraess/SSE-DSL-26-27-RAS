@echo off
REM ==========================================================================
REM Installe le kernel, construit le DSL ANTLR puis genere le code Arduino
REM de chaque fichier src\main\resources\scenario*.arduinoml.
REM double-cliquer/run "generate-scenarios.bat" depuis externals\antlr
REM Resultat : generated\<scenario>\<scenario>.ino
REM ==========================================================================
setlocal enabledelayedexpansion

REM Se placer dans le dossier du script (externals\antlr), d'ou qu'on le lance
cd /d "%~dp0"

REM Classes du DSL + kernel + runtime ANTLR (telecharge par Maven a l'etape 2)
set CP=target\classes;..\..\kernels\jvm\target\classes;%USERPROFILE%\.m2\repository\org\antlr\antlr4-runtime\4.7\antlr4-runtime-4.7.jar

REM Le DSL utilise le kernel installe dans le depot Maven local : on le reinstalle
REM pour que les derniers changements du kernel soient pris en compte.
echo [1/3] Installation du kernel...
pushd ..\..\kernels\jvm
call mvn -q install -DskipTests
set BUILD_ERROR=%ERRORLEVEL%
popd
if not %BUILD_ERROR%==0 (
    echo ERREUR : la compilation du kernel a echoue, aucun .ino genere.
    pause
    exit /b 1
)

echo [2/3] Construction du DSL ANTLR (grammaire + ModelBuilder)...
call mvn -q clean package -DskipTests
if not %ERRORLEVEL%==0 (
    echo ERREUR : la construction du DSL a echoue, aucun .ino genere.
    pause
    exit /b 1
)

REM Tous les fichiers scenario*.arduinoml : un nouveau scenario est pris automatiquement
echo [3/3] Generation des fichiers .ino...
for %%F in (src\main\resources\scenario*.arduinoml) do (
    set NAME=%%~nF
    if not exist generated\!NAME! mkdir generated\!NAME!
    REM les messages de log de Main vont sur stderr : seul le code Arduino est ecrit dans le .ino
    java -cp "%CP%" Main %%F > generated\!NAME!\!NAME!.ino
    set RUN_ERROR=!ERRORLEVEL!
    REM erreur de syntaxe : code de sortie non nul ; modele invalide : fichier vide
    for %%I in (generated\!NAME!\!NAME!.ino) do set SIZE=%%~zI
    set OK=0
    if !RUN_ERROR!==0 if not !SIZE!==0 set OK=1
    if !OK!==1 (
        echo   OK      generated\!NAME!\!NAME!.ino
    ) else (
        echo   ERREUR  !NAME! : fichier invalide, voir les messages ci-dessus
        del generated\!NAME!\!NAME!.ino
    )
)

echo Termine.
pause
