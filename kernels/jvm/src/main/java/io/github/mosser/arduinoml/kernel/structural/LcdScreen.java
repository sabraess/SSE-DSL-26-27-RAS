package io.github.mosser.arduinoml.kernel.structural;

import io.github.mosser.arduinoml.kernel.generator.Visitor;

import java.util.List;

/**
 * LCD screen(16 colonnes x 2 lignes) branche sur un bus
 * C'est un Actuator (composant de sortie) MAIS
 * il n'est ni DigitalActuator
 * ni DisplayableBrick : on ne peut ni lui envoyer HIGH/LOW ni afficher son etat
 */
public class LcdScreen extends Actuator {

	private BUS bus;
	private int columnSize = 16;
	private int rowSize = 2;

	public BUS getBus() { 
		return bus; 
	}

	public void setBus(BUS bus) { 
		this.bus = bus; 
	}

	public int getColumnSize() { 
		return columnSize; 
	}

	public void setColumnSize(int columnSize) { 
		this.columnSize = columnSize; 
	}

	public int getRowSize() { 
		return rowSize; 
	}

	public void setRowSize(int rowSize) { 
		this.rowSize = rowSize; 
	}

	/** Un écran occupe toutes les pins de son bus. */
	@Override
	public List<Integer> usedPins() { 
		return bus.getPins(); 
	}

	@Override
	public void accept(Visitor visitor) { 
		visitor.visit(this); 
	}
}
