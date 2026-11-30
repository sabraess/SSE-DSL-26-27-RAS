// Scénario 3 — State-based alarm
// Appuyer une fois sur le bouton allume la LED ; appuyer à nouveau l'éteint.
// "gets pressed" = front montant : la transition ne se déclenche qu'au moment de l'appui,
// pas tant que le bouton reste enfoncé (sinon la LED clignoterait).

sensor "button" pin 9
actuator "led" pin 12

state "off" means led becomes low
state "on" means led becomes high

initial off

from off to on when button gets pressed
from on to off when button gets pressed

export "StateBasedAlarm"
