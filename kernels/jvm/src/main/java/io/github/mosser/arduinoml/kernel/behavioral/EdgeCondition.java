package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.generator.Visitor;
import io.github.mosser.arduinoml.kernel.structural.DigitalSensor;
import io.github.mosser.arduinoml.kernel.structural.Sensor;

/**
 * Condition sur un front : vraie uniquement au moment où le capteur change de valeur
 * (contrairement à SignalCondition, qui est vraie tant que le capteur a la valeur).
 */
public class EdgeCondition extends SensorCondition {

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
		this.sensor = requireType(sensor, DigitalSensor.class, "EdgeCondition");
	}

	private EDGE edge;

	public EDGE getEdge() {
		return edge;
	}

	public void setEdge(EDGE edge) {
		this.edge = edge;
	}

	@Override
	public void accept(Visitor visitor) {
		visitor.visit(this);
	}
}
