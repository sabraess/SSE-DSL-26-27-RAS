// Wiring code generated from an ArduinoML model
// Application name: dual-check alarm

unsigned long debounce = 200;        // delai minimal entre deux changements d'etat
unsigned long lastDebounceTime = 0;

enum STATE {off, on};
STATE currentState = off;

int b1State = LOW;
int b1Prev = LOW;
int b1Raw = LOW;
unsigned long b1LastChange = 0;

int b2State = LOW;
int b2Prev = LOW;
int b2Raw = LOW;
unsigned long b2LastChange = 0;

void setup(){
  pinMode(8, INPUT);  // b1 [DigitalSensor]
  pinMode(9, INPUT);  // b2 [DigitalSensor]
  pinMode(11, OUTPUT); // buzzer [Actuator]
}

void loop() {
	// lecture de b1 (anti-rebond)
	b1Prev = b1State;
	int b1Read = digitalRead(8);
	if (b1Read != b1Raw) { b1Raw = b1Read; b1LastChange = millis(); }
	if (millis() - b1LastChange > 50) { b1State = b1Raw; }
	// lecture de b2 (anti-rebond)
	b2Prev = b2State;
	int b2Read = digitalRead(9);
	if (b2Read != b2Raw) { b2Raw = b2Read; b2LastChange = millis(); }
	if (millis() - b2LastChange > 50) { b2State = b2Raw; }

	switch(currentState){
		case off:
			digitalWrite(11,LOW);
			if (millis() - lastDebounceTime > debounce) {
				if ((b1State == HIGH && b2State == HIGH)) {
					lastDebounceTime = millis();
					currentState = on;
				}
			}
		break;
		case on:
			digitalWrite(11,HIGH);
			if (millis() - lastDebounceTime > debounce) {
				if (b1State == LOW) {
					lastDebounceTime = millis();
					currentState = off;
				} else if (b2State == LOW) {
					lastDebounceTime = millis();
					currentState = off;
				}
			}
		break;
	}
}

