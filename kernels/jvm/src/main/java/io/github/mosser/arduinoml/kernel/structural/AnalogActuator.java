package io.github.mosser.arduinoml.kernel.structural;

import io.github.mosser.arduinoml.kernel.generator.Visitor;

import java.util.Collections;
import java.util.List;

/**
 * Actionneur analogique sur UNE pin PWM (D3, D5, D6, D9, D10, D11) :
 * reçoit une valeur 0..255 avec analogWrite (luminosité d'une LED, volume d'un buzzer...).
 * Seule cible possible d'une AnalogAction.
 */
public class AnalogActuator extends Actuator implements DisplayableBrick {

	public static final int MAX_VALUE = 255;

	private int pin;

	@Override
	public int getPin() {
		return pin;
	}

	public void setPin(int pin) {
		this.pin = pin;
	}

	@Override
	public List<Integer> usedPins() {
		return Collections.singletonList(pin);
	}

	@Override
	public void accept(Visitor visitor) {
		visitor.visit(this);
	}
}
