package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.generator.Visitor;
import io.github.mosser.arduinoml.kernel.structural.DigitalSensor;
import io.github.mosser.arduinoml.kernel.structural.Sensor;
import io.github.mosser.arduinoml.kernel.structural.SIGNAL;

/**
 * Condition simple : « tel capteur vaut telle valeur ».
 */
public class SignalCondition extends SensorCondition {

	private DigitalSensor sensor;

	@Override
	public DigitalSensor getSensor() {
		return sensor;
	}

	public void setSensor(DigitalSensor sensor) {
		this.sensor = sensor;
	}

	@Override
	public void setSensor(Sensor sensor) {
		this.sensor = requireType(sensor, DigitalSensor.class, "SignalCondition");
	}

	private SIGNAL value;

	public SIGNAL getValue() {
		return value;
	}

	public void setValue(SIGNAL value) {
		this.value = value;
	}

	@Override
	public void accept(Visitor visitor) {
		visitor.visit(this);
	}
}
