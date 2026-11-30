package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.generator.Visitor;
import io.github.mosser.arduinoml.kernel.structural.LcdScreen;

import java.util.ArrayList;
import java.util.List;

/**
 * Afficher message sur x ligne de lecran
 */
public class DisplayAction extends Action {

	private LcdScreen screen;
	private int line;
	private List<MessagePart> parts = new ArrayList<>();

	public LcdScreen getScreen() { 
        return screen; 
    }

	public void setScreen(LcdScreen screen) { 
        this.screen = screen; 
    }

	public int getLine() { 
        return line; 
    }

	public void setLine(int line) { 
        this.line = line; 
    }

	public List<MessagePart> getParts() { 
        return parts;
    }

	public void setParts(List<MessagePart> parts) { 
        this.parts = parts; 
    }

	/** Longueur totale du message = somme des longueurs de ses morceaux. */
	public int length() {
		int total = 0;
		for (MessagePart part : parts) {
			total += part.length();
		}
		return total;
	}

	@Override
	public void accept(Visitor visitor) { 
        visitor.visit(this); 
    }
}
