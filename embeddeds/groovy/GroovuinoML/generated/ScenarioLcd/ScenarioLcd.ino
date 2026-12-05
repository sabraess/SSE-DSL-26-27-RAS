// Wiring code generated from an ArduinoML model
// Application name: LcdStatus

#include <LiquidCrystal.h>

unsigned long debounce = 200;        // delai minimal entre deux changements d'etat
unsigned long lastDebounceTime = 0;

enum STATE {startState, on, off};
STATE currentState = startState;

int buttonState = LOW;
int buttonPrev = LOW;
int buttonRaw = LOW;
unsigned long buttonLastChange = 0;

LiquidCrystal lcd(10, 11, 12, 13, 14, 15, 16); // lcd [LcdScreen] sur BUS2

void setup(){
  pinMode(9, INPUT);  // button [DigitalSensor]
  pinMode(8, OUTPUT); // led [Actuator]
  lcd.begin(16, 2); // lcd [LcdScreen]
}

void loop() {
	// lecture de button (anti-rebond)
	buttonPrev = buttonState;
	int buttonRead = digitalRead(9);
	if (buttonRead != buttonRaw) { buttonRaw = buttonRead; buttonLastChange = millis(); }
	if (millis() - buttonLastChange > 50) { buttonState = buttonRaw; }

	switch(currentState){
		case startState:
			digitalWrite(8,LOW);
			lcd.setCursor(0, 0);
			lcd.print("Hi !! :)");
			lcd.print("        ");
			if (millis() - lastDebounceTime > debounce) {
				if (buttonState == HIGH) {
					lastDebounceTime = millis();
					lcd.clear();
					currentState = on;
				}
			}
		break;
		case on:
			digitalWrite(8,HIGH);
			lcd.setCursor(0, 0);
			lcd.print("button := ");
			lcd.print(buttonState == HIGH ? "HIGH" : "LOW ");
			lcd.print("  ");
			lcd.setCursor(0, 1);
			lcd.print("led := ");
			lcd.print(digitalRead(8) == HIGH ? "HIGH" : "LOW ");
			lcd.print("     ");
			if (millis() - lastDebounceTime > debounce) {
				if (buttonState == LOW) {
					lastDebounceTime = millis();
					lcd.clear();
					currentState = off;
				}
			}
		break;
		case off:
			digitalWrite(8,LOW);
			lcd.setCursor(0, 0);
			lcd.print("button := ");
			lcd.print(buttonState == HIGH ? "HIGH" : "LOW ");
			lcd.print("  ");
			lcd.setCursor(0, 1);
			lcd.print("led := ");
			lcd.print(digitalRead(8) == HIGH ? "HIGH" : "LOW ");
			lcd.print("     ");
			if (millis() - lastDebounceTime > debounce) {
				if (buttonState == HIGH) {
					lastDebounceTime = millis();
					lcd.clear();
					currentState = on;
				}
			}
		break;
	}
}

