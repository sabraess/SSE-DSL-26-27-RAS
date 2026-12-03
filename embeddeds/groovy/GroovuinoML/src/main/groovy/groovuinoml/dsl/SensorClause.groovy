package main.groovy.groovuinoml.dsl

import io.github.mosser.arduinoml.kernel.behavioral.EDGE
import io.github.mosser.arduinoml.kernel.structural.Sensor

/**
 * Ce qui suit "when <capteur>" ou "and/or <capteur>" dans une transition :
 *   button becomes high   -> SignalCondition (niveau)
 *   button is rising      -> EdgeCondition RISING  (le bouton vient d'etre appuye)
 *   button is falling     -> EdgeCondition FALLING (le bouton vient d'etre relache)
 * Toujours "mot argument" : sinon Groovy ne peut plus enchainer "and ..." / "or ..." derriere.
 * La condition construite est passee a "next", qui renvoie la suite de la phrase (and / or).
 */
class SensorClause {
	Sensor sensor
	Closure next
	GroovuinoMLBasescript script

	def becomes(signal) {
		next(script.model().createSignalCondition(sensor, script.asSignal(signal)))
	}

	// remplace Object.is(...) de Groovy pour cette classe uniquement
	def is(edge) {
		next(script.model().createEdgeCondition(sensor, script.asEdge(edge)))
	}
}
