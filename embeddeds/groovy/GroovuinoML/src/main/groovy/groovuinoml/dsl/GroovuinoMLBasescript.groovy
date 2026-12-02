package main.groovy.groovuinoml.dsl

import io.github.mosser.arduinoml.kernel.behavioral.Action
import io.github.mosser.arduinoml.kernel.behavioral.SignalAction
import io.github.mosser.arduinoml.kernel.behavioral.State
import io.github.mosser.arduinoml.kernel.behavioral.Transition
import io.github.mosser.arduinoml.kernel.behavioral.LogicalOperator
import io.github.mosser.arduinoml.kernel.structural.Actuator
import io.github.mosser.arduinoml.kernel.structural.DigitalActuator
import io.github.mosser.arduinoml.kernel.structural.Sensor
import io.github.mosser.arduinoml.kernel.structural.SIGNAL
import io.github.mosser.arduinoml.kernel.structural.LcdScreen
import io.github.mosser.arduinoml.kernel.structural.DisplayableBrick
import io.github.mosser.arduinoml.kernel.behavioral.DisplayAction
import io.github.mosser.arduinoml.kernel.behavioral.BrickStatusPart
import io.github.mosser.arduinoml.kernel.behavioral.TextPart

abstract class GroovuinoMLBasescript extends Script {
//	public static Number getDuration(Number number, TimeUnit unit) throws IOException {
//		return number * unit.inMillis;
//	}

	// sensor "name" pin n
	def sensor(String name) {
		[pin: { n -> ((GroovuinoMLBinding)this.getBinding()).getGroovuinoMLModel().createSensor(name, n) },
		onPin: { n -> ((GroovuinoMLBinding)this.getBinding()).getGroovuinoMLModel().createSensor(name, n)}]
	}
	
	// actuator "name" pin n
	def actuator(String name) {
		[pin: { n -> ((GroovuinoMLBinding)this.getBinding()).getGroovuinoMLModel().createActuator(name, n) }]
	}
	
	// screen "name" onBus n
	def screen(String name) {
		[onBus: { n -> ((GroovuinoMLBinding)this.getBinding()).getGroovuinoMLModel().createScreen(name, n) }]
	}
	
	// state "name" means actuator becomes signal [and actuator becomes signal]*n
	def state(String name) {
		List<Action> actions = new ArrayList<Action>()
		((GroovuinoMLBinding) this.getBinding()).getGroovuinoMLModel().createState(name, actions)
		// recursive closure to allow multiple and statements
		def closure
		closure = { actuator -> 
			[becomes: { signal ->
				SignalAction action = new SignalAction()
				action.setActuator(actuator instanceof String ? (DigitalActuator)((GroovuinoMLBinding)this.getBinding()).getVariable(actuator) : (DigitalActuator)actuator)
				action.setValue(signal instanceof String ? (SIGNAL)((GroovuinoMLBinding)this.getBinding()).getVariable(signal) : (SIGNAL)signal)
				actions.add(action)
				[and: closure]
			},
			displays: { Object... parts ->
				DisplayAction action = new DisplayAction()
				action.setScreen(actuator instanceof String ? (LcdScreen)((GroovuinoMLBinding)this.getBinding()).getVariable(actuator) : (LcdScreen)actuator)
				for (Object part : parts) {
					if (part instanceof String) {
						TextPart text = new TextPart()
						text.setText((String) part)
						action.getParts().add(text)
					} else {
						BrickStatusPart status = new BrickStatusPart()
						status.setBrick((DisplayableBrick) part)
						action.getParts().add(status)
					}
				}
				actions.add(action)
				[onLine: { n -> action.setLine(n); [and: closure] }, and: closure]
			}]
		}
		[means: closure]
	}
	
	// initial state
	def initial(state) {
		((GroovuinoMLBinding) this.getBinding()).getGroovuinoMLModel().setInitialState(state instanceof String ? (State)((GroovuinoMLBinding)this.getBinding()).getVariable(state) : (State)state)
	}
	
	// from state1 to state2 when sensor becomes signal [and|or sensor becomes signal]*
	def from(state1) {
		[to: { state2 ->
			[when: { sensor ->
				[becomes: { signal ->
					Transition transition = model().createTransition(asState(state1), asState(state2), asSensor(sensor), asSignal(signal))
					combinators(transition)
				}]
			}]
		}]
	}

	// "and" / "or" apres une condition : combine avec une nouvelle condition (BinaryCondition)
	// closure recursive : on peut enchainer "and ... and ..." (a AND b AND c = AND(AND(a, b), c))
	def combinators(Transition transition) {
		def combine = { LogicalOperator operator ->
			{ sensor ->
				[becomes: { signal ->
					model().combineCondition(transition, operator, model().createSignalCondition(asSensor(sensor), asSignal(signal)))
					combinators(transition)
				}]
			}
		}
		[and: combine(LogicalOperator.AND), or: combine(LogicalOperator.OR)]
	}

	// petits utilitaires : accepter un nom entre guillemets ("button") ou une variable (button)
	def model() { ((GroovuinoMLBinding) this.getBinding()).getGroovuinoMLModel() }
	def lookup(x) { x instanceof String ? ((GroovuinoMLBinding) this.getBinding()).getVariable(x) : x }
	State asState(x) { (State) lookup(x) }
	Sensor asSensor(x) { (Sensor) lookup(x) }
	SIGNAL asSignal(x) { (SIGNAL) lookup(x) }

	// export name
	def export(String name) {
		println(((GroovuinoMLBinding) this.getBinding()).getGroovuinoMLModel().generateCode(name).toString())
	}
	
	// disable run method while running
	int count = 0
	abstract void scriptBody()
	def run() {
		if(count == 0) {
			count++
			scriptBody()
		} else {
			println "Run method is disabled"
		}
	}
}
