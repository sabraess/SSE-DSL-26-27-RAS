package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.generator.Visitor;
import io.github.mosser.arduinoml.kernel.structural.AnalogSensor;

/**
 * Valeur recopiée d'un capteur analogique (ex. led <- potentiomètre).
 * Le capteur renvoie 0..1023 mais l'actionneur attend 0..255 :
 * le générateur applique map(v, 0, 1023, 0, 255).
 */
public class SensorValue extends AnalogValue {

	private AnalogSensor sensor;

	public AnalogSensor getSensor() {
		return sensor;
	}

	public void setSensor(AnalogSensor sensor) {
		this.sensor = sensor;
	}

	@Override
	public void accept(Visitor visitor) {
		visitor.visit(this);
	}
}
