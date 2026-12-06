# ArduinoML : DSL interne (Groovy) et externe (ANTLR)

Projet de *Domain Specific Language*, par Sabra ESSALAH, Anaïs LACOUTURE et Rajaa TCHANI.

ArduinoML est un langage dédié qui permet de programmer une carte Arduino sans écrire de C++. On y décrit :
- les **briques** branchées sur la carte : capteurs, actionneurs, écran LCD ;
- le **comportement**, sous forme de machine à états.

Le code Arduino (`.ino`) est ensuite généré automatiquement. Les programmes visés utilisent le kit *Electronic Bricks*.

Le langage existe sous deux formes, qui construisent le même modèle :

1. un **DSL interne en Groovy** : un programme ArduinoML est un script Groovy valide ;
2. un **DSL externe avec ANTLR**, qui a sa propre grammaire.

Le projet part du [kernel ArduinoML de Sébastien Mosser](https://github.com/mosser/ArduinoML-kernel), qui fournit le méta-modèle et le générateur de code. Nous l'avons fait évoluer pour couvrir les quatre scénarios de base, puis deux extensions :

- **Extension 1, écran LCD** : afficher des messages, constants ou construits à partir de l'état des capteurs et des actionneurs.
- **Extension 2, briques analogiques** : capteurs et actionneurs analogiques, conditions sur un seuil, valeurs envoyées à un actionneur.

Le rapport décrit le modèle de domaine, la syntaxe (BNF des deux DSL), les choix d'implémentation et l'analyse critique. Le diagramme de classes est dans [docs/Diagramme de classe.png](docs/Diagramme%20de%20classe.png).

---

## Organisation du dépôt

```
kernels/jvm/                 kernel Java : méta-modèle, Validator, générateur ToWiring
  src/main/java/.../samples/   modèles Java de référence de chaque scénario
  generate-scenarios.bat       génère les .ino des modèles Java
embeddeds/groovy/GroovuinoML/  DSL interne (Groovy)
  scripts/                     Scenario1..4, ScenarioLcd, ScenarioFireAlarm (.groovy)
  generate-scenarios.bat
externals/antlr/               DSL externe (ANTLR)
  src/main/antlr4/.../Arduinoml.g4   grammaire
  src/main/resources/          scenario1..4, scenarioLcd, scenarioFireAlarm (.arduinoml)
  generate-scenarios.bat
docs/                          diagramme de classes, doc des scénarios, doc et exemples d'origine
```

Les deux DSL partagent le même kernel. Chacun ne fait que lire sa syntaxe et construire les objets du kernel. La suite est commune :

```
.groovy      --> Groovy --+
                          +--> kernel Java --> validation --> ToWiring --> .ino
.arduinoml   --> ANTLR  --+
```

Si la validation trouve des erreurs, elles sont toutes affichées et aucun `.ino` n'est produit. Une extension ajoutée au kernel (classes, règles de validation, code généré) profite donc aux deux DSL : il ne reste à écrire que la syntaxe de chacun.

---

## Générer les `.ino`

**Prérequis :** Java 8 ou plus récent, et Maven. Les commandes ci-dessous sont pour Windows.

### Tous les scénarios d'un coup

Chaque dossier a son script. Double-cliquer dessus, ou le lancer depuis son dossier :

| | Script | Résultat |
|---|---|---|
| Kernel (modèles Java) | `kernels\jvm\generate-scenarios.bat` | `kernels/jvm/generated/<Scenario>/<Scenario>.ino` |
| DSL Groovy | `embeddeds\groovy\GroovuinoML\generate-scenarios.bat` | `embeddeds/groovy/GroovuinoML/generated/<Scenario>/<Scenario>.ino` |
| DSL ANTLR | `externals\antlr\generate-scenarios.bat` | `externals/antlr/generated/<scenario>/<scenario>.ino` |

Les scripts des deux DSL réinstallent d'abord le kernel dans le dépôt Maven local, puis construisent le DSL. Ils génèrent ensuite un `.ino` par fichier de scénario : tout nouveau fichier `Scenario*.groovy` ou `scenario*.arduinoml` est pris automatiquement. Un fichier invalide apparaît en `ERREUR`, avec les messages du parser ou du validateur, et aucun `.ino` n'est écrit pour lui.

### Un seul scénario, à la main

Installer d'abord le kernel :

```powershell
cd kernels\jvm
mvn install
```

**Groovy**, depuis `embeddeds\groovy\GroovuinoML` :

```powershell
mvn clean compile assembly:single
java -jar target\dsl-groovy-1.0-jar-with-dependencies.jar scripts\ScenarioLcd.groovy | Out-File -Encoding ascii ScenarioLcd.ino
```

`mvn package` ne suffit pas : seul `assembly:single` produit le jar.

**ANTLR**, depuis `externals\antlr` :

```powershell
mvn clean package
mvn -q exec:java "-Dexec.args=src/main/resources/scenarioLcd.arduinoml" | Out-File -Encoding ascii scenarioLcd.ino
```

Sous PowerShell, ne pas rediriger avec `>`, qui écrit en UTF-16 : l'IDE Arduino refuse alors le fichier. Ne pas ajouter non plus `2>&1`, qui mettrait les messages de Java dans le `.ino`. Sous cmd ou Git Bash, `> fichier.ino` convient.

### Téléverser sur la carte

Ouvrir le `.ino` dans l'IDE Arduino, choisir **Tools → Board → Arduino Uno** et le port, puis **Verify** et **Upload**.

---

## Scénarios

Chaque scénario est écrit trois fois : en Groovy, en ANTLR, et en modèle Java de référence. Pour un même scénario, les trois génèrent le même code Arduino (seul le nom de l'application peut changer). Tous ont été testés sur la carte.

| Scénario | Comportement | Câblage |
|---|---|---|
| 1. Very simple alarm | Le bouton appuyé allume la LED et le buzzer, relâché il les éteint. | bouton D9, LED D12, buzzer D11 |
| 2. Dual-check alarm | Le buzzer sonne si et seulement si les 2 boutons sont appuyés. | `b1` D8, `b2` D9, buzzer D11 |
| 3. State-based alarm | Chaque appui allume ou éteint la LED. | bouton D9, LED D12 |
| 4. Multi-state alarm | Appui 1 : buzzer ; appui 2 : LED ; appui 3 : tout éteint ; et ainsi de suite. | bouton D9, LED D12, buzzer D11 |
| Extension 1 : `ScenarioLcd` | Au démarrage, l'écran affiche « Hi !! :) ». Dès le premier appui, il affiche l'état du bouton (ligne 0) et de la LED (ligne 1). La LED suit le bouton. | écran BUS2, bouton D9, LED D8 |
| Extension 2 : `ScenarioFireAlarm` | Détection d'incendie. Au-dessus du seuil, le buzzer sonne et la LED d'alarme s'allume à fond. En dessous, la luminosité de la LED suit la température. L'écran affiche la valeur mesurée. | capteur A4, buzzer D8, LED D9 (PWM), écran BUS2 |

Le BUS2 de l'écran occupe D10 à D13 et A0 à A3 : c'est pourquoi les autres briques sont sur D8, D9 et A4 dans les scénarios d'extension.

Les seuils de l'alarme incendie sont des **valeurs brutes** lues par `analogRead` (0 à 1023), et non des degrés. Ils ont été calibrés sur la carte, scénario complet branché : environ 570 au repos. L'alarme se déclenche au-dessus de 600 et s'arrête en dessous de 585 : deux seuils évitent que l'état bascule en boucle.

---

## Aperçu des deux syntaxes

Le scénario d'alarme incendie combine les deux extensions.

**ANTLR** ([scenarioFireAlarm.arduinoml](externals/antlr/src/main/resources/scenarioFireAlarm.arduinoml))

```
application fireAlarm

analog sensor temp: A4
actuator buzzer: 8
analog actuator alarmLed: 9
screen lcd: BUS2

-> normal {
    buzzer <= LOW
    alarmLed <= temp
    lcd[0] <= "temp: " + temp
    temp > 600 => fire
}

fire {
    buzzer <= HIGH
    alarmLed <= 255
    lcd[0] <= "FIRE! " + temp
    temp < 585 => normal
}
```

**Groovy** ([ScenarioFireAlarm.groovy](embeddeds/groovy/GroovuinoML/scripts/ScenarioFireAlarm.groovy))

```groovy
analogSensor "temp" pin A4
actuator "buzzer" pin 8
analogActuator "alarmLed" pin 9
screen "lcd" onBus 2

state "normal" means buzzer becomes low and alarmLed becomes temp and lcd displays "temp: ", temp onLine 0
state "fire" means buzzer becomes high and alarmLed becomes 255 and lcd displays "FIRE! ", temp onLine 0

initial normal

from normal to fire when temp above 600
from fire to normal when temp below 585

export "fireAlarm"
```

| Concept | ANTLR | Groovy |
|---|---|---|
| Condition de niveau | `button is HIGH` | `button becomes high` |
| Front (au moment de l'appui) | `button is RISING` | `button is rising` |
| Combinaison | `and`, `or`, `not`, parenthèses | `and`, `or`, lus de gauche à droite |
| Seuil analogique | `temp > 600` (`<`, `<=`, `>`, `>=`, `==`) | `temp above 600` (`below`, `atLeast`, `atMost`) |
| Action numérique / analogique | `led <= HIGH`, `alarmLed <= 255`, `alarmLed <= temp` | `led becomes high`, `alarmLed becomes 255`, `alarmLed becomes temp` |
| Affichage | `lcd[1] <= "led := " + led` | `lcd displays "led := ", led onLine 1` |

Les différences de syntaxe viennent du langage hôte Groovy :
- `temp > 600` y serait évalué comme une vraie comparaison, d'où `above` et `below` ;
- `not` et les parenthèses ne peuvent pas s'enchaîner dans une phrase.

La syntaxe des scénarios de base est détaillée dans [docs/scenarios-dsl.md](docs/scenarios-dsl.md). La syntaxe complète, extensions comprises (BNF des deux DSL), est dans le rapport.

---

## Validation

Les modèles impossibles à exécuter sur la carte sont refusés avant la génération. Par exemple :

| Erreur | Message |
|---|---|
| Deux briques sur la même broche (bus de l'écran compris) | `La broche 11 est utilisee a la fois par 'buzzer' et par 'lcd'` |
| Message trop long pour l'écran | `Etat 'off' : le message fait 38 caracteres, l'ecran 'lcd' n'en affiche que 16` |
| Ligne inexistante | `Etat 'on' : la ligne 2 n'existe pas sur l'ecran 'lcd' (lignes 0 a 1)` |
| Capteur analogique hors A1 à A5 | `Le capteur analogique 'temp' est sur la broche 7 : il doit etre sur A1..A5 (15..19)` |
| Actionneur analogique hors broche PWM | `... il doit etre sur une broche PWM [3, 5, 6, 9, 10, 11]` |
| Valeur ou seuil hors plage | `la valeur 300 envoyee a 'led' doit etre entre 0 et 255` |
| Brique non déclarée (ANTLR) | `Capteur 'ghost' utilise mais non declare` |
| Erreur de syntaxe (ANTLR) | `line 4:0 mismatched input 'sensore' expecting {'sensor', 'actuator', 'screen', 'analog'}` |

---

## Origine du projet et références

Ce dépôt part de [mosser/ArduinoML-kernel](https://github.com/mosser/ArduinoML-kernel), le « zoo » d'implémentations d'ArduinoML créé par Sébastien Mosser (version 1.0) et ses contributeurs. Ce dépôt sert de support au cours *DSL Engineering* de Polytech Nice. Nous en avons gardé le kernel Java et les squelettes des DSL Groovy et ANTLR, sous licence LGPL v3 (voir [LICENSE](LICENSE)). Les autres implémentations du zoo ont été retirées.

Les passages suivants sont repris tels quels du README d'origine.

### Domain Description

ArduinoML is an example of a _Domain Specific Language_ (DSL), designed to model simple application executed on top of Arduino boards. It is specific to this class of applications, _i.e._, allowing anyone to model simple pieces of software that bind sensors to actuators.

For example, let’s consider the following scenario: _“As a user, considering a button and a LED, I want to switch on the LED after pushing the button. Pushing the button again will switch it off, and so on”_. The essence of ArduinoML is to support the definition of such an application.

![](docs/platform_small.png)

### Repository Organization

  * `docs` contains the documentation that exists on ArduinoML (basically a description of the kernel)
  * `kernels` contains models and implementations of the abstract syntax of the language.
  * `embeddeds` defines several alternative implementations of ArduinoML, embedded in host languages
  * `externals` defines several alternative implementations of ArduinoML, as external languages.

Dans ce dépôt, `embeddeds` ne contient plus que le DSL Groovy et `externals` que le DSL ANTLR (voir [Organisation du dépôt](#organisation-du-dépôt)).

### References

  * [2014] Sébastien Mosser, Philippe Collet, Mireille Blay-Fornarino. _“Exploiting the Internet of Things to Teach Domain-Specific Languages and Modeling”_ in Proceedings of the 10th Educators' Symposium @ MODELS 2014 (EduSymp'14), ACM, IEEE, pages 1-10, Springer LNCS, Valencia, Spain, 29 september 2014
    * [Article](http://www.i3s.unice.fr/~mosser/_media/research/edusymp14.pdf), [Slides](http://www.i3s.unice.fr/~mosser/_media/research/edusymp14_slides.pdf)
