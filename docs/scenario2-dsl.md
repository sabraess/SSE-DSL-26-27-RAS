# Scénario 2 : Dual-check alarm, en DSL interne (Groovy)

> Le buzzer sonne si et seulement si les deux boutons sont appuyés en même temps. Relâcher au moins un bouton arrête le son.

Câblage : bouton `b1` sur D8, bouton `b2` sur D9, buzzer sur D11.

## Le modèle commun

Le script décrit **exactement le même modèle** que `Scenario2.java` :

| Élément | Valeur |
|---|---|
| Briques | `b1` (Sensor, 8), `b2` (Sensor, 9), `buzzer` (Actuator, 11) |
| État `off` (initial) | `buzzer ← LOW` ; si `b1 == HIGH` **ET** `b2 == HIGH` → `on` |
| État `on` | `buzzer ← HIGH` ; si `b1 == LOW` → `off` ; si `b2 == LOW` → `off` (2 transitions) |

Le point clé du scénario 2 : une transition dépend de **deux capteurs à la fois**. Le kernel d'origine ne savait pas l'exprimer, d'où l'ajout de `Condition` / `BinaryCondition` et de plusieurs transitions par état.

---

## DSL interne : Groovy (GroovuinoML)

**Fichier :** `embeddeds/groovy/GroovuinoML/scripts/Scenario2.groovy`

```groovy
sensor "b1" pin 8
sensor "b2" pin 9
actuator "buzzer" pin 11

state "off" means buzzer becomes low
state "on" means buzzer becomes high

initial off

from off to on when b1 becomes high and b2 becomes high
from on to off when b1 becomes low
from on to off when b2 becomes low

export "DualCheckAlarm"
```

La sortie de `on` peut aussi s'écrire en une seule transition avec `or` :
```groovy
from on to off when b1 becomes low or b2 becomes low
```

**Comment ça marche :**
- `from off to on when b1 becomes high and b2 becomes high` est lu par Groovy comme
  `from(off).to(on).when(b1).becomes(high).and(b2).becomes(high)`.
- `becomes(high)` crée la `Transition` avec une `SignalCondition(b1, HIGH)` et renvoie une Map `[and: …, or: …]`.
- `and(b2).becomes(high)` remplace la condition de la transition par
  `BinaryCondition(AND, SignalCondition(b1, HIGH), SignalCondition(b2, HIGH))`.
- C'est récursif : `a … and b … and c …` donne `AND(AND(a, b), c)`.
- Deux lignes `from on to off …` ajoutent **deux** transitions à l'état `on` (`State` a une liste de transitions).

**Modifications du DSL** (`src/main/groovy/groovuinoml/dsl/`) :

| Fichier | Changement |
|---|---|
| `GroovuinoMLBasescript.groovy` | `becomes` renvoie `[and: …, or: …]` (méthode `combinators`, récursive) ; petits utilitaires `asState`, `asSensor`, `asSignal` pour accepter `"b1"` ou `b1` |
| `GroovuinoMLModel.java` | `createTransition` renvoie la `Transition` ; nouvelles méthodes `createSignalCondition` et `combineCondition` (crée la `BinaryCondition`) |

**Lancer :**
```bash
cd kernels/jvm && mvn install
cd ../../embeddeds/groovy/GroovuinoML
mvn clean compile assembly:single
mkdir -p generated/scenario2
java -jar target/dsl-groovy-1.0-jar-with-dependencies.jar scripts/Scenario2.groovy | Out-File -Encoding ascii generated\scenario2\scenario2.ino
```

Sous PowerShell :
```powershell
mkdir generated\scenario2 -Force
java -jar target/dsl-groovy-1.0-jar-with-dependencies.jar scripts/Scenario2.groovy | Out-File -Encoding ascii generated\scenario2\scenario2.ino
```
Résultat : `embeddeds/groovy/GroovuinoML/generated/scenario2/scenario2.ino`

---

## Vérification

Le `.ino` généré est identique ligne à ligne à celui de `Scenario2.java`, à part le nom de l'application, puisque c'est le même générateur `ToWiring`. Extrait :

```cpp
case off:
  digitalWrite(11,LOW);
  if ((b1State == HIGH && b2State == HIGH)) currentState = on;   // AND
case on:
  digitalWrite(11,HIGH);
  if (b1State == LOW) currentState = off;                        // transition 1
  else if (b2State == LOW) currentState = off;                   // transition 2
```

| Je fais | Attendu |
|---|---|
| Rien | Silence |
| J'appuie sur b1 seul | Silence |
| J'appuie aussi sur b2 | Le buzzer sonne |
| Je relâche b1 ou b2 | Silence |

## Pour le rapport (analyse critique)

- La syntaxe `when b1 becomes high and b2 becomes high` est proche de l'énoncé, mais **sans parenthèses** : `a and b or c` est lu de gauche à droite, `(a AND b) OR c`. Exprimer `a AND (b OR c)` est impossible dans ce DSL interne, alors qu'une grammaire externe pourrait l'autoriser.
- Le mot `and` sert à deux choses selon le contexte : enchaîner des **actions** dans `state … means …` et combiner des **conditions** dans `from … when …`. C'est naturel à lire, mais ça peut surprendre l'utilisateur.