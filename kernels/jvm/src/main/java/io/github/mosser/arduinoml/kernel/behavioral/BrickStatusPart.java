package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.generator.Visitor;
import io.github.mosser.arduinoml.kernel.structural.DisplayableBrick;

/**
 * Morceau qui affiche state COURANT de brique (HIGH/LOW).
 * Valeur toujours affichee sur 4 char (LOW completed par espace) :
 * sa longueur est donc fixe
 */
public class BrickStatusPart extends MessagePart {

	public static final int VALUE_WIDTH = 4;

	private DisplayableBrick brick;

	public DisplayableBrick getBrick() { 
        return brick; 
    }
    
	public void setBrick(DisplayableBrick brick) { 
        this.brick = brick; 
    }

	@Override
	public int length() { 
        return VALUE_WIDTH; 
    }

	@Override
	public void accept(Visitor visitor) { 
        visitor.visit(this); 
    }
}
