package main.groovy.groovuinoml.dsl

import io.github.mosser.arduinoml.kernel.behavioral.Action
import io.github.mosser.arduinoml.kernel.behavioral.State
import io.github.mosser.arduinoml.kernel.behavioral.Transition
import io.github.mosser.arduinoml.kernel.behavioral.LogicalOperator
import io.github.mosser.arduinoml.kernel.behavioral.EDGE
import io.github.mosser.arduinoml.kernel.structural.Actuator
import io.github.mosser.arduinoml.kernel.structural.Sensor
import io.github.mosser.arduinoml.kernel.structural.SIGNAL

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
	
	// state "name" means actuator becomes signal [and actuator becomes signal]*n
	def state(String name) {
		List<Action> actions = new ArrayList<Action>()
		((GroovuinoMLBinding) this.getBinding()).getGroovuinoMLModel().createState(name, actions)
		// recursive closure to allow multiple and statements
		def closure
		closure = { actuator -> 
			[becomes: { signal ->
				Action action = new Action()
				action.setActuator(actuator instanceof String ? (Actuator)((GroovuinoMLBinding)this.getBinding()).getVariable(actuator) : (Actuator)actuator)
				action.setValue(signal instanceof String ? (SIGNAL)((GroovuinoMLBinding)this.getBinding()).getVariable(signal) : (SIGNAL)signal)
				actions.add(action)
				[and: closure]
			}]
		}
		[means: closure]
	}
	
	// initial state
	def initial(state) {
		((GroovuinoMLBinding) this.getBinding()).getGroovuinoMLModel().setInitialState(state instanceof String ? (State)((GroovuinoMLBinding)this.getBinding()).getVariable(state) : (State)state)
	}
	
	// from state1 to state2 when sensor becomes signal [and|or sensor becomes signal]*
	// from state1 to state2 when sensor gets pressed|released          (scenario 3 : front)
	//   - "becomes high/low"       -> SignalCondition : vraie TANT QUE le capteur a cette valeur
	//   - "gets pressed/released"  -> EdgeCondition   : vraie seulement AU MOMENT ou il change
	def from(state1) {
		[to: { state2 ->
			[when: { sensor ->
				[becomes: { signal ->
					Transition transition = model().createTransition(asState(state1), asState(state2), asSensor(sensor), asSignal(signal))
					combinators(transition)
				},
				gets: { edge ->
					Transition transition = model().createTransition(asState(state1), asState(state2),
							model().createEdgeCondition(asSensor(sensor), asEdge(edge)))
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
				},
				gets: { edge ->
					model().combineCondition(transition, operator, model().createEdgeCondition(asSensor(sensor), asEdge(edge)))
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
	EDGE asEdge(x) { (EDGE) lookup(x) }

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
