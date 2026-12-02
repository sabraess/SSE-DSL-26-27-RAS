// Wiring code generated from an ArduinoML model
// Application name: multi-state alarm

unsigned long debounce = 200;        // delai minimal entre deux changements d'etat
unsigned long lastDebounceTime = 0;

enum STATE {ready, buzzing, lightOn};
STATE currentState = ready;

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
		case ready:
			digitalWrite(11,LOW);
			digitalWrite(12,LOW);
			if (millis() - lastDebounceTime > debounce) {
				if ((buttonState == HIGH && buttonPrev == LOW)) {
					lastDebounceTime = millis();
					currentState = buzzing;
				}
			}
		break;
		case buzzing:
			digitalWrite(11,HIGH);
			digitalWrite(12,LOW);
			if (millis() - lastDebounceTime > debounce) {
				if ((buttonState == HIGH && buttonPrev == LOW)) {
					lastDebounceTime = millis();
					currentState = lightOn;
				}
			}
		break;
		case lightOn:
			digitalWrite(11,LOW);
			digitalWrite(12,HIGH);
			if (millis() - lastDebounceTime > debounce) {
				if ((buttonState == HIGH && buttonPrev == LOW)) {
					lastDebounceTime = millis();
					currentState = ready;
				}
			}
		break;
	}
}

