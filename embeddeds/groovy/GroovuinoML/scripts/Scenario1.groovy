// Scénario 1 — Very simple alarm
// Appuyer sur le bouton allume la LED et le buzzer ; le relâcher les éteint.

sensor "button" pin 9
actuator "led" pin 12
actuator "buzzer" pin 11

state "off" means led becomes low and buzzer becomes low
state "on" means led becomes high and buzzer becomes high

initial off

from off to on when button becomes high
from on to off when button becomes low

export "VerySimpleAlarm"
