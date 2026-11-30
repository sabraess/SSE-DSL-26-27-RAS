# Scénario 1 — Very simple alarm, en DSL externe (Langium) et interne (Groovy)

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

## 1. DSL externe — Langium

**Fichier :** `externals/langium/demo/Scenario1.aml`

```
app VerySimpleAlarm initial state off {
	bricks
		Sensor button : 9
		Actuator led : 12
		Actuator buzzer : 11

	states
		off {
			led <= LOW
			buzzer <= LOW
			button is HIGH => on
		}
		on {
			led <= HIGH
			buzzer <= HIGH
			button is LOW => off
		}
}
```

**Comment ça marche :**
1. La grammaire `src/language-server/arduino-ml.langium` définit la syntaxe : `App` → `Brick*` + `State*` ; chaque `State` = `Action+` puis **une** `Transition`.
2. `langium generate` produit le parseur et les types TypeScript de l'AST (`src/language-server/generated/ast.ts`) — c'est la **syntaxe abstraite**.
3. Le CLI (`src/cli/index.ts`) parse le fichier `.aml`, puis `src/cli/generator.ts` parcourt l'AST et écrit le `.ino`.
4. Les références `[State:ID]`, `[Actuator:ID]` sont résolues par Langium : écrire `=> onn` donne une erreur dans l'éditeur.

La grammaire du prof suffit pour ce scénario : **aucune modification n'a été nécessaire**.

**Lancer :**
```bash
cd externals/langium/ArduinoML
npm install
npm run langium:generate
npm run build
node bin/cli generate ../demo/Scenario1.aml -d ../demo/generated/scenario1
```
Résultat : `externals/langium/demo/generated/scenario1/scenario1.ino`

Le dossier est créé automatiquement s'il n'existe pas. Le nom du fichier vient du fichier source (`Scenario1.aml`), mis en minuscules par `src/cli/generator.ts` :
```ts
const generatedFilePath = `${path.join(data.destination, data.name.toLowerCase())}.ino`;
```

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
(celui du Groovy est identique ligne à ligne, à part le nom de l'application, puisqu'il utilise le même générateur ;
celui de Langium diffère uniquement par l'indentation et `bool` au lieu de `boolean`).

## Pour le rapport (analyse critique)

| | Langium (externe) | Groovy (interne) |
|---|---|---|
| Syntaxe | libre, conçue pour le domaine | contrainte par Groovy (`means`, `becomes`, guillemets optionnels) |
| Erreurs | détectées dans l'éditeur, messages clairs | à l'exécution, exceptions Groovy peu lisibles |
| Outillage | coloration, autocomplétion, validation (LSP) | celui de l'IDE Groovy, peu adapté |
| Réutilisation | métamodèle et générateur réécrits en TypeScript | réutilise directement le kernel Java et `ToWiring` |
| Coût | grammaire + génération + build npm | quelques méthodes Groovy |