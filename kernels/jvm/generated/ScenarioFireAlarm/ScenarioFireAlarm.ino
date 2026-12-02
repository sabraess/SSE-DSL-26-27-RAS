// Wiring code generated from an ArduinoML model
// Application name: fireAlarm

#include <LiquidCrystal.h>

char lcdBuffer[5];                  // pour afficher une valeur analogique sur 4 caracteres

unsigned long debounce = 200;        // delai minimal entre deux changements d'etat
unsigned long lastDebounceTime = 0;

enum STATE {normal, fire};
STATE currentState = normal;

int tempValue = 0;   // temp [AnalogSensor] valeur brute 0..1023

int alarmLedValue = 0;   // alarmLed [AnalogActuator] derniere valeur 0..255

LiquidCrystal lcd(2, 3, 4, 5, 6, 7, 8); // lcd [LcdScreen] sur BUS1

void setup(){
  pinMode(11, OUTPUT); // buzzer [Actuator]
  pinMode(10, OUTPUT); // alarmLed [AnalogActuator]
  lcd.begin(16, 2); // lcd [LcdScreen]
}

void loop() {
	tempValue = analogRead(14);   // lecture de temp

	switch(currentState){
		case normal:
			digitalWrite(11,LOW);
			alarmLedValue = map(tempValue, 0, 1023, 0, 255);
			analogWrite(10, alarmLedValue);
			lcd.setCursor(0, 0);
			lcd.print("temp: ");
			snprintf(lcdBuffer, sizeof(lcdBuffer), "%4d", tempValue);
			lcd.print(lcdBuffer);
			lcd.print("      ");
			if (millis() - lastDebounceTime > debounce) {
				if ((tempValue > 600)) {
					lastDebounceTime = millis();
					lcd.clear();
					currentState = fire;
				}
			}
		break;
		case fire:
			digitalWrite(11,HIGH);
			alarmLedValue = 255;
			analogWrite(10, alarmLedValue);
			lcd.setCursor(0, 0);
			lcd.print("FIRE! ");
			snprintf(lcdBuffer, sizeof(lcdBuffer), "%4d", tempValue);
			lcd.print(lcdBuffer);
			lcd.print("      ");
			if (millis() - lastDebounceTime > debounce) {
				if ((tempValue <= 600)) {
					lastDebounceTime = millis();
					lcd.clear();
					currentState = normal;
				}
			}
		break;
	}
}

