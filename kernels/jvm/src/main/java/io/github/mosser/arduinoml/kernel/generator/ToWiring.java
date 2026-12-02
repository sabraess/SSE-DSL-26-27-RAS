package io.github.mosser.arduinoml.kernel.generator;

import io.github.mosser.arduinoml.kernel.App;
import io.github.mosser.arduinoml.kernel.behavioral.*;
import io.github.mosser.arduinoml.kernel.structural.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Visitor that generates Wiring (Arduino) code from an ArduinoML model.
 *
 * Le code est produit en 3 passes sur les briques :
 *   GLOBALS : variables globales
 *   SETUP   : contenu de setup()
 *   READ    : lecture des capteurs au début de loop()
 */
public class ToWiring extends Visitor<StringBuffer> {
	enum PASS {GLOBALS, SETUP, READ, LOOP}

	public ToWiring() {
		this.result = new StringBuffer();
	}

	private void w(String s) {
		result.append(String.format("%s", s));
	}

	@Override
	public void visit(App app) {
		context.put("pass", PASS.GLOBALS);
		w("// Wiring code generated from an ArduinoML model\n");
		w(String.format("// Application name: %s\n", app.getName()) + "\n");

		List<LcdScreen> screens = new ArrayList<>();
		for (Brick brick : app.getBricks()) {
			if (brick instanceof LcdScreen) {
				screens.add((LcdScreen) brick);
			}
		}
		context.put("screens", screens);
		if (!screens.isEmpty()) {
			w("#include <LiquidCrystal.h>\n\n");
			if (displaysAnalogValue(app)) {
				w("char lcdBuffer[5];                  // pour afficher une valeur analogique sur 4 caracteres\n\n");
			}
		}

		w("unsigned long debounce = 200;        // delai minimal entre deux changements d'etat\n");
		w("unsigned long lastDebounceTime = 0;\n");
		w("\nenum STATE {");
		String sep = "";
		for (State state : app.getStates()) {
			w(sep);
			state.accept(this);
			sep = ", ";
		}
		w("};\n");
		if (app.getInitial() != null) {
			w("STATE currentState = " + app.getInitial().getName() + ";\n");
		}
		for (Brick brick : app.getBricks()) {
			brick.accept(this);
		}

		context.put("pass", PASS.SETUP);
		w("\nvoid setup(){\n");
		for (Brick brick : app.getBricks()) {
			brick.accept(this);
		}
		w("}\n");

		w("\nvoid loop() {\n");
		context.put("pass", PASS.READ);
		for (Brick brick : app.getBricks()) {
			brick.accept(this);
		}

		context.put("pass", PASS.LOOP);
		w("\n\tswitch(currentState){\n");
		for (State state : app.getStates()) {
			state.accept(this);
		}
		w("\t}\n" +
				"}\n");
	}

	@Override
	public void visit(DigitalActuator actuator) {
		if (context.get("pass") == PASS.SETUP) {
			w(String.format("  pinMode(%d, OUTPUT); // %s [Actuator]\n", actuator.getPin(), actuator.getName()));
		}
	}

	@Override
	public void visit(LcdScreen screen) {
		if (context.get("pass") == PASS.GLOBALS) {
			// LiquidCrystal(rs, rw, enable, d4, d5, d6, d7) = pins du bus
			StringBuilder pins = new StringBuilder();
			for (Integer pin : screen.getBus().lcdPins()) {
				if (pins.length() > 0) pins.append(", ");
				pins.append(pin);
			}
			w(String.format("\nLiquidCrystal %s(%s); // %s [LcdScreen] sur %s\n",
					screen.getName(), pins, screen.getName(), screen.getBus()));
		}
		if (context.get("pass") == PASS.SETUP) {
			w(String.format("  %s.begin(%d, %d); // %s [LcdScreen]\n",
					screen.getName(), screen.getColumnSize(), screen.getRowSize(), screen.getName()));
		}
	}

