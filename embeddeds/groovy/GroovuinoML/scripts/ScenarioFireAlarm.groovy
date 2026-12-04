// Extension 2 - detection d'incendie (scenario d'acceptation)
// Au-dessus du seuil, le buzzer sonne et la LED d'alarme est a fond ;
// sinon la luminosite de la LED suit la temperature. L'ecran LCD (extension 1) affiche la valeur.
// Seuils en valeur BRUTE du capteur (0..1023) : 600 ~ 57 degres, a calibrer sur la carte.
// Deux seuils (hysteresis) pour que le bruit du capteur ne fasse pas basculer l'etat en boucle.

analogSensor "temp" pin A0
actuator "buzzer" pin 11
analogActuator "alarmLed" pin 10
screen "lcd" onBus 1

state "normal" means buzzer becomes low and alarmLed becomes temp and lcd displays "temp: ", temp onLine 0
state "fire" means buzzer becomes high and alarmLed becomes 255 and lcd displays "FIRE! ", temp onLine 0

initial normal

from normal to fire when temp above 600
from fire to normal when temp below 570

export "fireAlarm"
