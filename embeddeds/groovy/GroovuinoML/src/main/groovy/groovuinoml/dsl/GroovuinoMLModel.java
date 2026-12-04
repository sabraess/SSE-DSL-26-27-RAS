package main.groovy.groovuinoml.dsl;

import java.util.*;

import groovy.lang.Binding;
import io.github.mosser.arduinoml.kernel.App;
import io.github.mosser.arduinoml.kernel.behavioral.*;
import io.github.mosser.arduinoml.kernel.generator.ToWiring;
import io.github.mosser.arduinoml.kernel.generator.Visitor;
import io.github.mosser.arduinoml.kernel.structural.DigitalActuator;
import io.github.mosser.arduinoml.kernel.structural.Brick;
import io.github.mosser.arduinoml.kernel.structural.BUS;
import io.github.mosser.arduinoml.kernel.structural.LcdScreen;
import io.github.mosser.arduinoml.kernel.structural.SIGNAL;
import io.github.mosser.arduinoml.kernel.structural.Sensor;
import io.github.mosser.arduinoml.kernel.structural.DigitalSensor;
import io.github.mosser.arduinoml.kernel.validation.Validator;

public class GroovuinoMLModel {
	private List<Brick> bricks;
	private List<State> states;
	private State initialState;
	
	private Binding binding;
	
	public GroovuinoMLModel(Binding binding) {
		this.bricks = new ArrayList<Brick>();
		this.states = new ArrayList<State>();
		this.binding = binding;
	}
	
	public void createSensor(String name, Integer pinNumber) {
		Sensor sensor = new DigitalSensor();
		sensor.setName(name);
		sensor.setPin(pinNumber);
		this.bricks.add(sensor);
		this.binding.setVariable(name, sensor);
//		System.out.println("> sensor " + name + " on pin " + pinNumber);
	}
	
	public void createActuator(String name, Integer pinNumber) {
		DigitalActuator actuator = new DigitalActuator();
		actuator.setName(name);
		actuator.setPin(pinNumber);
		this.bricks.add(actuator);
		this.binding.setVariable(name, actuator);
	}
	
	public void createState(String name, List<Action> actions) {
		State state = new State();
		state.setName(name);
		state.setActions(actions);
		this.states.add(state);
		this.binding.setVariable(name, state);
	}
	
	public Transition createTransition(State from, State to, Condition condition) {
		Transition transition = new Transition();
		transition.setNext(to);
		transition.setCondition(condition);
		from.getTransitions().add(transition);   // plusieurs transitions par etat
		return transition;
	}

	public SignalCondition createSignalCondition(Sensor sensor, SIGNAL value) {
		SignalCondition condition = new SignalCondition();
		condition.setSensor(sensor);
		condition.setValue(value);
		return condition;
	}

	// Front : le capteur vient de passer de LOW a HIGH (RISING) ou de HIGH a LOW (FALLING)
	public EdgeCondition createEdgeCondition(Sensor sensor, EDGE edge) {
		EdgeCondition condition = new EdgeCondition();
		condition.setSensor(sensor);
		condition.setEdge(edge);
		return condition;
	}

	// Combine la condition actuelle de la transition avec une nouvelle : (ancienne AND/OR nouvelle)
	public void combineCondition(Transition transition, LogicalOperator operator, Condition added) {
		BinaryCondition binary = new BinaryCondition();
		binary.setOperator(operator);
		binary.setLeftCondition(transition.getCondition());
		binary.setRightCondition(added);
		transition.setCondition(binary);
	}
	
	public void setInitialState(State state) {
		this.initialState = state;
	}
	
	@SuppressWarnings("rawtypes")
	public Object generateCode(String appName) {
		App app = new App();
		app.setName(appName);
		app.setBricks(this.bricks);
		app.setStates(this.states);
		app.setInitial(this.initialState);

		List<String> errors = new Validator().validate(app);
		if (!errors.isEmpty()) {
			errors.forEach(System.err::println);
			return null;
		}

		Visitor codeGenerator = new ToWiring();
		app.accept(codeGenerator);
		
		return codeGenerator.getResult();
	}

	public void createScreen(String name, Integer busNumber) {
		LcdScreen screen = new LcdScreen();
		screen.setName(name);
		screen.setBus(BUS.valueOf("BUS" + busNumber));
		this.bricks.add(screen);
		this.binding.setVariable(name, screen);
	}
}
