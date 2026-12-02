package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.generator.Visitable;

/**
 * Valeur envoyée à un actionneur analogique (0..255) :
 * ConstantValue (nombre fixe) ou SensorValue (recopiée d'un capteur analogique).
 */
public abstract class AnalogValue implements Visitable {
}
