# Scénario 3 : State-based alarm, en DSL externe (ANTLR) et interne (Groovy)

> Appuyer une fois sur le bouton allume la LED. Appuyer à nouveau l'éteint.

Câblage : bouton sur D9, LED sur D12.

## Le modèle commun

Les deux DSL décrivent **exactement le même modèle** que `Scenario3.java` :

| Élément | Valeur |
|---|---|
| Briques | `button` (Sensor, 9), `led` (Actuator, 12) |
| État `off` (initial) | `led ← LOW` ; si `button` vient d'être **appuyé** (front montant) → `on` |
| État `on` | `led ← HIGH` ; si `button` vient d'être **appuyé** (front montant) → `off` |

Le point clé du scénario 3 : la transition réagit à un **appui** (un *front* : le bouton passe de LOW à HIGH), pas à un **état** (le bouton vaut HIGH).
Avec `becomes high`, la condition resterait vraie tant que le doigt est sur le bouton, et la LED basculerait toutes les 200 ms (le debounce) : elle clignoterait.
Le kernel sait déjà représenter un front (`EdgeCondition` + `EDGE.RISING`) ; il manquait seulement **un mot dans chaque DSL** pour l'écrire.
Le même mot est utilisé dans les deux langages : **`gets pressed`** / **`gets released`** (à côté de `is HIGH/LOW` en ANTLR, `becomes high/low` en Groovy).

---

## DSL externe : ANTLR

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
| `grammar/Arduinoml.g4` | nouvelle alternative de `condition` : `trigger=IDENTIFIER 'gets' edge=('pressed' \| 'released')  # edgeCondition` |
| `ModelBuilder.java` | dans `buildCondition`, le cas `EdgeConditionContext` crée une `EdgeCondition` (`pressed` → `RISING`, `released` → `FALLING`) |

Comme c'est une alternative de `condition`, elle se combine avec `and` / `or` / `not` / parenthèses sans rien ajouter.
`pressed` et `released` deviennent des mots réservés : on ne peut plus les utiliser comme nom de brique ou d'état.

**Lancer :**
```powershell
cd kernels\jvm
mvn install
cd ..\..\externals\antlr
mvn clean package
mkdir generated\scenario3 -Force
mvn -q exec:java "-Dexec.args=src/main/resources/scenario3.arduinoml" | Out-File -Encoding ascii generated\scenario3\scenario3.ino
```

---

## DSL interne : Groovy (GroovuinoML)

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

**Le nouveau vocabulaire :**

| Syntaxe | Condition créée dans le kernel | Vraie… |
|---|---|---|
| `button becomes high` / `low` | `SignalCondition(button, HIGH/LOW)` | **tant que** le bouton a cette valeur |
| `button gets pressed` | `EdgeCondition(button, RISING)` | **au moment où** le bouton est appuyé |
| `button gets released` | `EdgeCondition(button, FALLING)` | **au moment où** le bouton est relâché |

`gets` se combine aussi avec `and` / `or` : `when b1 gets pressed and b2 becomes high`.