	@Override
	public void visit(DigitalSensor sensor) {
		String n = sensor.getName();
		if (context.get("pass") == PASS.GLOBALS) {
			// valeur filtrée (sans rebond), valeur au tour précédent (pour les fronts)
			w(String.format("\nint %sState = LOW;\n", n));
			w(String.format("int %sPrev = LOW;\n", n));
			w(String.format("int %sRaw = LOW;\n", n));
			w(String.format("unsigned long %sLastChange = 0;\n", n));
		}
		if (context.get("pass") == PASS.SETUP) {
			w(String.format("  pinMode(%d, INPUT);  // %s [DigitalSensor]\n", sensor.getPin(), n));
		}
		if (context.get("pass") == PASS.READ) {
			// anti-rebond : on n'accepte une nouvelle valeur que si elle est stable depuis 50 ms
			w(String.format("\t// lecture de %s (anti-rebond)\n", n));
			w(String.format("\t%sPrev = %sState;\n", n, n));
			w(String.format("\tint %sRead = digitalRead(%d);\n", n, sensor.getPin()));
			w(String.format("\tif (%sRead != %sRaw) { %sRaw = %sRead; %sLastChange = millis(); }\n", n, n, n, n, n));
			w(String.format("\tif (millis() - %sLastChange > 50) { %sState = %sRaw; }\n", n, n, n));
		}
	}

	@Override
	public void visit(State state) {
		if (context.get("pass") == PASS.GLOBALS) {
			w(state.getName());
			return;
		}
		if (context.get("pass") == PASS.LOOP) {
			w("\t\tcase " + state.getName() + ":\n");
			for (Action action : state.getActions()) {
				action.accept(this);
			}
			if (!state.getTransitions().isEmpty()) {
				w("\t\t\tif (millis() - lastDebounceTime > debounce) {\n");
				String keyword = "if";
				for (Transition transition : state.getTransitions()) {
					w("\t\t\t\t" + keyword + " (");
					transition.accept(this);
					keyword = "} else if";
				}
				w("\t\t\t\t}\n");
				w("\t\t\t}\n");
			}
			w("\t\tbreak;\n");
		}
	}

	@Override
	public void visit(Transition transition) {
		transition.getCondition().accept(this);   // écrit l'expression booléenne
		w(") {\n");
		w("\t\t\t\t\tlastDebounceTime = millis();\n");
		// efface ecrans quand changement detat pour que seul le nouvel state y ecrive
		@SuppressWarnings("unchecked")
		List<LcdScreen> screens = (List<LcdScreen>) context.get("screens");
		for (LcdScreen screen : screens) {
			w("\t\t\t\t\t" + screen.getName() + ".clear();\n");
		}
		w("\t\t\t\t\tcurrentState = " + transition.getNext().getName() + ";\n");
	}

	@Override
	public void visit(SignalCondition condition) {
		// niveau : ex. buttonState == HIGH
		w(String.format("%sState == %s", condition.getSensor().getName(), condition.getValue()));
	}

	@Override
	public void visit(EdgeCondition condition) {
		// front : la valeur vient de changer entre le tour précédent et maintenant
		String n = condition.getSensor().getName();
		if (condition.getEdge() == EDGE.RISING) {
			w(String.format("(%sState == HIGH && %sPrev == LOW)", n, n));
		} else {
			w(String.format("(%sState == LOW && %sPrev == HIGH)", n, n));
		}
	}

	@Override
	public void visit(BinaryCondition condition) {
		// ex. (b1State == HIGH && b2State == HIGH)
		String op = condition.getOperator() == LogicalOperator.AND ? " && " : " || ";
		w("(");
		condition.getLeftCondition().accept(this);   // récursif : peut être composée
		w(op);
		condition.getRightCondition().accept(this);
		w(")");
	}

	@Override
	public void visit(NotCondition condition) {
		// ex. !(buttonState == HIGH)
		w("!(");
		condition.getCondition().accept(this);
		w(")");
	}

	@Override
	public void visit(SignalAction action) {
		w(String.format("\t\t\tdigitalWrite(%d,%s);\n", action.getActuator().getPin(), action.getValue()));
	}

	@Override
	public void visit(DisplayAction action) {
		LcdScreen screen = action.getScreen();
		context.put("screen", screen);
		w(String.format("\t\t\t%s.setCursor(0, %d);\n", screen.getName(), action.getLine()));
		for (MessagePart part : action.getParts()) {
			part.accept(this);
		}
		// complete la ligne avec des espaces pour effacer un ancien texte plus long
		int padding = screen.getColumnSize() - action.length();
		if (padding > 0) {
			w(String.format("\t\t\t%s.print(\"%" + padding + "s\");\n", screen.getName(), ""));
		}
	}

