# Scénario 1 — Very simple alarm, en DSL externe (ANTLR) et interne (Groovy)

> Appuyer sur le bouton allume la LED et le buzzer. Relâcher le bouton les éteint.

Câblage (identique à `kernels/jvm/scenario1`) : bouton sur D9, LED sur D12, buzzer sur D11.

## Le modèle commun

Les deux DSL décrivent **exactement le même modèle** que `Scenario1.java` :

| Élément | Valeur |
|---|---|
| Briques | `button` (Sensor, 9), `led` (Actuator, 12), `buzzer` (Actuator, 11) |
| État `off` (initial) | `led ← LOW`, `buzzer ← LOW` ; si `button == HIGH` → `on` |
| État `on` | `led ← HIGH`, `buzzer ← HIGH` ; si `button == LOW` → `off` |

Le point clé du scénario 1 : la transition de retour se fait sur `LOW` (bouton **relâché**), pas sur un nouvel appui comme dans le scénario 3.

---

## 1. DSL externe — ANTLR

**Fichier :** `externals/antlr/src/main/resources/scenario1.arduinoml`

```
application verySimpleAlarm

# Déclaration des briques
sensor button: 9
actuator led: 12
actuator buzzer: 11

# Déclaration des états (-> marque l'état initial)
-> off {
    led <= LOW
    buzzer <= LOW
    button is HIGH => on
}

on {
    led <= HIGH
    buzzer <= HIGH
    button is LOW => off
}
```

**Comment ça marche :**
1. La grammaire `src/main/antlr4/.../grammar/Arduinoml.g4` définit la syntaxe :
   règles du *lexer* (tokens : `IDENTIFIER`, `PORT_NUMBER`, `SIGNAL`…) et règles du *parser*
   (`root : declaration bricks states EOF`, `state : initial? name '{' action+ transition '}'`…).
2. Au build Maven, le plugin ANTLR génère en Java un lexer, un parser et un *listener* (`ArduinomlBaseListener`).
3. `ModelBuilder.java` étend ce listener : pendant le parcours de l'arbre syntaxique, il crée les **objets du kernel Java**
   (`Sensor`, `Actuator`, `State`, `Transition` + `SignalCondition`, `App`) et résout les noms (`led`, `on`…).
4. `Main.java` enchaîne : lecture du fichier → lexer → parser → `ModelBuilder` → `App` → générateur `ToWiring` du kernel → code Arduino sur la sortie standard.

La grammaire fournie suffit pour ce scénario : **aucune modification n'a été nécessaire**.
Seul `Main.java` a été modifié : ses messages de log vont désormais sur `stderr`, pour que la sortie standard ne contienne que le code Arduino.

Limites de la grammaire actuelle (à garder en tête pour la suite) : `PORT_NUMBER` n'accepte que 1–9, 11 et 12 ;
`IDENTIFIER` exige au moins 2 lettres, sans chiffre ni `_` (`led1` est refusé) ; une seule transition par état, sur un seul capteur.

**Lancer :**
```bash
cd kernels/jvm && mvn install          # installe kernel-jvm dans ~/.m2
cd ../../externals/antlr
mvn clean package
mkdir -p generated/scenario1
mvn -q exec:java -Dexec.args="src/main/resources/scenario1.arduinoml" > generated/scenario1/scenario1.ino
```

Sous PowerShell (`>` écrit en UTF-16, que l'IDE Arduino refuse) :
```powershell
mkdir generated\scenario1 -Force
mvn -q exec:java "-Dexec.args=src/main/resources/scenario1.arduinoml" | Out-File -Encoding ascii generated\scenario1\scenario1.ino
```
Résultat : `externals/antlr/generated/scenario1/scenario1.ino`

---

## 2. DSL interne — Groovy (GroovuinoML)

**Fichier :** `embeddeds/groovy/GroovuinoML/scripts/Scenario1.groovy`

```groovy
sensor "button" pin 9
actuator "led" pin 12
actuator "buzzer" pin 11

state "off" means led becomes low and buzzer becomes low
state "on" means led becomes high and buzzer becomes high

initial off

from off to on when button becomes high
from on to off when button becomes low

export "VerySimpleAlarm"
```

**Comment ça marche :** c'est du Groovy valide. Les *command chains* de Groovy font que
`sensor "button" pin 9` est lu comme `sensor("button").pin(9)` :
- `sensor(String)` (dans `GroovuinoMLBasescript.groovy`) renvoie une Map `[pin: { n -> ... }]` ;
  `.pin(9)` appelle la closure, qui crée un `Sensor` du **kernel Java**.
- `GroovuinoMLModel.java` construit les objets du kernel (`Sensor`, `State`, `Transition` + `SignalCondition`, `App`…)
  et enregistre chaque nom dans le `Binding` : c'est pour ça qu'on peut écrire `led` ou `off` sans guillemets.
- `high` / `low` sont des variables du Binding qui valent `SIGNAL.HIGH` / `SIGNAL.LOW`.
- `and` est une closure récursive, d'où plusieurs actions par état.
- `export` appelle le générateur `ToWiring` **du kernel** → même code que `Scenario1.java`.

**Lancer :**
```bash
cd kernels/jvm && mvn install          # installe kernel-jvm dans ~/.m2
cd ../../embeddeds/groovy/GroovuinoML
mvn clean compile assembly:single
mkdir -p generated/scenario1
java -jar target/dsl-groovy-1.0-jar-with-dependencies.jar scripts/Scenario1.groovy > generated/scenario1/scenario1.ino
```

Sous PowerShell (`>` écrit en UTF-16, que l'IDE Arduino refuse) :
```powershell
mkdir generated\scenario1 -Force
java -jar target/dsl-groovy-1.0-jar-with-dependencies.jar scripts/Scenario1.groovy | Out-File -Encoding ascii generated\scenario1\scenario1.ino
```
Résultat : `embeddeds/groovy/GroovuinoML/generated/scenario1/scenario1.ino`

Ici, c'est la redirection de la commande qui crée le fichier : le programme se contente d'afficher le code (`export`), et le nom passé à `export` n'apparaît que dans le commentaire `// Application name:`.
Le `pom.xml` a été mis à jour : Groovy 2.3 + groovy-eclipse-compiler (2014) → Groovy 4.0 + gmavenplus,
car l'ancienne config ne fonctionne pas avec les JDK récents.

---

## Vérification

Les deux `.ino` générés ont la même logique que `kernels/jvm/scenario1/scenario1.ino`
(identiques ligne à ligne, à part le nom de l'application : ANTLR et Groovy construisent tous deux
des objets du kernel Java et utilisent le même générateur `ToWiring`).

## Pour le rapport (analyse critique)

| | ANTLR (externe) | Groovy (interne) |
|---|---|---|
| Syntaxe | libre, conçue pour le domaine | contrainte par Groovy (`means`, `becomes`, guillemets optionnels) |
| Erreurs | erreurs de syntaxe détectées par le parser (avec ligne/colonne) | à l'exécution, exceptions Groovy peu lisibles |
| Outillage | pas d'éditeur dédié (pas de coloration ni d'autocomplétion sans travail en plus) | celui de l'IDE Groovy, peu adapté |
| Réutilisation | réutilise le kernel Java et `ToWiring` (via `ModelBuilder`) | réutilise le kernel Java et `ToWiring` |
| Coût | grammaire + listener qui construit le modèle | quelques méthodes Groovy |
