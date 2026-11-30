package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.generator.Visitor;
import io.github.mosser.arduinoml.kernel.structural.DigitalActuator;
import io.github.mosser.arduinoml.kernel.structural.SIGNAL;

public class SignalAction extends Action {

    private DigitalActuator actuator;
    private SIGNAL value;

    public DigitalActuator getActuator() { 
        return actuator; 
    }
    
    public void setActuator(DigitalActuator actuator) { 
        this.actuator = actuator; 
    }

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