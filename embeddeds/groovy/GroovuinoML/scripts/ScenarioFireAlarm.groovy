// Extension 2 - detection d'incendie
// Seuils en valeur brute, mesures sur la carte : ~505 au repos, ~578 chauffe.

analogSensor "temp" pin A4
actuator "buzzer" pin 8
analogActuator "alarmLed" pin 9
screen "lcd" onBus 2

state "normal" means buzzer becomes low and alarmLed becomes temp and lcd displays "temp: ", temp onLine 0
state "fire" means buzzer becomes high and alarmLed becomes 255 and lcd displays "FIRE! ", temp onLine 0

initial normal

from normal to fire when temp above 540
from fire to normal when temp below 520

export "fireAlarm"
