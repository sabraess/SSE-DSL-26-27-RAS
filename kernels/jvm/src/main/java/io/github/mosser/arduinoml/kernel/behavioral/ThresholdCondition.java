package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.generator.Visitor;

/**
 * Condition sur un capteur analogique : « valeur COMPARATOR seuil » (ex. temp > 600).
 * Le seuil est exprimé en valeur BRUTE (0..1023), comme ce que renvoie analogRead :
 * la conversion vers une unité physique (°C...) dépend du capteur et n'est pas modélisée.
 * C'est une Condition comme les autres : elle se combine avec AND / OR / NOT.
 */
public class ThresholdCondition extends SensorCondition {

	private Comparator comparator;
	private int threshold;

	public Comparator getComparator() {
		return comparator;
	}

	public void setComparator(Comparator comparator) {
		this.comparator = comparator;
	}

	public int getThreshold() {
		return threshold;
	}

	public void setThreshold(int threshold) {
		this.threshold = threshold;
	}

	@Override
	public void accept(Visitor visitor) {
		visitor.visit(this);
	}
}
