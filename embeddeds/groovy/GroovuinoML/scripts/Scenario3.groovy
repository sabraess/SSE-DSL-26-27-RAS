// Scénario 3 — State-based alarm
// Appuyer sur le bouton allume la LED. Elle reste allumée tant qu'on ne rappuie pas sur le bouton.
// "is rising" = front montant : la transition se déclenche au moment de l'appui, pas tant que le bouton est maintenu.

sensor "button" pin 9
actuator "led" pin 12

state "off" means led becomes low
state "on" means led becomes high

initial off

from off to on when button is rising
from on to off when button is rising

export "StateBasedAlarm"
