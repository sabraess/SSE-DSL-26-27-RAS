package io.github.mosser.arduinoml.kernel.samples;

import io.github.mosser.arduinoml.kernel.App;
import io.github.mosser.arduinoml.kernel.behavioral.*;
import io.github.mosser.arduinoml.kernel.generator.ToWiring;
import io.github.mosser.arduinoml.kernel.generator.Visitor;
import io.github.mosser.arduinoml.kernel.structural.*;

import io.github.mosser.arduinoml.kernel.validation.Validator;

import java.util.Arrays;
import java.util.List;

/**
 * Extension 2 - scénario d'acceptation (détection d'incendie) :
 * si la température dépasse le seuil, le buzzer sonne et la LED d'alarme est à fond ;
 * sinon la luminosité de la LED suit la température.
 * L'écran LCD (extension 1) affiche la valeur du capteur : les deux extensions se combinent.
 *
 * Câblage : capteur de température sur A4, buzzer sur D8,
 *           LED d'alarme sur D9 (PWM), écran LCD sur BUS2.
 *
 * Seuils en valeur brute, mesurés sur la carte avec le scénario complet : ~570 au repos.
 * Deux seuils (hystérésis) pour éviter que l'état bascule en boucle.
 */
public class ScenarioFireAlarm {

	static final int FIRE_THRESHOLD = 600;
	static final int CLEAR_THRESHOLD = 585;

	public static void main(String[] args) {
		// Briques
		AnalogSensor temp = new AnalogSensor();
		temp.setName("temp");
		temp.setPin(18);                      // A4

		DigitalActuator buzzer = new DigitalActuator();
		buzzer.setName("buzzer");
		buzzer.setPin(8);

		AnalogActuator alarmLed = new AnalogActuator();
		alarmLed.setName("alarmLed");
		alarmLed.setPin(9);                   // pin PWM

		LcdScreen lcd = new LcdScreen();
		lcd.setName("lcd");
		lcd.setBus(BUS.BUS2);

		// États
		State normal = new State(); normal.setName("normal");
		State fire = new State();   fire.setName("fire");

		// normal : buzzer éteint, LED proportionnelle à la température, "temp:  512" sur l'écran
		SignalAction buzzerOff = new SignalAction();
		buzzerOff.setActuator(buzzer);
		buzzerOff.setValue(SIGNAL.LOW);

		SensorValue followTemp = new SensorValue();
		followTemp.setSensor(temp);
		AnalogAction ledFollows = new AnalogAction();
		ledFollows.setActuator(alarmLed);
		ledFollows.setValue(followTemp);

		normal.setActions(Arrays.asList(buzzerOff, ledFollows, display(lcd, "temp: ", temp)));

		// fire : buzzer allumé, LED à fond, "FIRE!  612" sur l'écran
		SignalAction buzzerOn = new SignalAction();
		buzzerOn.setActuator(buzzer);
		buzzerOn.setValue(SIGNAL.HIGH);

		ConstantValue full = new ConstantValue();
		full.setValue(255);
		AnalogAction ledFull = new AnalogAction();
		ledFull.setActuator(alarmLed);
		ledFull.setValue(full);

		fire.setActions(Arrays.asList(buzzerOn, ledFull, display(lcd, "FIRE! ", temp)));

		// Transitions : temp > seuil -> fire ; temp <= seuil -> normal
		normal.setTransitions(Arrays.asList(transition(temp, Comparator.GT, FIRE_THRESHOLD, fire)));
		fire.setTransitions(Arrays.asList(transition(temp, Comparator.LT, CLEAR_THRESHOLD, normal)));

		App app = new App();
		app.setName("fireAlarm");
		app.setBricks(Arrays.asList(temp, buzzer, alarmLed, lcd));
		app.setStates(Arrays.asList(normal, fire));
		app.setInitial(normal);

		List<String> errors = new Validator().validate(app);
		if (!errors.isEmpty()) {
			errors.forEach(System.err::println);
			return;
		}

		Visitor codeGenerator = new ToWiring();
		app.accept(codeGenerator);
		System.out.println(codeGenerator.getResult());
	}

	private static Transition transition(AnalogSensor sensor, Comparator comparator, int threshold, State next) {
		ThresholdCondition condition = new ThresholdCondition();
		condition.setSensor(sensor);
		condition.setComparator(comparator);
		condition.setThreshold(threshold);
		Transition t = new Transition();
		t.setCondition(condition);
		t.setNext(next);
		return t;
	}

	private static DisplayAction display(LcdScreen lcd, String text, DisplayableBrick brick) {
		TextPart label = new TextPart();
		label.setText(text);
		BrickStatusPart value = new BrickStatusPart();
		value.setBrick(brick);
		DisplayAction action = new DisplayAction();
		action.setScreen(lcd);
		action.setLine(0);
		action.setParts(Arrays.asList(label, value));
		return action;
	}
}
