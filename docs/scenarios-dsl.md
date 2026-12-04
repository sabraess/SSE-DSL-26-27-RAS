# Scénarios de base en DSL interne (Groovy) et externe (ANTLR)

Les quatre scénarios de base sont décrits dans deux DSL. Les deux construisent des objets du **kernel Java** et utilisent son générateur `ToWiring` : à part le nom de l'application, ils produisent le même `.ino` que les modèles Java de `kernels/jvm/src/main/java/.../kernel/samples/`.

| | Scénario | Comportement attendu | Câblage |
|---|---|---|---|
| 1 | Very simple alarm | Appuyer sur le bouton allume la LED et le buzzer, le relâcher les éteint. | bouton D9, LED D12, buzzer D11 |
| 2 | Dual-check alarm | Le buzzer sonne si et seulement si les 2 boutons sont appuyés en même temps ; relâcher au moins un bouton l'arrête. | `b1` D8, `b2` D9, buzzer D11 |
| 3 | State-based alarm | Appuyer sur le bouton allume la LED. Elle reste allumée tant qu'on ne rappuie pas sur le bouton. | bouton D9, LED D12 |
| 4 | Multi-state alarm | Appuyer lance le buzzer. Appuyer encore arrête le buzzer et allume la LED. Appuyer encore éteint la LED, et le système est prêt à refaire du bruit. Et ainsi de suite. | bouton D9, LED D12, buzzer D11 |

| | Groovy | ANTLR |
|---|---|---|
| Scripts | `embeddeds/groovy/GroovuinoML/scripts/Scenario1..4.groovy` | `externals/antlr/src/main/resources/scenario1..4.arduinoml` |
| Génération de tous les `.ino` | `embeddeds/groovy/GroovuinoML/generate-scenarios.bat` | `externals/antlr/generate-scenarios.bat` |
| Résultat | `generated/<Scenario>/<Scenario>.ino` | `generated/<scenario>/<scenario>.ino` |

---

## Générer les `.ino`

### Tous les scénarios : `generate-scenarios.bat`

Chaque DSL a son script. Double-cliquer dessus, ou le lancer depuis son dossier :

```powershell
cd embeddeds\groovy\GroovuinoML      # ou : cd externals\antlr
.\generate-scenarios.bat
```

Le script :
1. réinstalle le kernel (`mvn install` dans `kernels/jvm`), car le DSL utilise le kernel du dépôt Maven local ;
2. construit le DSL : le jar Groovy (`mvn clean compile assembly:single`), ou la grammaire et `ModelBuilder` pour ANTLR (`mvn clean package`) ;
3. génère un `.ino` par fichier de scénario dans `generated/` :
   - Groovy : chaque `scripts/Scenario*.groovy` ;
   - ANTLR : chaque `src/main/resources/scenario*.arduinoml`.

   Un nouveau fichier de scénario est pris automatiquement.

Un fichier invalide apparaît en `ERREUR`, et aucun `.ino` n'est écrit pour lui :
- erreur de modèle (par exemple deux briques sur la même broche) : le validateur affiche ses messages ;
- erreur de syntaxe ANTLR : le message indique la ligne et la colonne (`line 2:14 missing ':' at '9'`).

### Groovy : un seul scénario à la main

Depuis `embeddeds/groovy/GroovuinoML`, après avoir installé le kernel (`mvn install` dans `kernels/jvm`) :

```powershell
mvn clean compile assembly:single
mkdir generated\Scenario1 -Force
java -jar target\dsl-groovy-1.0-jar-with-dependencies.jar scripts\Scenario1.groovy | Out-File -Encoding ascii generated\Scenario1\Scenario1.ino
```

Sous PowerShell, ne pas utiliser `>` : il écrit en UTF-16 et l'IDE Arduino refuse le fichier (`stray '\377' in program`). Sous Git Bash ou cmd, `>` convient.

Le programme se contente d'afficher le code sur la sortie standard : c'est la redirection qui crée le fichier. Le nom passé à `export` n'apparaît que dans le commentaire `// Application name:`.

### ANTLR : un seul scénario à la main

Depuis `externals/antlr`, après avoir installé le kernel :

```powershell
mvn clean package
mkdir generated\scenario1 -Force
mvn -q exec:java "-Dexec.args=src/main/resources/scenario1.arduinoml" | Out-File -Encoding ascii generated\scenario1\scenario1.ino
```

Les messages de log de `Main.java` vont sur la sortie d'erreur : la sortie standard ne contient que le code Arduino.

### Téléverser sur la carte

Ouvrir le `.ino` dans l'IDE Arduino, choisir **Tools → Board → Arduino Uno** et le port, puis **Verify** et **Upload**.

---

## DSL interne : Groovy (GroovuinoML)

### Syntaxe

```groovy
sensor "button" pin 9                      // capteur digital
actuator "led" pin 12                      // actionneur digital

state "off" means led becomes low          // actions de l'état, enchaînées avec "and"
state "on" means led becomes high and buzzer becomes high

initial off

from off to on when button becomes high    // niveau : tant que le bouton est appuyé
from off to on when button is rising       // front montant : au moment de l'appui
from on to off when button is falling      // front descendant : au moment du relâchement

from off to on when b1 becomes high and b2 becomes high   // combinaisons : and / or
from on to off when b1 becomes low or b2 becomes low

export "NomDeLApplication"
```

