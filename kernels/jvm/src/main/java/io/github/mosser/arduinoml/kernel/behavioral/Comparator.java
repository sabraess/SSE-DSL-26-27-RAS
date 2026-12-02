package io.github.mosser.arduinoml.kernel.behavioral;

/**
 * Comparateur d'une ThresholdCondition (valeur du capteur COMPARATOR seuil).
 * EQ est à éviter : une valeur analogique bouge en permanence (bruit),
 * "temp == 57" ne sera presque jamais vrai.
 */
public enum Comparator {
	LT("<"), LE("<="), GT(">"), GE(">="), EQ("==");

	private final String symbol;

	Comparator(String symbol) {
		this.symbol = symbol;
	}

	public String getSymbol() {
		return symbol;
	}
}
