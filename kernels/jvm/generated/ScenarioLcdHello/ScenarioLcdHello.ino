// Wiring code generated from an ArduinoML model
// Application name: lcdHelloWorld

#include <LiquidCrystal.h>

unsigned long debounce = 200;        // delai minimal entre deux changements d'etat
unsigned long lastDebounceTime = 0;

enum STATE {displaying};
STATE currentState = displaying;

LiquidCrystal lcd(10, 11, 12, 13, 14, 15, 16); // lcd [LcdScreen] sur BUS2

void setup(){
  lcd.begin(16, 2); // lcd [LcdScreen]
}

void loop() {

	switch(currentState){
		case displaying:
			lcd.setCursor(0, 0);
			lcd.print("Hello World");
			lcd.print("     ");
		break;
	}
}

