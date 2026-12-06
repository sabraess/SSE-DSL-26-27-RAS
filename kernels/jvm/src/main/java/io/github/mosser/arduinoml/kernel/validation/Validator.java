package io.github.mosser.arduinoml.kernel.validation;

import io.github.mosser.arduinoml.kernel.App;
import io.github.mosser.arduinoml.kernel.behavioral.Action;
import io.github.mosser.arduinoml.kernel.behavioral.AnalogAction;
import io.github.mosser.arduinoml.kernel.behavioral.ConstantValue;
import io.github.mosser.arduinoml.kernel.behavioral.Condition;
import io.github.mosser.arduinoml.kernel.behavioral.BinaryCondition;
import io.github.mosser.arduinoml.kernel.behavioral.NotCondition;
import io.github.mosser.arduinoml.kernel.behavioral.SensorValue;
import io.github.mosser.arduinoml.kernel.behavioral.ThresholdCondition;
import io.github.mosser.arduinoml.kernel.behavioral.Transition;
import io.github.mosser.arduinoml.kernel.behavioral.DisplayAction;
import io.github.mosser.arduinoml.kernel.behavioral.MessagePart;
import io.github.mosser.arduinoml.kernel.behavioral.State;
import io.github.mosser.arduinoml.kernel.behavioral.TextPart;
import io.github.mosser.arduinoml.kernel.structural.AnalogActuator;
import io.github.mosser.arduinoml.kernel.structural.AnalogSensor;
import io.github.mosser.arduinoml.kernel.structural.Brick;
import io.github.mosser.arduinoml.kernel.structural.LcdScreen;
import io.github.mosser.arduinoml.kernel.structural.DisplayableBrick;
import io.github.mosser.arduinoml.kernel.behavioral.BrickStatusPart;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * Vérifie un modèle ArduinoML AVANT la génération de code.
 * Collecte toutes les erreurs (au lieu de s'arrêter à la première).
 *
 * Utilisation :
 *   List<String> errors = new Validator().validate(app);
 *   if (!errors.isEmpty()) { afficher les erreurs ; ne pas générer de code }
 */
public class Validator {

	private final List<String> errors = new ArrayList<>();

	public List<String> validate(App app) {
		errors.clear();
		checkPins(app);
		for (State state : app.getStates()) {
			for (Action action : state.getActions()) {
				if (action instanceof DisplayAction) {
					checkDisplay(app, state, (DisplayAction) action);
				}
				if (action instanceof AnalogAction) {
					checkAnalogAction(app, state, (AnalogAction) action);
				}
			}
			for (Transition transition : state.getTransitions()) {
				checkThresholds(app, state, transition.getCondition());
			}
		}
		checkAnalogPins(app);
		checkReachableStates(app);

        if (app.getInitial() == null) {
            errors.add("Aucun etat initial declare");
        }

        Map<String, Boolean> seen = new HashMap<>();
        for (Brick b : app.getBricks()) {
            if (seen.put(b.getName(), true) != null) {
                errors.add("Le nom '" + b.getName() + "' est utilise plusieurs fois");
            }
        }
        
		return errors;
	}

	/** Une broche ne peut être utilisée que par une seule brique (bus de l'écran compris). */
	private void checkPins(App app) {
		Map<Integer, Brick> owners = new HashMap<>();
		for (Brick brick : app.getBricks()) {
			if (brick instanceof LcdScreen && ((LcdScreen) brick).getBus() == null) {
				errors.add("L'ecran '" + brick.getName() + "' n'est branche sur aucun bus");
				continue;
			}
			for (Integer pin : brick.usedPins()) {
				Brick other = owners.get(pin);
				if (other != null) {
					errors.add("La broche " + pin + " est utilisee a la fois par '"
							+ other.getName() + "' et par '" + brick.getName() + "'");
				} else {
					owners.put(pin, brick);
				}
			}
		}
	}

	// ------------------------------------------------------------------
	// Extension 2 : briques analogiques
	// ------------------------------------------------------------------

	/** Entrees analogiques du shield : A1..A5 (15..19) */
	private static final List<Integer> ANALOG_INPUT_PINS = Arrays.asList(15, 16, 17, 18, 19);
	/** Pins PWM de l'Arduino Uno : seules capables de produire une valeur 0..255 */
	private static final List<Integer> PWM_PINS = Arrays.asList(3, 5, 6, 9, 10, 11);

	/** Un capteur analogique doit être sur A1..A5, un actionneur analogique sur une pin PWM. */
	private void checkAnalogPins(App app) {
		for (Brick brick : app.getBricks()) {
			if (brick instanceof AnalogSensor && !ANALOG_INPUT_PINS.contains(((AnalogSensor) brick).getPin())) {
				errors.add("Le capteur analogique '" + brick.getName() + "' est sur la broche "
						+ ((AnalogSensor) brick).getPin() + " : il doit etre sur A1..A5 (15..19)");
			}
			if (brick instanceof AnalogActuator && !PWM_PINS.contains(((AnalogActuator) brick).getPin())) {
				errors.add("L'actionneur analogique '" + brick.getName() + "' est sur la broche "
						+ ((AnalogActuator) brick).getPin() + " : il doit etre sur une broche PWM " + PWM_PINS);
			}
		}
	}

	/** La brique référencée doit exister et être déclarée dans l'App, sinon le .ino ne compile pas. */
	private boolean checkDeclared(App app, String where, Brick brick, String role) {
		if (brick == null) {
			errors.add(where + role + " manquant");
			return false;
		}
		if (!app.getBricks().contains(brick)) {
			errors.add(where + role + " '" + brick.getName() + "' n'est pas declare dans les briques");
			return false;
		}
		return true;
	}

	/**
	 * Actionneur et capteur recopié déclarés ;
	 * une valeur constante envoyée à un actionneur analogique doit être entre 0 et 255.
	 */
	private void checkAnalogAction(App app, State state, AnalogAction action) {
		String where = "Etat '" + state.getName() + "' : ";
		if (!checkDeclared(app, where, action.getActuator(), "actionneur analogique")) {
			return;
		}
		if (action.getValue() == null) {
			errors.add(where + "aucune valeur envoyee a '" + action.getActuator().getName() + "'");
			return;
		}
		if (action.getValue() instanceof SensorValue) {
			checkDeclared(app, where, ((SensorValue) action.getValue()).getSensor(), "capteur analogique");
		}
		if (action.getValue() instanceof ConstantValue) {
			int v = ((ConstantValue) action.getValue()).getValue();
			if (v < 0 || v > AnalogActuator.MAX_VALUE) {
				errors.add("Etat '" + state.getName() + "' : la valeur " + v + " envoyee a '"
						+ action.getActuator().getName() + "' doit etre entre 0 et " + AnalogActuator.MAX_VALUE);
			}
		}
	}

	/**
	 * Capteur d'une ThresholdCondition déclaré ;
	 * le seuil doit être une valeur que le capteur peut renvoyer (0..1023).
	 */
	private void checkThresholds(App app, State state, Condition condition) {
		if (condition instanceof ThresholdCondition) {
			ThresholdCondition t = (ThresholdCondition) condition;
			String where = "Etat '" + state.getName() + "' : ";
			if (!checkDeclared(app, where, t.getSensor(), "capteur analogique")) {
				return;
			}
			if (t.getThreshold() < 0 || t.getThreshold() > AnalogSensor.MAX_VALUE) {
				errors.add(where + "le seuil " + t.getThreshold() + " sur '"
						+ t.getSensor().getName() + "' doit etre entre 0 et " + AnalogSensor.MAX_VALUE);
			}
		} else if (condition instanceof BinaryCondition) {
			checkThresholds(app, state, ((BinaryCondition) condition).getLeftCondition());
			checkThresholds(app, state, ((BinaryCondition) condition).getRightCondition());
		} else if (condition instanceof NotCondition) {
			checkThresholds(app, state, ((NotCondition) condition).getCondition());
		}
	}

	/** Un message doit tenir sur l'écran : ligne existante, longueur maximale, pas de guillemet. */
	private void checkDisplay(App app, State state, DisplayAction action) {
		LcdScreen screen = action.getScreen();
		String where = "Etat '" + state.getName() + "' : ";

		if (screen == null) {
			errors.add(where + "affichage sans ecran");
			return;
		}

		if (!app.getBricks().contains(screen)) {
			errors.add(where + "l'ecran '" + screen.getName() + "' n'est pas declare dans les briques");
		}

		if (action.getLine() < 0 || action.getLine() >= screen.getRowSize()) {
			errors.add(where + "la ligne " + action.getLine() + " n'existe pas sur l'ecran '"
					+ screen.getName() + "' (lignes 0 a " + (screen.getRowSize() - 1) + ")");
		}

		if (action.length() > screen.getColumnSize()) {
			errors.add(where + "le message fait " + action.length() + " caracteres, l'ecran '"
					+ screen.getName() + "' n'en affiche que " + screen.getColumnSize());
		}

		for (MessagePart part : action.getParts()) {
			if (part instanceof TextPart) {
				String text = ((TextPart) part).getText();
				if (text != null && (text.contains("\"") || text.contains("\\"))) {
					errors.add(where + "le texte \"" + text + "\" contient un caractere interdit (\" ou \\)");
				}
			} else if (part instanceof BrickStatusPart) {
				DisplayableBrick brick = ((BrickStatusPart) part).getBrick();
				if (brick == null) {
					errors.add(where + "etat affiche sans brique");
				} else if (!app.getBricks().contains(brick)) {
					errors.add(where + "la brique '" + brick.getName() + "' n'est pas declaree dans les briques");
				}
			}
		}
	}

	/** Chaque état doit pouvoir être atteint depuis l'état initial, sinon il ne sert à rien. */
	private void checkReachableStates(App app) {
		if (app.getInitial() == null) {
			return;
		}
		Set<State> reached = new HashSet<>();
		Deque<State> toVisit = new ArrayDeque<>();
		toVisit.push(app.getInitial());
		while (!toVisit.isEmpty()) {
			State state = toVisit.pop();
			if (reached.add(state)) {
				for (Transition transition : state.getTransitions()) {
					toVisit.push(transition.getNext());
				}
			}
		}
		for (State state : app.getStates()) {
			if (!reached.contains(state)) {
				errors.add("L'etat '" + state.getName() + "' n'est jamais atteint depuis l'etat initial '"
						+ app.getInitial().getName() + "'");
			}
		}
	}
}