| Scénario | Ce qu'il utilise |
|---|---|
| 1 | Conditions de niveau : `becomes high` vers `on`, `becomes low` vers `off` |
| 2 | `and` pour exiger les deux boutons ; deux transitions `on → off` (une par bouton) |
| 3 | `is rising` dans les deux sens : chaque appui inverse l'état, maintenir le bouton ne fait pas clignoter la LED |
| 4 | Trois états ; `is rising` sur chaque transition ; chaque état fixe les deux actionneurs |

### Comment ça marche

C'est du Groovy valide. Grâce aux *command chains*, une ligne est lue comme une suite d'appels qui alternent `méthode argument` :

```
sensor "button" pin 9                              →  sensor("button").pin(9)
from off to on when b1 is rising and b2 becomes high
  →  from(off).to(on).when(b1).is(rising).and(b2).becomes(high)
```

- `GroovuinoMLBasescript.groovy` définit les mots du DSL (`sensor`, `state`, `from`…). Chacun renvoie une Map de closures pour le mot suivant.
- `GroovuinoMLModel.java` crée les objets du kernel (`DigitalSensor`, `DigitalActuator`, `State`, `Transition`…) et enregistre chaque nom dans le `Binding` : on peut donc écrire `led` ou `off` sans guillemets.
- `high`, `low`, `rising` et `falling` sont des variables du `Binding` qui valent `SIGNAL.HIGH`, `SIGNAL.LOW`, `EDGE.RISING` et `EDGE.FALLING`.
- `SensorClause.groovy` traite la fin d'une condition sur un capteur (`becomes <signal>` ou `is <front>`) après `when`, `and` et `or`. Elle crée une `SignalCondition` ou une `EdgeCondition`, que `combineCondition` combine en `BinaryCondition`.
- `export` valide le modèle (`Validator` du kernel), puis appelle `ToWiring`.

Toujours `mot argument` : un mot seul comme `rises` casserait l'alternance et empêcherait d'enchaîner `and …` derrière. D'où `is rising`.

---

## DSL externe : ANTLR

### Syntaxe

```
application dualCheckAlarm

sensor b1: 8
sensor b2: 9
actuator buzzer: 11

-> off {                              # -> marque l'état initial
    buzzer <= LOW
    b1 is HIGH and b2 is HIGH => on
}

on {
    buzzer <= HIGH
    b1 is LOW or b2 is LOW => off
}
```

Conditions sur un capteur :
- niveau : `button is HIGH`, `button is LOW` ;
- front : `button is RISING` (le bouton vient d'être appuyé), `button is FALLING` (il vient d'être relâché).

Elles se combinent avec `and`, `or`, `not` et des parenthèses, avec la priorité parenthèses > `not` > `and` > `or`. Un état peut avoir plusieurs transitions.

| Scénario | Ce qu'il utilise |
|---|---|
| 1 | `button is HIGH` vers `on`, `button is LOW` vers `off` |
| 2 | `b1 is HIGH and b2 is HIGH` ; deux transitions `on → off` (une par bouton) |
| 3 | `button is RISING` dans les deux sens |
| 4 | Trois états ; `button is RISING` sur chaque transition ; chaque état fixe les deux actionneurs |

### Comment ça marche

1. La grammaire `src/main/antlr4/.../grammar/Arduinoml.g4` définit la syntaxe. Au build Maven, le plugin ANTLR en génère un lexer, un parser et un listener (`ArduinomlBaseListener`).
2. `ModelBuilder.java` étend ce listener : en parcourant l'arbre syntaxique, il crée les objets du kernel. La méthode récursive `buildCondition` transforme l'arbre d'une condition en `SignalCondition`, `EdgeCondition`, `BinaryCondition` et `NotCondition`. Les transitions sont résolues à la fin (`exitRoot`), une fois tous les états connus.
3. `Main.java` enchaîne : fichier → lexer → parser → `ModelBuilder` → validation → `ToWiring` → code Arduino sur la sortie standard.

Limites actuelles : `PORT_NUMBER` n'accepte que les broches 1 à 9, 11 et 12 ; un identifiant fait au moins 2 caractères et commence par une minuscule.

---

## Pour le rapport : analyse critique

| | Groovy (interne) | ANTLR (externe) |
|---|---|---|
| Syntaxe | contrainte par Groovy : alternance `mot argument`, mots imposés (`means`, `becomes`, `is`), guillemets optionnels | libre, conçue pour le domaine |
| Conditions | lues de gauche à droite, sans parenthèses : `a AND (b OR c)` est impossible | parenthèses et priorités (`not` > `and` > `or`) |
| Mots-clés | `and` a deux sens : enchaîner des actions (`means`) et combiner des conditions (`when`) | `and`, `or`, `not`, `is` deviennent réservés |
| Erreurs | à l'exécution, exceptions Groovy peu lisibles ; erreurs de modèle signalées par le validateur | erreurs de syntaxe avec ligne et colonne ; erreurs de modèle signalées par le validateur |
| Outillage | celui de l'IDE Groovy, plus le fichier `GroovuinoML.dsld` pour l'autocomplétion | pas d'éditeur dédié sans travail en plus |
| Coût d'un ajout | quelques méthodes Groovy (les fronts : `SensorClause` + 2 variables) | règles de grammaire + code dans `ModelBuilder` (les fronts : 1 alternative, 1 token, 1 cas dans `buildCondition`) |
| Réutilisation | kernel Java, `Validator` et `ToWiring` | kernel Java, `Validator` et `ToWiring` |
