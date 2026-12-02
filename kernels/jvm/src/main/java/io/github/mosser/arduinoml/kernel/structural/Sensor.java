package io.github.mosser.arduinoml.kernel.structural;

import java.util.Collections;
import java.util.List;

/**
 * Capteur (abstrait) : toujours branché sur UNE pin, d'où pin ici.
 * 2 sortes : DigitalSensor (HIGH/LOW) et AnalogSensor (0..1023).
 */
public abstract class Sensor extends Brick implements DisplayableBrick {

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
}