	@Override
	public void visit(TextPart part) {
		LcdScreen screen = (LcdScreen) context.get("screen");
		w(String.format("\t\t\t%s.print(\"%s\");\n", screen.getName(), part.getText()));
	}

	@Override
	public void visit(BrickStatusPart part) {
		LcdScreen screen = (LcdScreen) context.get("screen");
		DisplayableBrick brick = part.getBrick();
		if (brick instanceof AnalogSensor || brick instanceof AnalogActuator) {
			// analogique : un nombre (0..1023 ou 0..255) cadré sur 4 caractères
			w(String.format("\t\t\tsnprintf(lcdBuffer, sizeof(lcdBuffer), \"%%4d\", %sValue);\n", brick.getName()));
			w(String.format("\t\t\t%s.print(lcdBuffer);\n", screen.getName()));
			return;
		}
		// digital - capteur : valeur filtrée ; actionneur : dernière valeur écrite sur sa pin
		String value = (brick instanceof DigitalSensor)
				? brick.getName() + "State"
				: "digitalRead(" + brick.getPin() + ")";
		w(String.format("\t\t\t%s.print(%s == HIGH ? \"HIGH\" : \"LOW \");\n", screen.getName(), value));
	}

	// ------------------------------------------------------------------
	// Extension 2 : briques analogiques
	// ------------------------------------------------------------------

	/** Vrai si un message LCD affiche une brique analogique (il faut alors un buffer pour cadrer le nombre). */
	private boolean displaysAnalogValue(App app) {
		for (State state : app.getStates()) {
			for (Action action : state.getActions()) {
				if (!(action instanceof DisplayAction)) continue;
				for (MessagePart part : ((DisplayAction) action).getParts()) {
					if (part instanceof BrickStatusPart) {
						DisplayableBrick brick = ((BrickStatusPart) part).getBrick();
						if (brick instanceof AnalogSensor || brick instanceof AnalogActuator) return true;
					}
				}
			}
		}
		return false;
	}

	@Override
	public void visit(AnalogSensor sensor) {
		String n = sensor.getName();
		if (context.get("pass") == PASS.GLOBALS) {
			w(String.format("\nint %sValue = 0;   // %s [AnalogSensor] valeur brute 0..1023\n", n, n));
		}
		// pas de pinMode : A0..A5 sont des entrées par défaut
		if (context.get("pass") == PASS.READ) {
			w(String.format("\t%sValue = analogRead(%d);   // lecture de %s\n", n, sensor.getPin(), n));
		}
	}

	@Override
	public void visit(AnalogActuator actuator) {
		String n = actuator.getName();
		if (context.get("pass") == PASS.GLOBALS) {
			// dernière valeur écrite, pour pouvoir l'afficher sur l'écran
			w(String.format("\nint %sValue = 0;   // %s [AnalogActuator] derniere valeur 0..255\n", n, n));
		}
		if (context.get("pass") == PASS.SETUP) {
			w(String.format("  pinMode(%d, OUTPUT); // %s [AnalogActuator]\n", actuator.getPin(), n));
		}
	}

	@Override
	public void visit(ThresholdCondition condition) {
		// ex. (tempValue > 600)
		w(String.format("(%sValue %s %d)", condition.getSensor().getName(),
				condition.getComparator().getSymbol(), condition.getThreshold()));
	}

	@Override
	public void visit(AnalogAction action) {
		// ex. ledValue = 128; analogWrite(10, ledValue);
		String n = action.getActuator().getName();
		w(String.format("\t\t\t%sValue = ", n));
		action.getValue().accept(this);
		w(";\n");
		w(String.format("\t\t\tanalogWrite(%d, %sValue);\n", action.getActuator().getPin(), n));
	}

	@Override
	public void visit(ConstantValue value) {
		w(String.valueOf(value.getValue()));
	}

	@Override
	public void visit(SensorValue value) {
		// capteur 0..1023 -> actionneur 0..255
		w(String.format("map(%sValue, 0, %d, 0, %d)", value.getSensor().getName(),
				AnalogSensor.MAX_VALUE, AnalogActuator.MAX_VALUE));
	}

}