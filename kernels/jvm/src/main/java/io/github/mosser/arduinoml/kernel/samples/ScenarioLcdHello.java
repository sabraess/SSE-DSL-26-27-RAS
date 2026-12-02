package io.github.mosser.arduinoml.kernel.samples;

import io.github.mosser.arduinoml.kernel.App;
import io.github.mosser.arduinoml.kernel.behavioral.DisplayAction;
import io.github.mosser.arduinoml.kernel.behavioral.State;
import io.github.mosser.arduinoml.kernel.behavioral.TextPart;	
import io.github.mosser.arduinoml.kernel.generator.ToWiring;
import io.github.mosser.arduinoml.kernel.generator.Visitor;
import io.github.mosser.arduinoml.kernel.structural.BUS;
import io.github.mosser.arduinoml.kernel.structural.LcdScreen;
import io.github.mosser.arduinoml.kernel.validation.Validator;
import java.util.List;

import java.util.Arrays;

public class ScenarioLcdHello {

	public static void main(String[] args) {
		LcdScreen lcd = new LcdScreen();
		lcd.setName("lcd");
		lcd.setBus(BUS.BUS2);

		State displaying = new State();
		displaying.setName("displaying");

		TextPart hello = new TextPart();
		hello.setText("Hello World");

		DisplayAction display = new DisplayAction();
		display.setScreen(lcd);
		display.setLine(0);
		display.setParts(Arrays.asList(hello));

		displaying.setActions(Arrays.asList(display));

		App app = new App();
		app.setName("lcdHelloWorld");
		app.setBricks(Arrays.asList(lcd));
		app.setStates(Arrays.asList(displaying));
		app.setInitial(displaying);

		List<String> errors = new Validator().validate(app);
		if (!errors.isEmpty()) {
			errors.forEach(System.err::println);
			return;
		}
		
		Visitor codeGenerator = new ToWiring();
		app.accept(codeGenerator);
		System.out.println(codeGenerator.getResult());
	}
}
