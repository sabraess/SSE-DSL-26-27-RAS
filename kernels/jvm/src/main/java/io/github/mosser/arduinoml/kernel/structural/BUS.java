package io.github.mosser.arduinoml.kernel.structural;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Chaque bus porte la liste FIXE des pins Arduino qu'il occupe,
 * dans l'ordre des broches 2 à 9 du connecteur (1 = VCC, 10 = GND).
 * A0 à A5 sont numérotées 14 à 19
 *
 * BUS1 : D2, D3, D4, D5, D6, D7, D8, D9
 * BUS2 : D10, D11, D12, D13, A0, A1, A2, A3
 * BUS3 : D10, D11, D12, D13, A4, A5, D1, D0
 */
public enum BUS {
	BUS1(2, 3, 4, 5, 6, 7, 8, 9),
	BUS2(10, 11, 12, 13, 14, 15, 16, 17),
	BUS3(10, 11, 12, 13, 18, 19, 1, 0);

	private final List<Integer> pins;

	BUS(Integer... pins) {
		this.pins = Collections.unmodifiableList(Arrays.asList(pins));
	}

	public List<Integer> getPins() {
		return pins;
	}

	public List<Integer> lcdPins() {
		return pins.subList(0, 7);
	}
}