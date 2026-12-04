package main.groovy.groovuinoml.dsl

import io.github.mosser.arduinoml.kernel.behavioral.Comparator
import io.github.mosser.arduinoml.kernel.behavioral.EDGE
import io.github.mosser.arduinoml.kernel.structural.Sensor
import io.github.mosser.arduinoml.kernel.structural.SIGNAL

/**
 * Ce qui suit "when <capteur>" ou "and/or <capteur>" dans une transition :
 *   button becomes high   -> SignalCondition (niveau)
 *   button is rising      -> EdgeCondition RISING  (le bouton vient d'etre appuye)
 *   button is falling     -> EdgeCondition FALLING (le bouton vient d'etre relache)
 *   temp above 600        -> ThresholdCondition temp > 600  (extension 2, aussi below / atLeast / atMost)
 * Toujours "mot argument" : sinon Groovy ne peut plus enchainer "and ..." / "or ..." derriere.
 * La condition construite est passee a "next", qui renvoie la suite de la phrase (and / or).
 */
class SensorClause {
	Sensor sensor
	Closure next
	GroovuinoMLBasescript script

	def becomes(signal) {
		def value = script.lookup(signal)
		if (!(value instanceof SIGNAL)) {
			throw new IllegalArgumentException(usage("${sensor.name} becomes ${value}"))
		}
		next(script.model().createSignalCondition(sensor, (SIGNAL) value))
	}

	// remplace Object.is(...) de Groovy pour cette classe uniquement
	def is(edge) {
		def value = script.lookup(edge)
		if (!(value instanceof EDGE)) {
			throw new IllegalArgumentException(usage("${sensor.name} is ${value}"))
		}
		next(script.model().createEdgeCondition(sensor, (EDGE) value))
	}

	// Extension 2 : seuils sur un capteur analogique (valeur brute 0..1023)
	def above(n)   { compare(Comparator.GT, n) }
	def below(n)   { compare(Comparator.LT, n) }
	def atLeast(n) { compare(Comparator.GE, n) }
	def atMost(n)  { compare(Comparator.LE, n) }

	private def compare(Comparator comparator, value) {
		next(script.model().createThresholdCondition(sensor, comparator, script.lookup(value)))
	}

	// message affiche a la place de la GroovyCastException
	private static String usage(String written) {
		"'${written}' est invalide : 'becomes high/low' pour un niveau, 'is rising/falling' pour un front"
	}
}