Pourquoi `gets` et pas `is pressed` : `is` existe déjà sur tous les objets Groovy (`a.is(b)` teste l'identité), donc `button is pressed` appellerait cette méthode au lieu de la nôtre.

**Modifications du DSL** (`src/main/groovy/groovuinoml/dsl/`) :

| Fichier | Changement |
|---|---|
| `GroovuinoMLDSL.groovy` | ajoute les mots `pressed` (= `EDGE.RISING`) et `released` (= `EDGE.FALLING`) dans le Binding ; supprime l'import de `TimeUnit`, qui n'existe plus dans le nouveau kernel (le DSL ne compilait plus contre lui) |
| `GroovuinoMLBasescript.groovy` | ajoute la clé `gets` à côté de `becomes` (dans `from…when` et dans `combinators`) ; utilitaire `asEdge` |
| `GroovuinoMLModel.java` | `createEdgeCondition(sensor, edge)` ; `createTransition(from, to, condition)` générique, réutilisée par l'ancienne version |

Aucune modification du kernel ni du générateur : `ToWiring` sait déjà générer une `EdgeCondition`
(`buttonState == HIGH && buttonPrev == LOW`).

**Lancer :**
```powershell
cd kernels\jvm
mvn install
cd ..\..\embeddeds\groovy\GroovuinoML
mvn clean compile assembly:single
mkdir generated\scenario3 -Force
java -jar target\dsl-groovy-1.0-jar-with-dependencies.jar scripts\Scenario3.groovy | Out-File -Encoding ascii generated\scenario3\scenario3.ino
```

## Vérification

Les deux `generated/scenario3/scenario3.ino` (ANTLR et Groovy) sont identiques ligne à ligne à `kernels/jvm/scenario3/scenario3.ino`, à part le nom de l'application.
Les scénarios 1 et 2 génèrent toujours le même code qu'avant, dans les deux DSL.

Sur la carte : un appui = **un seul** changement d'état, même en gardant le doigt appuyé.

---

## Fiche : comprendre le DSL Groovy pour savoir où modifier

### 1. Les 4 fichiers et leur rôle

```
scripts/ScenarioX.groovy          ← ce qu'écrit l'utilisateur (le programme dans votre langage)
        │  exécuté par
GroovuinoML.java (main)           ← lit le fichier passé en argument
        │
GroovuinoMLDSL.groovy             ← prépare l'exécution : le Binding (variables connues : high, low, pressed…)
        │                            et la classe de base du script
GroovuinoMLBasescript.groovy      ← LE VOCABULAIRE : chaque mot du langage (sensor, state, from, when,
        │                            becomes, gets, and, export…) est une méthode ou une clé de Map ici
GroovuinoMLModel.java             ← construit les objets du kernel (Sensor, State, Transition, Condition…)
        │
kernel (kernels/jvm)              ← métamodèle + générateur ToWiring → code .ino
```

### 2. Comment Groovy lit une phrase

Groovy permet d'enchaîner des appels **sans points ni parenthèses** (*command chains*), en alternant `méthode argument` :

```
from off to on when button gets pressed
=  from(off).to(on).when(button).gets(pressed)
```

- `from(off)` est une **méthode** du Basescript ; elle renvoie une **Map** `[to: { … }]`.
- `.to(on)` : Groovy cherche `to` dans la Map, trouve une **closure** et l'appelle avec `on`. Elle renvoie une nouvelle Map `[when: …]`.
- Et ainsi de suite : chaque mot renvoie une Map qui propose **les mots qui peuvent venir ensuite**.

→ **La grammaire du DSL interne, c'est l'imbrication de ces Maps.** Pour savoir quels mots sont autorisés après `when button`, on regarde les clés de la Map renvoyée par `when` : `becomes` et `gets`.

D'où viennent `off`, `button`, `high`, `pressed` sans guillemets ? Ce sont des **variables du Binding** :
- `high`, `low`, `pressed`, `released` sont ajoutées au démarrage dans `GroovuinoMLDSL.groovy` ;
- `button`, `led`, `off`, `on` sont ajoutées par `GroovuinoMLModel.java` quand on les déclare (`binding.setVariable(name, …)`).

### 3. Ajouter un mot au langage : la recette

C'est exactement ce qui a été fait pour le scénario 3, et ce qu'il faudra refaire pour l'extension :

1. **Le kernel sait-il représenter l'idée ?** Chercher la classe dans `kernels/jvm/.../behavioral` (ici `EdgeCondition`). Si elle n'existe pas → l'ajouter au kernel **et** au générateur `ToWiring` d'abord.
2. **`GroovuinoMLModel.java`** : ajouter une méthode qui crée cet objet du kernel (`createEdgeCondition`).
3. **`GroovuinoMLBasescript.groovy`** : ajouter le mot à l'endroit de la phrase où il doit apparaître (la clé `gets` dans la Map renvoyée par `when`), qui appelle la méthode du Model.
4. **`GroovuinoMLDSL.groovy`** : si le mot a besoin de valeurs nouvelles (`pressed`, `released`), les mettre dans le Binding.
5. **Écrire un script** dans `scripts/`, générer le `.ino`, le comparer avec la version Java du kernel, tester sur la carte.

### 4. Pièges à connaître

- **Mots réservés / déjà pris** : éviter `is`, `in`, `as`, `if`… (mots-clés ou méthodes existantes de Groovy).
- **Nombre de mots** : une command chain doit alterner `mot argument`. Une phrase qui finit par un mot seul (`when button pressed`) est lue comme une *propriété*, pas comme un appel : rien ne se passe.
- **Encodage** : sous PowerShell, toujours `| Out-File -Encoding ascii`, jamais `>` (UTF-16, refusé par l'IDE Arduino).
- **Kernel installé** : après toute modification du kernel, refaire `mvn install` dans `kernels/jvm`, sinon le DSL compile contre l'ancienne version (c'est pour ça que l'import de `TimeUnit` passait encore chez vous).
