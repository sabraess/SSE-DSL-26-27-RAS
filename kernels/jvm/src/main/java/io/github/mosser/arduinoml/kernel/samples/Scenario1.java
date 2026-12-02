package io.github.mosser.arduinoml.kernel.samples;

import io.github.mosser.arduinoml.kernel.App;
import io.github.mosser.arduinoml.kernel.behavioral.SignalAction;
import io.github.mosser.arduinoml.kernel.behavioral.SignalCondition;
import io.github.mosser.arduinoml.kernel.behavioral.State;
import io.github.mosser.arduinoml.kernel.behavioral.Transition;
import io.github.mosser.arduinoml.kernel.generator.ToWiring;
import io.github.mosser.arduinoml.kernel.generator.Visitor;
import io.github.mosser.arduinoml.kernel.structural.DigitalActuator;
import io.github.mosser.arduinoml.kernel.structural.SIGNAL;
import io.github.mosser.arduinoml.kernel.structural.Sensor;
import io.github.mosser.arduinoml.kernel.structural.DigitalSensor;
import java.util.List;
import io.github.mosser.arduinoml.kernel.validation.Validator;

import java.util.Arrays;

public class Scenario1 {
	public static void main(String[] args) {
		// Étape 2 : le matériel
		Sensor button = new DigitalSensor();   
		button.setName("button"); 
		button.setPin(9);

		DigitalActuator led = new DigitalActuator();  
		led.setName("led");       
		led.setPin(12);

		DigitalActuator buzzer = new DigitalActuator(); 
		buzzer.setName("buzzer"); 
		buzzer.setPin(11);

		// Étape 3 : les états
		State off = new State(); off.setName("off");
		State on  = new State(); on.setName("on");

		// Étape 4 : actions de off
		SignalAction a1 = new SignalAction(); 
		a1.setActuator(led);   
		 a1.setValue(SIGNAL.LOW);

		SignalAction a2 = new SignalAction(); 
		a2.setActuator(buzzer);
		a2.setValue(SIGNAL.LOW);
		
		off.setActions(Arrays.asList(a1, a2));

		// Étape 6 : actions de on
		SignalAction a3 = new SignalAction(); 
		a3.setActuator(led);    
		a3.setValue(SIGNAL.HIGH);

		SignalAction a4 = new SignalAction(); 
		a4.setActuator(buzzer); 
		a4.setValue(SIGNAL.HIGH);

		on.setActions(Arrays.asList(a3, a4));

		// Étapes 5 et 6 : transitions (la condition est maintenant un objet à part)
		SignalCondition buttonPressed = new SignalCondition();
		buttonPressed.setSensor(button); 
		buttonPressed.setValue(SIGNAL.HIGH);

		Transition t1 = new Transition();
		t1.setCondition(buttonPressed); t1.setNext(on);
		off.setTransitions(Arrays.asList(t1));

		SignalCondition buttonReleased = new SignalCondition();
		buttonReleased.setSensor(button); 
		buttonReleased.setValue(SIGNAL.LOW);

		Transition t2 = new Transition();
		t2.setCondition(buttonReleased); t2.setNext(off);
		on.setTransitions(Arrays.asList(t2));

		// Étapes 1 et 3 : l'App
		App alarme = new App();
		alarme.setName("alarme");
		alarme.setBricks(Arrays.asList(button, led, buzzer));
		alarme.setStates(Arrays.asList(off, on));
		alarme.setInitial(off);
		
		List<String> errors = new Validator().validate(alarme);
		
		if (!errors.isEmpty()) {
			errors.forEach(System.err::println);
			return;
		}
		
		// Génération du code Arduino
		Visitor codeGenerator = new ToWiring();
		alarme.accept(codeGenerator);
		System.out.println(codeGenerator.getResult());
	}
}
