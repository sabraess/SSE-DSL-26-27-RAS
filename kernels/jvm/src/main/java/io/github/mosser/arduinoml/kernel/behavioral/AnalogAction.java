package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.generator.Visitor;
import io.github.mosser.arduinoml.kernel.structural.AnalogActuator;

/**
 * Action : régler un actionneur analogique à une valeur 0..255 (analogWrite).
 */
public class AnalogAction extends Action {

	private AnalogActuator actuator;
	private AnalogValue value;

	public AnalogActuator getActuator() {
		return actuator;
	}

	public void setActuator(AnalogActuator actuator) {
		this.actuator = actuator;
	}

	public AnalogValue getValue() {
		return value;
	}

	public void setValue(AnalogValue value) {
		this.value = value;
	}

	@Override
	public void accept(Visitor visitor) {
		visitor.visit(this);
	}
}
