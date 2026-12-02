package io.github.mosser.arduinoml.kernel.structural;

import io.github.mosser.arduinoml.kernel.generator.Visitor;

/**
 * Capteur digital (bouton...) : lu avec digitalRead, vaut HIGH ou LOW.
 * Cible des SignalCondition et EdgeCondition.
 */
public class DigitalSensor extends Sensor {

	@Override
	public void accept(Visitor visitor) {
		visitor.visit(this);
	}
}
