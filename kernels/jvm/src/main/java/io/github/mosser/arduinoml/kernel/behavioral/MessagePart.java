package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.generator.Visitable;

/**
 * UN morceau de message (le message entier = la liste parts de DisplayAction)
 */
public abstract class MessagePart implements Visitable {

	/** nb char occupes par morceau sur screen */
	public abstract int length();
}
