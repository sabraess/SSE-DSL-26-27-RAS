package io.github.mosser.arduinoml.kernel.validation;

import io.github.mosser.arduinoml.kernel.App;
import io.github.mosser.arduinoml.kernel.behavioral.Action;
import io.github.mosser.arduinoml.kernel.behavioral.DisplayAction;
import io.github.mosser.arduinoml.kernel.behavioral.MessagePart;
import io.github.mosser.arduinoml.kernel.behavioral.State;
import io.github.mosser.arduinoml.kernel.behavioral.TextPart;
import io.github.mosser.arduinoml.kernel.structural.Brick;
import io.github.mosser.arduinoml.kernel.structural.LcdScreen;
import io.github.mosser.arduinoml.kernel.structural.DisplayableBrick;
import io.github.mosser.arduinoml.kernel.behavioral.BrickStatusPart;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
			}
		}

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
}
