# Scénario 3 : State-based alarm, en DSL externe (ANTLR) et interne (Groovy)

> Un appui sur le bouton allume la LED. L'appui suivant l'éteint.

Câblage : bouton sur D9, LED sur D12.

## Le modèle commun

Les deux DSL décrivent **exactement le même modèle** que `Scenario3.java` :

| Élément | Valeur |
|---|---|
| Briques | `button` (Sensor, 9), `led` (Actuator, 12) |
| État `off` (initial) | `led ← LOW` ; si `button` **vient d'être appuyé** → `on` |
| État `on` | `led ← HIGH` ; si `button` **vient d'être appuyé** → `off` |

Le point clé : la transition réagit à un **appui** (un *front* : le bouton passe de LOW à HIGH), pas à un **état** (le bouton vaut HIGH).
Avec `button is HIGH`, la condition reste vraie tant que le doigt est sur le bouton : la LED basculerait toutes les 200 ms (le debounce) et clignoterait.

Le kernel sait déjà représenter un front (`EdgeCondition` + `EDGE.RISING`). Il manquait seulement **un mot dans chaque DSL**, le même dans les deux : **`gets pressed`** / **`gets released`**.

| Syntaxe | Condition du kernel | Vraie… |
|---|---|---|
| `is HIGH` (ANTLR) / `becomes high` (Groovy) | `SignalCondition` | **tant que** le bouton est appuyé |
| `gets pressed` | `EdgeCondition(RISING)` | **au moment où** il est appuyé |
| `gets released` | `EdgeCondition(FALLING)` | **au moment où** il est relâché |

---

## 1. DSL externe : ANTLR

**Fichier :** `externals/antlr/src/main/resources/scenario3.arduinoml`

```
application stateBasedAlarm

sensor button: 9
actuator led: 12

-> off {
    led <= LOW
    button gets pressed => on
}

on {
    led <= HIGH
    button gets pressed => off
}
```

**Modifications :**

| Fichier | Changement |
|---|---|
| `Arduinoml.g4` | une alternative de plus dans `condition` : `trigger=IDENTIFIER 'gets' edge=('pressed' \| 'released')  # edgeCondition` |
| `ModelBuilder.java` | un cas de plus dans `buildCondition` : `EdgeConditionContext` → `EdgeCondition` (`pressed` → `RISING`, `released` → `FALLING`) |

C'est une alternative de `condition` comme les autres : elle se combine donc avec `and` / `or` / `not` / parenthèses sans rien ajouter.

**Lancer** (depuis `externals/antlr`) :
```powershell
mvn clean package
mkdir generated\scenario3 -Force
mvn -q exec:java "-Dexec.args=src/main/resources/scenario3.arduinoml" | Out-File -Encoding ascii generated\scenario3\scenario3.ino
```

---

## 2. DSL interne : Groovy (GroovuinoML)

**Fichier :** `embeddeds/groovy/GroovuinoML/scripts/Scenario3.groovy`

```groovy
sensor "button" pin 9
actuator "led" pin 12

state "off" means led becomes low
state "on" means led becomes high

initial off

from off to on when button gets pressed
from on to off when button gets pressed

export "StateBasedAlarm"
```

`from off to on when button gets pressed` est lu comme `from(off).to(on).when(button).gets(pressed)` : il suffit d'ajouter la clé `gets` à côté de `becomes` dans la Map renvoyée par `when`.

**Modifications** (`src/main/groovy/groovuinoml/dsl/`) :

| Fichier | Changement |
|---|---|
| `GroovuinoMLDSL.groovy` | les mots `pressed` (= `EDGE.RISING`) et `released` (= `EDGE.FALLING`) dans le Binding |
| `GroovuinoMLBasescript.groovy` | la clé `gets` dans `from…when` et dans `combinators` (donc `gets` marche aussi après `and` / `or`) |
| `GroovuinoMLModel.java` | `createEdgeCondition(sensor, edge)` et `createTransition(from, to, condition)` générique |

Pourquoi `gets` et pas `is pressed` : `is` existe déjà sur tous les objets Groovy (`a.is(b)` teste l'identité) et serait appelé à la place de notre mot.

**Lancer** (depuis `embeddeds/groovy/GroovuinoML`) :
```powershell
mvn clean compile assembly:single
mkdir generated\scenario3 -Force
java -jar target/dsl-groovy-1.0-jar-with-dependencies.jar scripts/Scenario3.groovy | Out-File -Encoding ascii generated\scenario3\scenario3.ino
```

---

## Prérequis et vérification

Avant tout : `cd kernels/jvm; mvn clean install`. Le kernel n'a pas été modifié pour ce scénario.

Les deux `.ino` sont identiques à celui de `Scenario3.java`, à part le nom de l'application. Le front se traduit par une comparaison avec la valeur du tour précédent :

```cpp
case off:
  digitalWrite(12,LOW);
  if (buttonState == HIGH && buttonPrev == LOW) currentState = on;    // vient d'être appuyé
case on:
  digitalWrite(12,HIGH);
  if (buttonState == HIGH && buttonPrev == LOW) currentState = off;
```

| Je fais | Attendu |
|---|---|
| J'appuie et je relâche | La LED s'allume et reste allumée |
| J'appuie à nouveau | La LED s'éteint |
| Je garde le doigt appuyé | **Un seul** changement, pas de clignotement |

## Pour le rapport (analyse critique)

| | ANTLR (externe) | Groovy (interne) |
|---|---|---|
| Coût de l'ajout | 1 alternative de grammaire + 1 cas dans `buildCondition` | 1 clé `gets` + 2 variables dans le Binding + 1 méthode |
| Mots réservés | `gets`, `pressed`, `released` ne peuvent plus nommer une brique ou un état | idem : `pressed` et `released` sont des variables du Binding |
| Contrainte du langage hôte | aucune | `is` est déjà pris par Groovy, d'où `gets` |

Piège à signaler (validation) : `b1 gets pressed and b2 gets pressed` est accepté mais ne se déclenche presque jamais, car il faudrait appuyer sur les deux boutons pendant le même tour de `loop()`.
