package main.groovy.groovuinoml.dsl

import io.github.mosser.arduinoml.kernel.behavioral.Action
import io.github.mosser.arduinoml.kernel.behavioral.Condition
import io.github.mosser.arduinoml.kernel.behavioral.EDGE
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
	
	// analogSensor "name" pin A1..A5
	def analogSensor(String name) {
		[pin: { n -> model().createAnalogSensor(name, n) }]
	}

	// analogActuator "name" pin n
	def analogActuator(String name) {
		[pin: { n -> model().createAnalogActuator(name, n) }]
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
			[becomes: { value ->
				actions.add(model().createAction(lookup(actuator), lookup(value)))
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
					} else if (part instanceof LcdScreen) {
						throw new IllegalArgumentException("L'ecran '${part.name}' ne peut pas s'afficher lui-meme")
					} else if (!(part instanceof DisplayableBrick)) {
						throw new IllegalArgumentException("'${part}' ne peut pas etre affiche : ecrire un texte entre guillemets ou le nom d'un capteur/actionneur")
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
	
	// from state1 to state2 when sensor (becomes signal | is edge | above/below n) [and|or sensor (becomes signal | is edge)]*
	def from(state1) {
		[to: { state2 ->
			[when: { sensor ->
				sensorClause(sensor) { Condition condition ->
					Transition transition = model().createTransition(asState(state1), asState(state2), condition)
					combinators(transition)
				}
			}]
		}]
	}

	// "and" / "or" apres une condition : combine avec une nouvelle condition (BinaryCondition)
	// closure recursive : on peut enchainer "and ... and ..." (a AND b AND c = AND(AND(a, b), c))
	def combinators(Transition transition) {
		def combine = { LogicalOperator operator ->
			{ sensor ->
				sensorClause(sensor) { Condition condition ->
					model().combineCondition(transition, operator, condition)
					combinators(transition)
				}
			}
		}
		[and: combine(LogicalOperator.AND), or: combine(LogicalOperator.OR)]
	}

	// la fin d'une condition sur un capteur : "becomes high" ou "is rising" (voir SensorClause)
	def sensorClause(sensor, Closure next) {
		new SensorClause(sensor: asSensor(sensor), next: next, script: this)
	}

	// petits utilitaires : accepter un nom entre guillemets ("button") ou une variable (button)
	def model() { ((GroovuinoMLBinding) this.getBinding()).getGroovuinoMLModel() }
	def lookup(x) { x instanceof String ? ((GroovuinoMLBinding) this.getBinding()).getVariable(x) : x }
	State asState(x) { (State) lookup(x) }
	Sensor asSensor(x) { (Sensor) lookup(x) }
	SIGNAL asSignal(x) { (SIGNAL) lookup(x) }
	EDGE asEdge(x) { (EDGE) lookup(x) }

	// export name
	def export(String name) {
		def code = model().generateCode(name)
		if (code != null) {
			println(code.toString())
		}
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
