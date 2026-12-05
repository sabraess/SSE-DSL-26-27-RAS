// Wiring code generated from an ArduinoML model
// Application name: fireAlarm

unsigned long debounce = 200;        // delai minimal entre deux changements d'etat
unsigned long lastDebounceTime = 0;

enum STATE {normal, fire};
STATE currentState = normal;

int tempValue = 0;   // temp [AnalogSensor] valeur brute 0..1023

int alarmLedValue = 0;   // alarmLed [AnalogActuator] derniere valeur 0..255

void setup(){
  pinMode(8, OUTPUT); // buzzer [Actuator]
  pinMode(9, OUTPUT); // alarmLed [AnalogActuator]
}

void loop() {
	tempValue = analogRead(18);   // lecture de temp

	switch(currentState){
		case normal:
			digitalWrite(8,LOW);
			alarmLedValue = map(tempValue, 0, 1023, 0, 255);
			analogWrite(9, alarmLedValue);
			if (millis() - lastDebounceTime > debounce) {
				if ((tempValue > 600)) {
					lastDebounceTime = millis();
					currentState = fire;
				}
			}
		break;
		case fire:
			digitalWrite(8,HIGH);
			alarmLedValue = 255;
			analogWrite(9, alarmLedValue);
			if (millis() - lastDebounceTime > debounce) {
				if ((tempValue < 585)) {
					lastDebounceTime = millis();
					currentState = normal;
				}
			}
		break;
	}
}

