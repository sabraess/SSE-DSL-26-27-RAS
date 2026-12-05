Picked up JAVA_TOOL_OPTIONS: 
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

LiquidCrystal lcd(10, 11, 12, 13, 14, 15, 16); // lcd [LcdScreen] sur BUS2

void setup(){
  pinMode(8, OUTPUT); // buzzer [Actuator]
  pinMode(9, OUTPUT); // alarmLed [AnalogActuator]
  lcd.begin(16, 2); // lcd [LcdScreen]
}

void loop() {
	tempValue = analogRead(18);   // lecture de temp

	switch(currentState){
		case normal:
			digitalWrite(8,LOW);
			alarmLedValue = map(tempValue, 0, 1023, 0, 255);
			analogWrite(9, alarmLedValue);
			lcd.setCursor(0, 0);
			lcd.print("temp: ");
			snprintf(lcdBuffer, sizeof(lcdBuffer), "%4d", tempValue);
			lcd.print(lcdBuffer);
			lcd.print("      ");
			if (millis() - lastDebounceTime > debounce) {
				if ((tempValue > 540)) {
					lastDebounceTime = millis();
					lcd.clear();
					currentState = fire;
				}
			}
		break;
		case fire:
			digitalWrite(8,HIGH);
			alarmLedValue = 255;
			analogWrite(9, alarmLedValue);
			lcd.setCursor(0, 0);
			lcd.print("FIRE! ");
			snprintf(lcdBuffer, sizeof(lcdBuffer), "%4d", tempValue);
			lcd.print(lcdBuffer);
			lcd.print("      ");
			if (millis() - lastDebounceTime > debounce) {
				if ((tempValue < 520)) {
					lastDebounceTime = millis();
					lcd.clear();
					currentState = normal;
				}
			}
		break;
	}
}

