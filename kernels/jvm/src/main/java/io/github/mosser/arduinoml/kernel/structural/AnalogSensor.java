package io.github.mosser.arduinoml.kernel.structural;

import io.github.mosser.arduinoml.kernel.generator.Visitor;

/**
 * Capteur analogique (température...) : lu avec analogRead, valeur brute 0..1023.
 * Doit être branché sur A0..A5 (pins 14..19).
 * Cible des ThresholdCondition et des SensorValue.
 */
public class AnalogSensor extends Sensor {

	public static final int MAX_VALUE = 1023;

	@Override
	public void accept(Visitor visitor) {
		visitor.visit(this);
	}
}
