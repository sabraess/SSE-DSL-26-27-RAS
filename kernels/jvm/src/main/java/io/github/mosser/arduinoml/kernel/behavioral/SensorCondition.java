package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.structural.Sensor;

/**
 * Condition qui porte sur UN capteur (classe de regroupement).
 * Comme dans le diagramme, le lien vers le capteur est porté par chaque sous-classe, avec le bon type :
 *   SignalCondition, EdgeCondition -> DigitalSensor
 *   ThresholdCondition             -> AnalogSensor
 *
 * setSensor(Sensor) reste disponible pour les DSL (qui ne connaissent qu'un Sensor par son nom) :
 * chaque sous-classe vérifie le type et refuse un capteur incompatible avec un message clair.
 */
public abstract class SensorCondition extends Condition {

	public abstract Sensor getSensor();

	public abstract void setSensor(Sensor sensor);

	/** Vérifie que le capteur a le type attendu par la condition, sinon message d'erreur lisible. */
	protected static <T extends Sensor> T requireType(Sensor sensor, Class<T> expected, String condition) {
		if (sensor != null && !expected.isInstance(sensor)) {
			throw new IllegalArgumentException(String.format(
					"%s : le capteur '%s' est un %s, il faut un %s",
					condition, sensor.getName(), sensor.getClass().getSimpleName(), expected.getSimpleName()));
		}
		return expected.cast(sensor);
	}
}
