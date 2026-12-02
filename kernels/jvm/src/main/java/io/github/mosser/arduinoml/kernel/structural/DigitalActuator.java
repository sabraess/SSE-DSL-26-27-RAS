package io.github.mosser.arduinoml.kernel.structural;

import io.github.mosser.arduinoml.kernel.generator.Visitor;

import java.util.Collections;
import java.util.List;

/**
 * Actionneur digital sur UNE pin (LED, buzzer...) : HIGH / LOW.
 * Seule cible possible d'une SignalAction.
 */
public class DigitalActuator extends Actuator implements DisplayableBrick {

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
