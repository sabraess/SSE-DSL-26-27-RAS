// Scénario 4 — Multi-state alarm
// Appuyer lance le buzzer. Appuyer encore arrête le buzzer et allume la LED.
// Appuyer encore éteint la LED, et le système est prêt à refaire du bruit au prochain appui. Et ainsi de suite.
// Chaque état fixe les DEUX actionneurs ; chaque transition se déclenche sur l'appui (front montant).

sensor "button" pin 9
actuator "led" pin 12
actuator "buzzer" pin 11

state "ready" means buzzer becomes low and led becomes low
state "buzzing" means buzzer becomes high and led becomes low
state "lightOn" means buzzer becomes low and led becomes high

initial ready

from ready to buzzing when button is rising
from buzzing to lightOn when button is rising
from lightOn to ready when button is rising

export "MultiStateAlarm"
