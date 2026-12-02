package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.structural.Sensor;

/**
 * Condition qui porte sur UN capteur.
 * Le type attendu dépend de la sous-classe et est vérifié par la validation :
 * SignalCondition / EdgeCondition -> DigitalSensor, ThresholdCondition -> AnalogSensor.
 */
public abstract class SensorCondition extends Condition {

    protected Sensor sensor;

    public Sensor getSensor() { return sensor; }
    public void setSensor(Sensor sensor) { this.sensor = sensor; }
}