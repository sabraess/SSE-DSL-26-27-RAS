// Scénario 2 
// Le buzzer sonne si et seulement si les 2 boutons sont appuyés en même temps ; 
// relâcher au moins un bouton l’arrête.

sensor "b1" pin 8
sensor "b2" pin 9
actuator "buzzer" pin 11

state "off" means buzzer becomes low
state "on" means buzzer becomes high

initial off

from off to on when b1 becomes high and b2 becomes high
from on to off when b1 becomes low
from on to off when b2 becomes low

export "DualCheckAlarm"