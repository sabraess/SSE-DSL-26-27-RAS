package io.github.mosser.arduinoml.kernel.generator;

import io.github.mosser.arduinoml.kernel.App;
import io.github.mosser.arduinoml.kernel.behavioral.*;
import io.github.mosser.arduinoml.kernel.structural.*;

import java.util.HashMap;
import java.util.Map;

public abstract class Visitor<T> {

	public abstract void visit(App app);

	public abstract void visit(State state);
	public abstract void visit(Transition transition);
	public abstract void visit(SignalCondition condition);
	public abstract void visit(BinaryCondition condition);
	public abstract void visit(NotCondition condition);
	public abstract void visit(EdgeCondition condition);
	public abstract void visit(SignalAction action);
	public abstract void visit(DisplayAction action);
	public abstract void visit(TextPart part);
	public abstract void visit(BrickStatusPart part);
	public abstract void visit(DigitalActuator actuator);
	public abstract void visit(LcdScreen screen);
	public abstract void visit(DigitalSensor sensor);

	// Extension 2 : briques analogiques
	public abstract void visit(AnalogSensor sensor);
	public abstract void visit(AnalogActuator actuator);
	public abstract void visit(ThresholdCondition condition);
	public abstract void visit(AnalogAction action);
	public abstract void visit(ConstantValue value);
	public abstract void visit(SensorValue value);


	/***********************
	 ** Helper mechanisms **
	 ***********************/

	protected Map<String,Object> context = new HashMap<>();

	protected T result;

	public T getResult() {
		return result;
	}

}

