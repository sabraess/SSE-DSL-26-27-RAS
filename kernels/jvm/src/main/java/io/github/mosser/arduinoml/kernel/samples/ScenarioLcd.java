package io.github.mosser.arduinoml.kernel.samples;

import io.github.mosser.arduinoml.kernel.App;
import io.github.mosser.arduinoml.kernel.behavioral.BrickStatusPart;
import io.github.mosser.arduinoml.kernel.behavioral.DisplayAction;
import io.github.mosser.arduinoml.kernel.behavioral.MessagePart;
import io.github.mosser.arduinoml.kernel.behavioral.SignalAction;
import io.github.mosser.arduinoml.kernel.behavioral.SignalCondition;
import io.github.mosser.arduinoml.kernel.behavioral.State;
import io.github.mosser.arduinoml.kernel.behavioral.TextPart;
import io.github.mosser.arduinoml.kernel.behavioral.Transition;
import io.github.mosser.arduinoml.kernel.generator.ToWiring;
import io.github.mosser.arduinoml.kernel.generator.Visitor;
import io.github.mosser.arduinoml.kernel.structural.BUS;
import io.github.mosser.arduinoml.kernel.structural.DigitalActuator;
import io.github.mosser.arduinoml.kernel.structural.LcdScreen;
import io.github.mosser.arduinoml.kernel.structural.SIGNAL;
import io.github.mosser.arduinoml.kernel.structural.Sensor;
import io.github.mosser.arduinoml.kernel.structural.DigitalSensor;
import io.github.mosser.arduinoml.kernel.validation.Validator;

import java.util.Arrays;
import java.util.List;

/**
 * Extension 1 - scénario d'acceptance :
 * la valeur d'un capteur est affichée sur l'écran LCD, comme spécifié dans le modèle.
 *
 * Comme le scénario 1 : la LED suit le bouton (appuyé = allumée, relâché = éteinte).
 * En plus, l'écran affiche en temps réel "button := HIGH" ou "button := LOW"
 * sur la ligne 0, et "ALARM" sur la ligne 1 quand la LED est allumée.
 *
 * Câblage : l'écran est sur BUS2 (D10-D13, A0-A3),
 * donc le bouton (D9) et la LED (D8) sont sur des broches de BUS1, libres.
 */
public class ScenarioLcd {

	public static void main(String[] args) {
		// Bricks
		Sensor button = new DigitalSensor();
		button.setName("button");
		button.setPin(9);

		DigitalActuator led = new DigitalActuator();
		led.setName("led");
		led.setPin(8);

		LcdScreen lcd = new LcdScreen();
		lcd.setName("lcd");
		lcd.setBus(BUS.BUS2);

		// States
		State off = new State();
		off.setName("off");

		State on = new State();
		on.setName("on");

		// Actions de off : LED éteinte + "button := <etat>" sur la ligne 0
		off.setActions(Arrays.asList(
				signal(led, SIGNAL.LOW),
				display(lcd, 0, text("button := "), status(button))));

		// Actions de on : LED allumée + "button := <etat>" sur la ligne 0 + "ALARM" sur la ligne 1
		on.setActions(Arrays.asList(
				signal(led, SIGNAL.HIGH),
				display(lcd, 0, text("button := "), status(button)),
				display(lcd, 1, text("ALARM"))));

		// Transitions (comme le scénario 1)
		off.setTransitions(Arrays.asList(transition(button, SIGNAL.HIGH, on)));
		on.setTransitions(Arrays.asList(transition(button, SIGNAL.LOW, off)));

		// L'App
		App app = new App();
		app.setName("lcdAlarm");
		app.setBricks(Arrays.asList(button, led, lcd));
		app.setStates(Arrays.asList(off, on));
		app.setInitial(off);

		// Validation puis génération du code Arduino
		List<String> errors = new Validator().validate(app);
		if (!errors.isEmpty()) {
			errors.forEach(System.err::println);
			return;
		}
		Visitor codeGenerator = new ToWiring();
		app.accept(codeGenerator);
		System.out.println(codeGenerator.getResult());
	}

	// Petites fonctions utilitaires pour alléger le modèle

	private static SignalAction signal(DigitalActuator actuator, SIGNAL value) {
		SignalAction action = new SignalAction();
		action.setActuator(actuator);
		action.setValue(value);
		return action;
	}

	private static TextPart text(String text) {
		TextPart part = new TextPart();
		part.setText(text);
		return part;
	}

	private static BrickStatusPart status(Sensor sensor) {
		BrickStatusPart part = new BrickStatusPart();
		part.setBrick(sensor);
		return part;
	}

	private static DisplayAction display(LcdScreen screen, int line, MessagePart... parts) {
		DisplayAction action = new DisplayAction();
		action.setScreen(screen);
		action.setLine(line);
		action.setParts(Arrays.asList(parts));
		return action;
	}

	private static Transition transition(Sensor sensor, SIGNAL value, State next) {
		SignalCondition condition = new SignalCondition();
		condition.setSensor(sensor);
		condition.setValue(value);
		Transition transition = new Transition();
		transition.setCondition(condition);
		transition.setNext(next);
		return transition;
	}
}