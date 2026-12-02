package io.github.mosser.arduinoml.kernel.samples;

import io.github.mosser.arduinoml.kernel.App;
import io.github.mosser.arduinoml.kernel.behavioral.SignalAction;
import io.github.mosser.arduinoml.kernel.behavioral.EdgeCondition;
import io.github.mosser.arduinoml.kernel.behavioral.Transition;
import io.github.mosser.arduinoml.kernel.behavioral.State;
import io.github.mosser.arduinoml.kernel.behavioral.EDGE;
import io.github.mosser.arduinoml.kernel.generator.ToWiring;
import io.github.mosser.arduinoml.kernel.generator.Visitor;
import io.github.mosser.arduinoml.kernel.structural.DigitalActuator;
import io.github.mosser.arduinoml.kernel.structural.SIGNAL;
import io.github.mosser.arduinoml.kernel.structural.Sensor;
import io.github.mosser.arduinoml.kernel.structural.DigitalSensor;
import java.util.List;
import io.github.mosser.arduinoml.kernel.validation.Validator;

import java.util.Arrays;

public class Scenario3 {

	public static void main(String[] args) {
		Sensor button = new DigitalSensor();  
        button.setName("button"); 
        button.setPin(9);

		DigitalActuator led = new DigitalActuator(); 
        led.setName("led");
        led.setPin(12);

        // States
		State off = new State(); 
        off.setName("off");
		
        State on  = new State(); 
        on.setName("on");

		// Actions
		SignalAction ledOff = new SignalAction(); 
        ledOff.setActuator(led); 
        ledOff.setValue(SIGNAL.LOW);
		off.setActions(Arrays.asList(ledOff));

		SignalAction ledOn = new SignalAction(); 
        ledOn.setActuator(led); 
        ledOn.setValue(SIGNAL.HIGH);
        on.setActions(Arrays.asList(ledOn));

		EdgeCondition pushed = new EdgeCondition();
		pushed.setSensor(button);
		pushed.setEdge(EDGE.RISING);

		// Transitions = HIGH dans les DEUX sens (!= scénar 1)
		Transition offToOn = new Transition();
		offToOn.setCondition(pushed);
		offToOn.setNext(on);
		off.setTransitions(Arrays.asList(offToOn));

		Transition onToOff = new Transition();
		onToOff.setCondition(pushed);
		onToOff.setNext(off);
		on.setTransitions(Arrays.asList(onToOff));

		// L'APp
		App app = new App();
		app.setName("switch");
		app.setBricks(Arrays.asList(button, led));
		app.setStates(Arrays.asList(off, on));
		app.setInitial(off);
		
		List<String> errors = new Validator().validate(app);
		
		if (!errors.isEmpty()) {
			errors.forEach(System.err::println);
			return;
		}

		// gene code arduino
		Visitor codeGenerator = new ToWiring();
		app.accept(codeGenerator);
		System.out.println(codeGenerator.getResult());
	}
}
