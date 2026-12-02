package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.generator.Visitable;
import io.github.mosser.arduinoml.kernel.generator.Visitor;

/**
 * Action executee dans etat (abstraite sans attr)
 * 2 sortes : SignalAction avec HIGH/LOW et DisplayAction pour laffichage LCD
 */
public abstract class Action implements Visitable {

}
