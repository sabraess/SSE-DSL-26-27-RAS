package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.generator.Visitor;

/**
 * Morceau de texte fixe ex "bouton state = ".
 */
public class TextPart extends MessagePart {

	private String text;

	public String getText() { 
        return text; 
    }

	public void setText(String text) { 
        this.text = text; 
    }

	@Override
	public int length() { 
        if(text == null) {
            return 0;
        }
        return text.length(); 
    }

	@Override
	public void accept(Visitor visitor) { 
        visitor.visit(this); 
    }
}
