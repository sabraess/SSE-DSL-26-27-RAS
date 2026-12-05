// Wiring code generated from an ArduinoML model
// Application name: VerySimpleAlarm

unsigned long debounce = 200;        // delai minimal entre deux changements d'etat
unsigned long lastDebounceTime = 0;

enum STATE {off, on};
STATE currentState = off;

int buttonState = LOW;
int buttonPrev = LOW;
int buttonRaw = LOW;
unsigned long buttonLastChange = 0;

void setup(){
  pinMode(9, INPUT);  // button [DigitalSensor]
  pinMode(12, OUTPUT); // led [Actuator]
  pinMode(11, OUTPUT); // buzzer [Actuator]
}

void loop() {
	// lecture de button (anti-rebond)
	buttonPrev = buttonState;
	int buttonRead = digitalRead(9);
	if (buttonRead != buttonRaw) { buttonRaw = buttonRead; buttonLastChange = millis(); }
	if (millis() - buttonLastChange > 50) { buttonState = buttonRaw; }

	switch(currentState){
		case off:
			digitalWrite(12,LOW);
			digitalWrite(11,LOW);
			if (millis() - lastDebounceTime > debounce) {
				if (buttonState == HIGH) {
					lastDebounceTime = millis();
					currentState = on;
				}
			}
		break;
		case on:
			digitalWrite(12,HIGH);
			digitalWrite(11,HIGH);
			if (millis() - lastDebounceTime > debounce) {
				if (buttonState == LOW) {
					lastDebounceTime = millis();
					currentState = off;
				}
			}
		break;
	}
}

