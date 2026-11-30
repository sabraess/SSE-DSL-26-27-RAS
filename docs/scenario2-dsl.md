# Scénario 2 : Dual-check alarm, en DSL externe (ANTLR) et interne (Groovy)

> Le buzzer sonne si et seulement si les deux boutons sont appuyés en même temps. Relâcher au moins un bouton arrête le son.

Câblage : bouton `b1` sur D8, bouton `b2` sur D9, buzzer sur D11.

## Le modèle commun

Les deux DSL décrivent **exactement le même modèle** que `Scenario2.java` :

| Élément | Valeur |
|---|---|
| Briques | `b1` (Sensor, 8), `b2` (Sensor, 9), `buzzer` (Actuator, 11) |
| État `off` (initial) | `buzzer ← LOW` ; si `b1 == HIGH` **ET** `b2 == HIGH` → `on` |
| État `on` | `buzzer ← HIGH` ; si `b1 == LOW` → `off` ; si `b2 == LOW` → `off` (2 transitions) |

Le point clé : une transition dépend de **deux capteurs à la fois**, et un état a **deux transitions**. D'où l'ajout au kernel de `Condition` / `BinaryCondition` et d'une liste de transitions par état.

---

## 1. DSL externe : ANTLR

**Fichier :** `externals/antlr/src/main/resources/scenario2.arduinoml`

```
application dualCheckAlarm

sensor b1: 8
sensor b2: 9
actuator buzzer: 11

-> off {
    buzzer <= LOW
    b1 is HIGH and b2 is HIGH => on
}

on {
    buzzer <= HIGH
    b1 is LOW => off
    b2 is LOW => off
}
```
Variante en une transition : `b1 is LOW or b2 is LOW => off`.

**Grammaire (`Arduinoml.g4`) : 3 modifications**

| Avant | Après | Pourquoi |
|---|---|---|
| `action+ transition` | `action+ transition*` | Plusieurs transitions par état |
| `transition : trigger 'is' value '=>' next` | `transition : condition '=>' next` | Conditions composées |
| `IDENTIFIER : LOWERCASE (LOWERCASE\|UPPERCASE)+` | `… (LOWERCASE\|UPPERCASE\|DIGIT)+` | Autoriser `b1`, `b2` |

```
condition   :   '(' condition ')'                           # parenCondition
            |   'not' condition                             # notCondition
            |   left=condition 'and' right=condition        # andCondition
            |   left=condition 'or'  right=condition        # orCondition
            |   trigger=IDENTIFIER 'is' value=SIGNAL        # signalCondition
            ;
```
Les alternatives écrites en premier sont prioritaires : parenthèses > `not` > `and` > `or`. Les labels `# …` génèrent une classe par alternative (`AndConditionContext`…). Bonus : `PORT_NUMBER` accepte les broches 1 à 13.

**`ModelBuilder.java`** : la méthode récursive `buildCondition` transforme l'arbre d'une condition en objets du kernel.

| Nœud de l'arbre | Objet du kernel |
|---|---|
| `b1 is HIGH` | `SignalCondition(b1, HIGH)` |
| `… and …` / `… or …` | `BinaryCondition(AND / OR, gauche, droite)` (appel récursif sur les 2 côtés) |
| `not …` | `NotCondition(…)` |
| `( … )` | la condition intérieure (les parenthèses ne servent qu'au parsing) |

Les transitions en attente sont stockées dans une **liste**, puis ajoutées à leur état à la fin (`exitRoot`), une fois tous les états connus.

**Lancer** (depuis `externals/antlr`) :
```powershell
mvn clean package
mkdir generated\scenario2 -Force
mvn -q exec:java "-Dexec.args=src/main/resources/scenario2.arduinoml" | Out-File -Encoding ascii generated\scenario2\scenario2.ino
```

---

## 2. DSL interne : Groovy (GroovuinoML)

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
Variante en une transition : `from on to off when b1 becomes low or b2 becomes low`.

**Comment ça marche :**
- La ligne `from off to on when b1 becomes high and b2 becomes high` est lue comme `from(off).to(on).when(b1).becomes(high).and(b2).becomes(high)`.
- `becomes(high)` crée la `Transition` avec une `SignalCondition(b1, HIGH)` et renvoie `[and: …, or: …]`.
- `and(b2).becomes(high)` remplace la condition par `BinaryCondition(AND, SignalCondition(b1, HIGH), SignalCondition(b2, HIGH))`.
- C'est récursif : `a … and b … and c …` donne `AND(AND(a, b), c)`.
- Deux lignes `from on to off …` ajoutent deux transitions à l'état `on`.

**Fichiers modifiés** (`src/main/groovy/groovuinoml/dsl/`) :

| Fichier | Changement |
|---|---|
| `GroovuinoMLBasescript.groovy` | `becomes` renvoie `[and: …, or: …]` (méthode récursive `combinators`) ; utilitaires `asState`, `asSensor`, `asSignal` |
| `GroovuinoMLModel.java` | `createTransition` renvoie la `Transition` ; nouvelles méthodes `createSignalCondition` et `combineCondition` |

**Lancer** (depuis `embeddeds/groovy/GroovuinoML`) :
```powershell
mvn clean compile assembly:single
mkdir generated\scenario2 -Force
java -jar target/dsl-groovy-1.0-jar-with-dependencies.jar scripts/Scenario2.groovy | Out-File -Encoding ascii generated\scenario2\scenario2.ino
```

---

## Prérequis et vérification

Avant tout : `cd kernels/jvm; mvn clean install` (à refaire après chaque modification du kernel).

Les deux `.ino` doivent être identiques à celui de `Scenario2.java`, à part le nom de l'application (même générateur `ToWiring`) :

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

| | ANTLR (externe) | Groovy (interne) |
|---|---|---|
| Conditions | parenthèses et priorités (`not` > `and` > `or`) | lues de gauche à droite, sans parenthèses : `a AND (b OR c)` est impossible |
| Mots-clés | `and`, `or`, `not`, `is` deviennent réservés | `and` a deux sens : enchaîner des actions (`means`) et combiner des conditions (`when`) |
| Coût de l'ajout | 3 règles de grammaire + `buildCondition` | une closure récursive + 2 méthodes |

À faire dans les deux DSL : un capteur inconnu dans une condition (`b3 is HIGH` sans `sensor b3`) n'est pas signalé clairement. Une étape de **validation** devra le détecter.